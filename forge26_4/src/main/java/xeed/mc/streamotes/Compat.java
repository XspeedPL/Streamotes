package xeed.mc.streamotes;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.SamplerCache;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.TextRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.network.chat.*;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.jspecify.annotations.NonNull;
import xeed.mc.streamotes.emoticon.Emoticon;
import xeed.mc.streamotes.emoticon.EmoticonRegistry;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class Compat {
	private static final ConcurrentHashMap<Emoticon, RenderType> LAYER_CACHE = new ConcurrentHashMap<>();
	private static final SystemToast.SystemToastId TOAST_TYPE = new SystemToast.SystemToastId(4000);

	public static FontDescription getDefaultFont() {
		return FontDescription.DEFAULT;
	}

	public static void sendClientMessage(Component text) {
		Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(text);
	}

	public static void sendToastMessage(Component title, Component text) {
		var mc = Minecraft.getInstance();
		mc.execute(() -> mc.gui.toastManager().addToast(new SystemToast(Compat.TOAST_TYPE, title, text)));
	}

	public static RenderType getLayer(Emoticon emote) {
		return LAYER_CACHE.computeIfAbsent(emote, Compat::layerFunc);
	}

	public static void clearLayerCache() {
		LAYER_CACHE.clear();
	}

	public static RenderType layerFunc(Emoticon icon) {
		return RenderType.create("emote-" + icon.getName(), icon.getTexture().makeSetup());
	}

	public static void onRegisterPayloads(RegisterClientPayloadHandlersEvent event) {
		event.register(JsonPayload.PACKET_ID, (packet, _) -> Streamotes.INSTANCE.onReceiveJsonPacket(packet.json()));
	}

	public static Style makeEmoteStyle(Emoticon icon) {
		return Style.EMPTY.withClickEvent(new ClickEvent.CopyToClipboard(icon.getName()))
			.withHoverEvent(new HoverEvent.ShowText(icon.getTooltip()));
	}

	public static Emoticon getEmote(Style style) {
		return style.getClickEvent() instanceof ClickEvent.CopyToClipboard(String value)
			? EmoticonRegistry.fromName(value)
			: null;
	}

	public static class Texture implements AutoCloseable {
		private GpuTexture texture;
		private GpuTextureView view;

		public boolean isLoaded() {
			return view != null && !view.isClosed();
		}

		public GpuTextureView getView() {
			return view;
		}

		public void upload(String label, NativeImage buffer) {
			var dev = RenderSystem.getDevice();

			if (texture == null) {
				texture = dev.createTexture(label, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, buffer.getWidth(), buffer.getHeight(), 1, 1);
			}
			if (view == null) {
				view = dev.createTextureView(texture);
			}

			buffer.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture);
		}

		public void close() {
			if (view != null && !view.isClosed()) {
				view.close();
				view = null;
			}
			if (texture != null && !texture.isClosed()) {
				texture.close();
				texture = null;
			}
		}

		public RenderSetup makeSetup() {
			return new CustomSetup();
		}

		public class CustomSetup extends RenderSetup {
			public CustomSetup() {
				super(stage -> RenderPipelines.text(new RenderPipelines.TextParameters(TextRenderPipelineVariant.GUI, stage)), Collections.emptyMap(), true, false, LayeringTransform.NO_LAYERING,
					TextureTransform.DEFAULT_TEXTURING, OutlineProperty.NONE, null, false, false, false);
			}

			@Override
			@NonNull
			public List<PreparedRenderType.Texture> prepareTextures(final @NonNull TextureManager textureManager, final SamplerCache samplerCache, final @NonNull GpuTextureView overlayTexture, final @NonNull GpuTextureView lightmapTexture) {
				return List.of(new PreparedRenderType.Texture(texture.getLabel(), view, samplerCache.getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false)));
			}
		}
	}
}
