package rxk.squaremap.skins;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.apache.commons.io.IOUtils;
import org.json.JSONObject;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import xyz.jpenilla.squaremap.api.SquaremapProvider;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public class SquaremapSkins implements ModInitializer {
	public static final String MOD_ID = "squaremap-skins";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final String DEFAULT_AVATAR_URL = "https://mc-heads.net/avatar/";

	private static final String DEFAULT_NAME_TO_UUID_URL = "https://api.mojang.com/users/profiles/minecraft/";

	private static File skinsDir;

	private static File usercache;

	private static File configFile;

	private static JSONObject nameToUUID;

	private static HashMap<String, String> config;


    @Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		try {
			loadFiles();
			loadAndSaveConfig();
		} catch (Exception e) {
			LOGGER.error("Could not complete setup", e);
			return;
        }

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayerEntity player = handler.player;
			String name = player.getName().getString();
			saveTexture(name, getAvatarURL(name));

			try {
				Files.writeString(usercache.toPath(),nameToUUID.toString());
			} catch (Exception e) {
				LOGGER.error("Could not save usercache to file, {}", nameToUUID.toString(), e);
			}
		});
	}

	private void loadFiles() throws Exception {
		skinsDir = new File(SquaremapProvider.get().webDir().toFile(), "skins");
		if (!skinsDir.exists() && !skinsDir.mkdirs()) {
			LOGGER.error("Could not create skins directory!");
			LOGGER.error("Check your file permissions and try again");
			throw new RuntimeException();
		}

		usercache = new File(SquaremapProvider.get().webDir().toFile(), "usercache.json");

		try {
			String jsonText = Files.readString(usercache.toPath());
			nameToUUID = new JSONObject(jsonText);
		} catch (IOException e) {
			e.printStackTrace();
			nameToUUID = new JSONObject();
		}

		configFile = new File(SquaremapProvider.get().webDir().getParent().toFile(), "skins-config.yml");
	}

	private void loadAndSaveConfig() {
		final DumperOptions options = new DumperOptions();
		options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
		options.setPrettyFlow(true);
		final Yaml yaml = new Yaml(options);
		try {
			InputStream inputStream = new FileInputStream(configFile);
			config = yaml.load(inputStream);
			return;
        } catch (Exception e) {
			LOGGER.error("Could not load config {}", config, e);
		}

		config = new HashMap<>();
		config.putIfAbsent("avatar-url", DEFAULT_AVATAR_URL);
		config.putIfAbsent("name-to-uuid-url", DEFAULT_NAME_TO_UUID_URL);

		try {
			FileWriter writer = new FileWriter(configFile);
			yaml.dump(config, writer);
        } catch (Exception e) {
			LOGGER.error("Could not save config {}", config);
		}
	}

	public @Nullable String getAvatarURL(@NonNull String name) {
		if (!nameToUUID.has(name)) {
			try {
				URL url = new URL(config.get("name-to-uuid-url") + name);
				String jsonText = IOUtils.toString(url, StandardCharsets.UTF_8);
				JSONObject root = new JSONObject(jsonText);
				String id = root.getString("id");
				nameToUUID.put(name, id);
			} catch (Exception e) {
				LOGGER.error("Could not complete request for {}", name, e);
			}
		}
		return config.get("avatar-url") + nameToUUID.getString(name);
	}

	private void saveTexture(String name, String url) {
		try {
			BufferedImage img = ImageIO.read(new URL(url + "/16/"));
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
