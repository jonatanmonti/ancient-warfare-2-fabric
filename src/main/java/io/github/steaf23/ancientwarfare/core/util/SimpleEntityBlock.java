package io.github.steaf23.ancientwarfare.core.util;

//? if < 26.3
//import com.mojang.serialization.MapCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

public class SimpleEntityBlock extends BaseEntityBlock {

	private final BlockEntityFactory factory;

	public SimpleEntityBlock(Properties properties, BlockEntityFactory factory) {
		super(properties);
		this.factory = factory;
	}

	//? if < 26.3 {
	/*@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return simpleCodec(p -> new SimpleEntityBlock(p, this.factory));
	}
	*///?}

	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos worldPosition, BlockState blockState) {
		return factory.create(worldPosition, blockState);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (!level.isClientSide() && placer instanceof Player player && level.getBlockEntity(pos) instanceof OwnedBlockEntity owned) {
			owned.setOwner(Ownership.of(player));
		}
	}

	@FunctionalInterface
	public interface BlockEntityFactory {
		BlockEntity create(@NotNull BlockPos pos, @NotNull BlockState state);
	}
}
