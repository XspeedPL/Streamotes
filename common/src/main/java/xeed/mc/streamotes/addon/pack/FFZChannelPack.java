package xeed.mc.streamotes.addon.pack;

import com.mojang.datafixers.util.Pair;
import xeed.mc.streamotes.addon.TwitchEmotesAPI;
import xeed.mc.streamotes.api.EmoteLoaderException;
import xeed.mc.streamotes.emoticon.Emoticon;
import xeed.mc.streamotes.emoticon.EmoticonRegistry;

import java.io.FileNotFoundException;
import java.net.URI;
import java.net.URISyntaxException;

public class FFZChannelPack {
	private static final int PRIO = 4;

	public static void loadMetadata(String channelName) {
		try {
			var apiURI = TwitchEmotesAPI.getURI("https://api.frankerfacez.com/v1/room/" + channelName.toLowerCase());

			var root = TwitchEmotesAPI.getJsonObj(apiURI);
			if (root == null || !root.has("room")) {
				throw new EmoteLoaderException("Failed to grab FrankerFaceZ channel emotes for " + channelName);
			}

			var roomElem = root.get("room");
			if (roomElem == null || roomElem.isJsonNull()) return;
			var setElem = roomElem.getAsJsonObject().get("set");
			if (setElem == null || setElem.isJsonNull()) return;
			int setId = setElem.getAsInt();

			var setsElem = root.get("sets");
			if (setsElem == null || setsElem.isJsonNull()) return;
			var setObjElem = setsElem.getAsJsonObject().get(String.valueOf(setId));
			if (setObjElem == null || setObjElem.isJsonNull()) return;
			var emoticonsElem = setObjElem.getAsJsonObject().get("emoticons");
			if (emoticonsElem == null || emoticonsElem.isJsonNull()) return;
			var emoticons = emoticonsElem.getAsJsonArray();
			for (int j = 0; j < emoticons.size(); j++) {
				var emoticonObject = emoticons.get(j).getAsJsonObject();

				String code = emoticonObject.get("name").getAsString();
				var urls = emoticonObject.getAsJsonObject("urls");
				String url = (urls.has("2") ? urls.get("2") : urls.get("1")).getAsString();
				String id = emoticonObject.get("id").getAsString();

				var emoticon = EmoticonRegistry.registerEmoticon(channelName, code, PRIO, FFZChannelPack::loadEmoticonImage);
				if (emoticon != null) {
					emoticon.setLoadData(new Pair<>(id, url));
					emoticon.setTooltip(channelName + " (FFZ)");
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
			TwitchEmotesAPI.loadEmoteImage(emoticon, new URI(data.getSecond()), "ffz", data.getFirst());
		}
		catch (URISyntaxException e) {
			throw new EmoteLoaderException(e);
		}
	}
}
