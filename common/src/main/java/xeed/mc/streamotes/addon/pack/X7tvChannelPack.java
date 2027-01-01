package xeed.mc.streamotes.addon.pack;

import xeed.mc.streamotes.addon.TwitchEmotesAPI;
import xeed.mc.streamotes.api.EmoteLoaderException;
import xeed.mc.streamotes.emoticon.Emoticon;
import xeed.mc.streamotes.emoticon.EmoticonRegistry;

import java.io.FileNotFoundException;
import java.net.URI;
import java.net.URISyntaxException;

public class X7tvChannelPack {
	private static final String URL_TEMPLATE = "https://cdn.7tv.app/emote/{{id}}/2x.webp";
	private static final int PRIO = 6;

	public static void loadMetadata(String channelName) {
		try {
			String channelId = TwitchEmotesAPI.getChannelId(channelName);

			var apiURI = TwitchEmotesAPI.getURI("https://7tv.io/v3/users/twitch/" + channelId);

			var obj = TwitchEmotesAPI.getJsonObj(apiURI);
			if (obj == null) return;
			var elem = obj.get("emote_set");
			if (elem == null || elem.isJsonNull()) return;
			obj = elem.getAsJsonObject();
			elem = obj.get("emotes");
			if (elem == null || elem.isJsonNull()) return;
			var emotes = elem.getAsJsonArray();
			for (int i = 0; i < emotes.size(); ++i) {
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
				var zeroWidth = (flags & X7tvPack.FLAG_ZERO_WIDTH) != 0;

				var emoticon = EmoticonRegistry.registerEmoticon(channelName, code, zeroWidth, PRIO, X7tvChannelPack::loadEmoticonImage);
				if (emoticon != null) {
					emoticon.setLoadData(TwitchEmotesAPI.getJsonString(entry, "id"));
					emoticon.setTooltip(channelName + " (7tv)");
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
