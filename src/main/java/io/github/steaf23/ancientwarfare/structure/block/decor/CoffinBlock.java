package io.github.steaf23.ancientwarfare.structure.block.decor;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public class CoffinBlock extends LootDecorBlock {

	public enum Kind {
		OAK, SPRUCE, BIRCH, JUNGLE, ACACIA, DARK_OAK,
		STONE, SANDSTONE, PRISMARINE, DEMONIC;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		public boolean isStone() {
			return ordinal() >= STONE.ordinal();
		}

		public String blockName() {
			return isStone() ? id() + "_sarcophagus" : id() + "_coffin";
		}

		int openTime() {
			return isStone() ? 60 : 20;
		}

		SoundEvent sound() {
			return switch (this) {
				case STONE -> AWSounds.STONE_COFFIN_OPENS;
				case SANDSTONE -> AWSounds.SANDSTONE_SARCOPHAGUS_OPENS;
				case PRISMARINE -> AWSounds.PRISMARINE_COFFIN_OPENS;
				case DEMONIC -> AWSounds.DEMONIC_COFFIN_OPENS;
				default -> AWSounds.COFFIN_OPENS;
			};
		}
	}

	private final Kind kind;
	private final boolean upright;

	/** @param upright a wooden coffin that stands against a wall */
	public CoffinBlock(Properties properties, Kind kind, boolean upright) {
		super(properties, spec(kind, upright));
		this.kind = kind;
		this.upright = upright;
	}

	private static DecorSpec spec(Kind kind, boolean upright) {
		DecorSpec spec;
		if (upright) {
			VoxelShape shape = Block.box(1, 0, 1, 15, 16, 15);
			spec = DecorSpec.of(shape).above(shape).above(shape);
		} else if (kind.isStone()) {
			VoxelShape shape = Block.box(0, 0, 0, 16, 14.1, 16);
			spec = DecorSpec.of(shape);
			for (int right = 0; right >= -1; right--) {
				for (int front = right == 0 ? 1 : 0; front < 4; front++) {
					spec.part(right, 0, front, shape);
				}
			}
		} else {
			VoxelShape shape = Shapes.box(0, 0, 0, 1, 14 / 16d, 1);
			spec = DecorSpec.of(shape).part(0, 0, 1, shape).part(0, 0, 2, shape);
		}
		return spec.loot(DecorSpec.Loot.USE).facesAway();
	}

	public Kind kind() {
		return kind;
	}

	/** The upright ones have no item of their own. */
	@Override
	public Item asItem() {
		return upright ? AWDecorBlocks.COFFINS.get(kind).asItem() : super.asItem();
	}

	public boolean isUpright() {
		return upright;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return part(state) == 0 ? new CoffinBlockEntity(pos, state) : null;
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return type == AWBlockEntities.COFFIN ? (BlockEntityTicker<T>) (BlockEntityTicker<CoffinBlockEntity>) CoffinBlockEntity::tick : null;
	}
}
