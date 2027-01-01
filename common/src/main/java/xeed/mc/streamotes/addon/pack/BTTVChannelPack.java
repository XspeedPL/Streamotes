package xeed.mc.streamotes.addon.pack;

import com.google.common.collect.Iterables;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Pair;
import xeed.mc.streamotes.addon.TwitchEmotesAPI;
import xeed.mc.streamotes.api.EmoteLoaderException;
import xeed.mc.streamotes.emoticon.Emoticon;
import xeed.mc.streamotes.emoticon.EmoticonRegistry;

import java.io.FileNotFoundException;
import java.net.URI;
import java.net.URISyntaxException;

public class BTTVChannelPack {
	private static final String URL_TEMPLATE = "https://cdn.betterttv.net/emote/{{id}}/2x.webp";
	private static final int PRIO = 2;

	public static void loadMetadata(String channelName) {
		try {
			var apiURI = TwitchEmotesAPI.getURI("https://api.betterttv.net/3/cached/users/twitch/" + TwitchEmotesAPI.getChannelId(channelName));

			var root = TwitchEmotesAPI.getJsonObj(apiURI);
			if (root == null || (!root.has("channelEmotes") && !root.has("sharedEmotes"))) {
				throw new EmoteLoaderException("Failed to grab BTTV channel emotes (unexpected status)");
			}

			var chElem = root.get("channelEmotes");
			var shElem = root.get("sharedEmotes");
			var chEmotes = chElem == null || chElem.isJsonNull() ? new JsonArray() : chElem.getAsJsonArray();
			var shEmotes = shElem == null || shElem.isJsonNull() ? new JsonArray() : shElem.getAsJsonArray();

			for (JsonElement emote : Iterables.concat(chEmotes, shEmotes)) {
				var entry = emote.getAsJsonObject();
				String code = TwitchEmotesAPI.getJsonString(entry, "code");
				var emoticon = EmoticonRegistry.registerEmoticon(channelName, code, PRIO, BTTVChannelPack::loadEmoticonImage);
				if (emoticon != null) {
					emoticon.setLoadData(new Pair<>(TwitchEmotesAPI.getJsonString(entry, "id"), TwitchEmotesAPI.getJsonString(entry, "imageType")));
					emoticon.setTooltip(channelName + " (BTTV)");
				}
			}
		}
		catch (Exception e) {
			if (!(e instanceof FileNotFoundException || e.getCause() instanceof FileNotFoundException)) {
				throw new EmoteLoaderException("Unhandled exception", e);
			}
		}
	}

	private static void loadEmoticonImage(Emoticon emoticon) {
		@SuppressWarnings("unchecked")
		var data = (Pair<String, String>)emoticon.getLoadData();
		try {
			TwitchEmotesAPI.loadEmoteImage(emoticon, new URI(URL_TEMPLATE.replace("{{id}}", data.getFirst())), "bttv", data.getFirst());
		}
		catch (URISyntaxException e) {
			throw new EmoteLoaderException(e);
		}
	}

}
