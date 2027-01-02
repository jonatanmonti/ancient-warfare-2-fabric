package io.github.steaf23.ancientwarfare.client.datagen.faction;

import com.google.gson.GsonBuilder;
import com.mojang.serialization.JsonOps;
import io.github.steaf23.ancientwarfare.client.npc.render.entity.NpcModel;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

public class NpcModelProvider implements DataProvider {

	private static final Logger log = LogManager.getLogger(FactionNpcProvider.class);
	private final FabricPackOutput output;
	private final CompletableFuture<HolderLookup.Provider> registries;

	private CachedOutput cache;

	public NpcModelProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		this.output = output;
		this.registries = registries;
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cache) {
		registries.join();

		this.cache = cache;
		NpcRegistryFile.get("models").asMap().forEach((id, model) -> generate(id, NpcModel.CODEC.parse(JsonOps.INSTANCE, model).getOrThrow()));
		return CompletableFuture.completedFuture(null);
	}

	private void generate(String idPath, NpcModel model) {
		Path file = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve("ancientwarfare/npcs/"+ idPath + ".json");

		var json = NpcModel.CODEC.encodeStart(JsonOps.INSTANCE, model)
				.getOrThrow();
		try {
			Files.createDirectories(file.getParent());
			DataProvider.saveStable(cache, json, file).join(); // What is not finished at the end counts as stale, and gets deleted.
		} catch (IOException e) {
			System.out.println("Cannot save file for npc " + idPath);
			log.error("exception: ", e);
		}
	}

	@Override
	public String getName() {
		return "Ancient Warfare Npc Model registry";
	}
}
