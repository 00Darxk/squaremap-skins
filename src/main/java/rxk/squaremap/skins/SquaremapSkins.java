package rxk.squaremap.skins;

import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.json.simple.JSONArray;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import xyz.jpenilla.squaremap.api.SquaremapProvider;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

import org.json.simple.JSONObject;

public class SquaremapSkins implements ModInitializer {
	public static final String MOD_ID = "squaremap-skins";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static File skinsDir;

	private static Path usercache;

    @Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		skinsDir = new File(SquaremapProvider.get().webDir().toFile(), "skins");
		if (!skinsDir.exists() && !skinsDir.mkdirs()) {
			LOGGER.error("Could not create skins directory!");
			LOGGER.error("Check your file permissions and try again");
			return;
		}

		File cacheDir = new File(SquaremapProvider.get().webDir().toFile().getParent(), "cache");
		if (!cacheDir.exists() && !cacheDir.mkdirs()) {
			LOGGER.error("Could not create cache directory!");
			LOGGER.error("Check your file permissions and try again");
			return;
		}
		usercache = new File(cacheDir, "usercache.json").toPath();

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayerEntity player = handler.player;
			String url = getTextureOnline(player);

			if (url == null) { url = getTextureOffline(player.getName().toString()); }

			saveTexture(player.getName().toString(), url);
		});
	}

	private static @Nullable String getTrimUUID(String name) throws IOException, InterruptedException, ParseException, URISyntaxException {
		JSONObject cache;

		try (Reader in = Files.newBufferedReader(usercache)) {
			cache = (JSONObject) new JSONParser().parse(in);
		}

		if (cache.get(name) != null) { return (String) cache.get(name); }

		URL playerDBURL = new URL("https://playerdb.co/api/player/minecraft/" + name);
		HttpClient client = HttpClient.newHttpClient();
		HttpRequest request = HttpRequest.newBuilder()
				.uri(playerDBURL.toURI())
				.build();

		HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

		JSONObject root = (JSONObject) new JSONParser().parse(response.body());
		if (!"player.found".equals((String)root.get("code"))) { return null; }
		JSONObject data = (JSONObject) root.get("data");
		JSONObject player = (JSONObject) data.get("player");
		String id = (String) player.get("id");
		cache.put(name, id);

		try (Writer out = Files.newBufferedWriter(usercache)) {
			cache.writeJSONString(out);
		}

		JSONObject property = (JSONObject) ((JSONArray) data.get("property")).getFirst();
		String texture = (String) property.get("value");

		return extractURL(texture);
	}

	private static @Nullable String getTextureOffline(String name) {
		try {
			String id = getTrimUUID(name);
			URL url = new URL("https://sessionserver.mojang.com/session/minecraft/profile/" + id);
			InputStreamReader read = new InputStreamReader(url.openStream());
			JSONObject textureProperty = (JSONObject) ((JSONArray) ((JSONObject) new JSONParser().parse(read)).get("property")).getFirst();
			String texture = (String) textureProperty.get("value");

			return extractURL(texture);
		} catch (Exception e) {
            e.printStackTrace();
        }

		return null;
	}

	private static @Nullable String getTextureOnline(@NonNull ServerPlayerEntity player) {
		PropertyMap pm = player.getGameProfile().getProperties();

		try {
			Property property = pm.get("textures").iterator().next();
			String data = property.value();
			return extractURL(data);
		} catch (Exception e) {
			e.printStackTrace();
		}

		return null;
	}

	private static String extractURL(String b64data) throws ParseException {
		byte[] base64 = Base64.getDecoder().decode(b64data);
		String json = new String(base64);
		JSONObject obj = (JSONObject) new JSONParser().parse(json);
		JSONObject obj2 = (JSONObject) obj.get("textures");
		JSONObject obj3 = (JSONObject) obj2.get("SKIN");
		return (String) obj3.get("url");
	}

	private void saveTexture(String name, String url) {
		try {
			BufferedImage img = ImageIO.read(new URL(url)).getSubimage(8, 8, 8, 8);
			File file = new File(skinsDir, name + ".png");
			ImageIO.write(img, "png", file);
		} catch (Exception e) {
			LOGGER.info("Could not save texture {} to {}", url, new File(skinsDir, name + ".png"), e);
		}
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
