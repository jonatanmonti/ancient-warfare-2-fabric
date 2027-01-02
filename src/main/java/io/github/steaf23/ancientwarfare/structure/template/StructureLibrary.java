package io.github.steaf23.ancientwarfare.structure.template;

import net.minecraft.nbt.NbtAccounter;
import io.github.steaf23.ancientwarfare.structure.town.TownLibrary;
import com.mojang.logging.LogUtils;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.SoftReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Every structure that there is: the ones that come with the mod or with data packs, and the ones that players scanned
 * in this world. Only the headers are always in memory, the blocks are read when they are needed. World generation asks
 * for them from many threads at once.
 */
public class StructureLibrary {
	public static final String FOLDER = "aw_structures";
	public static final String INDEX = "index";
	public static final String SCANNED = "scanned/";
	private static final Logger LOGGER = LogUtils.getLogger();

	private static volatile Map<Identifier, StructureHeader> headers = Map.of();
	private static final Map<Identifier, SoftReference<StructureData>> LOADED = new ConcurrentHashMap<>();
	private static @Nullable ResourceManager resources;
	private static @Nullable Path scannedFolder;
	/** Changes every time the list does. */
	private static volatile int version;

	public static void initialize() {
		ServerLifecycleEvents.SERVER_STARTING.register(StructureLibrary::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, manager, success) -> load(server));
	}

	private static synchronized void load(MinecraftServer server) {
		Map<Identifier, StructureHeader> found = new TreeMap<>();
		resources = server.getResourceManager();
		scannedFolder = server.getWorldPath(LevelResource.ROOT).resolve(FOLDER);
		// A data pack can bring its own index without hiding the one of the mod.
		for (var resource : resources.getResourceStack(file(AncientWarfare.id(INDEX)))) {
			try (InputStream stream = resource.open()) {
				readIndex(NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap()), found);
			} catch (IOException e) {
				LOGGER.error("Could not read the list of structures of {}", resource.sourcePackId(), e);
			}
		}
		if (Files.isDirectory(scannedFolder)) {
			try (Stream<Path> files = Files.list(scannedFolder)) {
				for (Path path : files.filter(file -> file.toString().endsWith(".nbt")).toList()) {
					try {
						StructureHeader header = StructureData.load(NbtIo.readCompressed(path, NbtAccounter.unlimitedHeap())).header();
						found.put(header.id(), header);
					} catch (RuntimeException | IOException e) {
						LOGGER.error("Could not read the scanned structure {}", path, e);
					}
				}
			} catch (IOException e) {
				LOGGER.error("Could not read the scanned structures", e);
			}
		}
		io.github.steaf23.ancientwarfare.structure.level.TerritorySettings.load(resources);
		TownLibrary.load(resources);
		LOADED.clear();
		headers = found;
		version++;
		LOGGER.info("Found {} structures", found.size());
	}

	private static Identifier file(Identifier id) {
		return id.withPath(path -> FOLDER + "/" + path + ".nbt");
	}

	public static CompoundTag saveIndex(List<StructureHeader> headers) {
		CompoundTag tag = new CompoundTag();
		tag.store("structures", StructureHeader.CODEC.listOf(), headers);
		return tag;
	}

	private static void readIndex(CompoundTag tag, Map<Identifier, StructureHeader> found) {
		for (StructureHeader header : tag.read("structures", StructureHeader.CODEC.listOf()).orElse(List.of())) {
			found.put(header.id(), header);
		}
	}

	public static int version() {
		return version;
	}

	public static Collection<StructureHeader> all() {
		return headers.values();
	}

	public static @Nullable StructureHeader header(Identifier id) {
		return headers.get(id);
	}

	public static @Nullable StructureData get(Identifier id) {
		SoftReference<StructureData> reference = LOADED.get(id);
		StructureData data = reference == null ? null : reference.get();
		if (data == null && headers.containsKey(id)) {
			data = read(id);
			if (data != null) {
				LOADED.put(id, new SoftReference<>(data));
			}
		}
		return data;
	}

	private static @Nullable StructureData read(Identifier id) {
		try {
			if (id.getPath().startsWith(SCANNED)) {
				return StructureData.load(NbtIo.readCompressed(scannedPath(id), NbtAccounter.unlimitedHeap()));
			}
			var resource = resources.getResource(file(id));
			if (resource.isEmpty()) {
				LOGGER.error("Structure {} is in the list, but it has no file", id);
				return null;
			}
			try (InputStream stream = resource.get().open()) {
				return StructureData.load(NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap()));
			}
		} catch (RuntimeException | IOException e) {
			LOGGER.error("Could not read structure {}", id, e);
			return null;
		}
	}

	private static Path scannedPath(Identifier id) {
		return scannedFolder.resolve(id.getPath().substring(SCANNED.length()) + ".nbt");
	}

	/** The id of a structure that a player scans. It has nothing that could lead out of the folder. */
	public static Identifier scannedId(String name) {
		String path = name.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
		return AncientWarfare.id(SCANNED + (path.isBlank() ? "structure" : path));
	}

	public static synchronized void add(StructureData data) throws IOException {
		Identifier id = data.header().id();
		if (scannedFolder == null || !id.equals(scannedId(id.getPath().substring(Math.min(SCANNED.length(), id.getPath().length()))))) {
			throw new IOException("Not a scanned structure: " + id);
		}
		Files.createDirectories(scannedFolder);
		NbtIo.writeCompressed(data.save(), scannedPath(id));
		Map<Identifier, StructureHeader> changed = new TreeMap<>(headers);
		changed.put(id, data.header());
		LOADED.put(id, new SoftReference<>(data));
		headers = changed;
		version++;
	}

	/** Only the ones that were scanned can be removed. */
	public static synchronized boolean remove(Identifier id) throws IOException {
		if (!id.getPath().startsWith(SCANNED) || !headers.containsKey(id)) {
			return false;
		}
		Files.deleteIfExists(scannedPath(id));
		Map<Identifier, StructureHeader> changed = new TreeMap<>(headers);
		changed.remove(id);
		LOADED.remove(id);
		headers = changed;
		version++;
		return true;
	}

	public static List<StructureHeader> survival() {
		return new ArrayList<>(all().stream().filter(header -> header.rules().selection().survival()).toList());
	}
}
