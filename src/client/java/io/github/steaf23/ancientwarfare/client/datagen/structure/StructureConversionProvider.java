package io.github.steaf23.ancientwarfare.client.datagen.structure;

import com.google.common.hash.Hashing;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.legacy.ParsedStructure;
import io.github.steaf23.ancientwarfare.structure.template.legacy.TemplateParser;
import io.github.steaf23.ancientwarfare.structure.template.legacy.fixer.FixResult;
import io.github.steaf23.ancientwarfare.structure.town.TownLibrary;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/** Converts the structures that come with the original mod. */
public class StructureConversionProvider implements DataProvider {
	private static final Logger LOGGER = LogManager.getLogger(StructureConversionProvider.class);
	private final FabricPackOutput output;
	private final CompletableFuture<HolderLookup.Provider> registries;

	public StructureConversionProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		this.output = output;
		this.registries = registries;
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cache) {
		return registries.thenAccept(lookup -> {
			Path list = Paths.get("../../aw2_data/assets/ancientwarfare/template/all_structures.txt");
			if (!Files.exists(list)) {
				LOGGER.warn("The original structures are not in {}, none will be converted", list.toAbsolutePath());
				return;
			}
			try {
				convertAll(cache, lookup, list);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		});
	}

	private void convertAll(CachedOutput cache, HolderLookup.Provider lookup, Path list) throws IOException {
		TemplateParser parser = new TemplateParser(lookup);
		LegacyConverter converter = new LegacyConverter(lookup);
		List<StructureHeader> headers = new ArrayList<>();
		long bytes = 0;
		for (String path : Files.readAllLines(list)) {
			try {
				Optional<FixResult<ParsedStructure>> parsed = parser.parseTemplateLines(list.getParent().resolve(path.trim()).normalize());
				if (parsed.isEmpty()) {
					LOGGER.warn("Nothing in structure {}", path);
					continue;
				}
				StructureData data = converter.convert(id(path), parsed.get().getData());
				headers.add(data.header());
				bytes += write(cache, data.header().id().getPath(), data.save());
			} catch (Exception e) {
				LOGGER.error("Could not convert structure {}", path, e);
			}
		}
		write(cache, StructureLibrary.INDEX, StructureLibrary.saveIndex(headers));
		convertTowns(cache, list.getParent(), headers);
		LOGGER.info("Converted {} structures, {} kB", headers.size(), bytes / 1024);
		LOGGER.info("Blocks without a replacement: {}", converter.missingBlocks());
		LOGGER.info("Entities without a replacement: {}", converter.missingEntities);
	}

	private void convertTowns(CachedOutput cache, Path folder, List<StructureHeader> headers) throws IOException {
		TownConverter converter = new TownConverter(headers);
		List<Path> files;
		try (Stream<Path> found = Files.walk(folder)) {
			files = found.filter(path -> path.toString().endsWith(".awt")).sorted().toList();
		}
		for (Path file : files) {
			String name = file.getFileName().toString().replace(".awt", "").replaceAll("(?<=[a-z])(?=[A-Z])", "_").toLowerCase(Locale.ROOT);
			try {
				Path target = output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve("ancientwarfare/" + TownLibrary.FOLDER + "/" + name + ".json");
				DataProvider.saveStable(cache, converter.convert(Files.readAllLines(file)), target).join();
			} catch (RuntimeException e) {
				LOGGER.error("Could not convert town {}", file, e);
			}
		}
		LOGGER.info("Converted {} towns, buildings that they miss: {}", files.size(), converter.missing);
	}

	private static Identifier id(String path) {
		String name = path.trim().replace('\\', '/').replaceAll("\\.aws$", "").replace("&", "and").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_/-]", "_");
		return AncientWarfare.id(name);
	}

	private int write(CachedOutput cache, String name, CompoundTag tag) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		NbtIo.writeCompressed(tag, bytes);
		byte[] data = bytes.toByteArray();
		Path path = output.getOutputFolder(PackOutput.Target.DATA_PACK).resolve("ancientwarfare/" + StructureLibrary.FOLDER + "/" + name + ".nbt");
		cache.writeIfNeeded(path, data, Hashing.sha256().hashBytes(data));
		return data.length;
	}

	@Override
	public String getName() {
		return "Ancient Warfare Structure (.aws) Conversions";
	}
}
