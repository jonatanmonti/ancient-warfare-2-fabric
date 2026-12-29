package io.github.steaf23.ancientwarfare.structure.level;

import net.minecraft.core.BlockPos;
import com.mojang.serialization.MapCodec;
import io.github.steaf23.ancientwarfare.core.registry.AWStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** All the structures of this mod, which one goes where is decided for a whole territory at once. */
public class AWWorldStructure extends Structure {
	public static final MapCodec<AWWorldStructure> CODEC = simpleCodec(AWWorldStructure::new);

	public AWWorldStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		StructureMap.Tiles tiles = StructureMap.tilesFor(context);
		if (tiles.isEmpty()) {
			return Optional.empty();
		}
		BlockPos start = tiles.towns().isEmpty() ? tiles.structures().getFirst().structure().origin() : tiles.towns().getFirst().town().center();
		return Optional.of(new GenerationStub(start, builder -> {
			tiles.structures().forEach(tile -> builder.addPiece(new AWStructurePiece(tile)));
			tiles.towns().forEach(tile -> builder.addPiece(new TownPiece(tile)));
		}));
	}

	@Override
	public StructureType<?> type() {
		return AWStructures.WORLD_STRUCTURE_TYPE;
	}
}
