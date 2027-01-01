package xeed.mc.streamotes.addon.pack;

import xeed.mc.streamotes.addon.TwitchEmotesAPI;
import xeed.mc.streamotes.api.EmoteLoaderException;
import xeed.mc.streamotes.emoticon.Emoticon;
import xeed.mc.streamotes.emoticon.EmoticonRegistry;

import java.io.FileNotFoundException;
import java.net.URI;
import java.net.URISyntaxException;

public class X7tvPack {
	private static final String URL_TEMPLATE = "https://cdn.7tv.app/emote/{{id}}/2x.webp";
	private static final int PRIO = 7;

	static final int FLAG_ZERO_WIDTH = 1 << 8;
	static final int FLAG_NSFW = 1 << 16;
	static final int FLAG_EPILEPSY = 1 << 17;
	static final int FLAG_EDGY = 1 << 18;

	public static void loadMetadata() {
		try {
			var apiURI = TwitchEmotesAPI.getURI("https://7tv.io/v3/emote-sets/global");

			var obj = TwitchEmotesAPI.getJsonObj(apiURI);
			if (obj == null) return;
			var elem = obj.get("emotes");
			if (elem == null || elem.isJsonNull()) return;
			var emotes = elem.getAsJsonArray();
			for (int i = 0; i < emotes.size(); i++) {
				var entry = emotes.get(i).getAsJsonObject();
				var code = TwitchEmotesAPI.getJsonString(entry, "name");

				int flags = 0;
				var data = entry.get("data");
				if (data != null && data.isJsonObject()) {
					var flagsElem = data.getAsJsonObject().get("flags");
					if (flagsElem != null && !flagsElem.isJsonNull()) {
						flags = flagsElem.getAsInt();
					}
				}
				var zeroWidth = (flags & FLAG_ZERO_WIDTH) != 0;

				var emoticon = EmoticonRegistry.registerEmoticon(".7tv", code, zeroWidth, PRIO, X7tvPack::loadEmoticonImage);
				if (emoticon != null) {
					emoticon.setLoadData(TwitchEmotesAPI.getJsonString(entry, "id"));
					emoticon.setTooltip("7tv");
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
		var data = (String)emoticon.getLoadData();
		try {
			TwitchEmotesAPI.loadEmoteImage(emoticon, new URI(URL_TEMPLATE.replace("{{id}}", data)), "7tv", data);
		}
		catch (URISyntaxException e) {
			throw new EmoteLoaderException(e);
		}
	}
}
