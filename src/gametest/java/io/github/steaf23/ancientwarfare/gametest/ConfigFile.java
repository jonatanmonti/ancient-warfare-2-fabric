package io.github.steaf23.ancientwarfare.gametest;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Puts a config with other values than usual in place before the mod reads it, for ConfigTest. */
public class ConfigFile implements PreLaunchEntrypoint {

	@Override
	public void onPreLaunch() {
		String source = System.getenv("AW_CONFIG_FILE");
		if (source != null) {
			try {
				Path folder = FabricLoader.getInstance().getConfigDir();
				Files.createDirectories(folder);
				Files.writeString(folder.resolve("ancientwarfare.properties"), Files.readString(Path.of(source)));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
	}
}
