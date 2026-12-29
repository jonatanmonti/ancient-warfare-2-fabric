package io.github.steaf23.ancientwarfare.core.registry;

import io.github.steaf23.ancientwarfare.structure.town.TownBuilder;
import io.github.steaf23.ancientwarfare.structure.level.TownPiece;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.structure.level.AWStructurePiece;
import io.github.steaf23.ancientwarfare.structure.level.AWWorldStructure;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

public class AWStructures {
	public static final StructurePieceType WORLD_STRUCTURE_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, AncientWarfare.id("structure"), AWStructurePiece::new);
	public static final StructurePieceType TOWN_PIECE = Registry.register(BuiltInRegistries.STRUCTURE_PIECE, AncientWarfare.id("town"), TownPiece::new);
	public static final StructureType<AWWorldStructure> WORLD_STRUCTURE_TYPE = Registry.register(BuiltInRegistries.STRUCTURE_TYPE, AncientWarfare.id("structure"), () -> AWWorldStructure.CODEC);
	public static final ResourceKey<Structure> WORLD_STRUCTURE = ResourceKey.create(Registries.STRUCTURE, AncientWarfare.id("structure"));
	public static final ResourceKey<StructureSet> WORLD_STRUCTURE_SET = ResourceKey.create(Registries.STRUCTURE_SET, AncientWarfare.id("structures"));

	public static void initialize() {
		StructureLibrary.initialize();
		StructureMap.initialize();
		TownBuilder.initialize();
	}

	public static void bootstrap(BootstrapContext<Structure> context) {
		context.register(WORLD_STRUCTURE, new AWWorldStructure(new Structure.StructureSettings(context.lookup(Registries.BIOME).getOrThrow(BiomeTags.IS_OVERWORLD))));
	}

	public static void bootstrapSets(BootstrapContext<StructureSet> context) {
		// Every chunk is asked, the territory that it is in already knows the answer.
		context.register(WORLD_STRUCTURE_SET, new StructureSet(context.lookup(Registries.STRUCTURE).getOrThrow(WORLD_STRUCTURE),
				new RandomSpreadStructurePlacement(1, 0, RandomSpreadType.LINEAR, 0)));
	}
}
