package io.github.steaf23.ancientwarfare.structure.block.decor;

import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.structure.loot.LootSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class LootDecorBlockEntity extends BlockEntity {
	private LootSettings loot = LootSettings.EMPTY;

	public LootDecorBlockEntity(BlockPos pos, BlockState state) {
		this(AWBlockEntities.LOOT_DECOR, pos, state);
	}

	protected LootDecorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public void setLoot(LootSettings loot) {
		this.loot = loot;
		setChanged();
	}

	public LootSettings loot() {
		return loot;
	}

	public void open(Player player) {
		dropLoot(getBlockPos(), player);
	}

	/** Drops the loot and sets off the trap, once. */
	protected void dropLoot(BlockPos pos, @Nullable Player player) {
		if (level instanceof ServerLevel serverLevel && !loot.isEmpty()) {
			LootSettings settings = loot;
			setLoot(LootSettings.EMPTY);
			settings.release(serverLevel, pos, player);
		}
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			dropLoot(pos, level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 100, false));
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		loot = input.read("loot_settings", LootSettings.CODEC).orElse(LootSettings.EMPTY);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (!loot.isEmpty()) {
			output.store("loot_settings", LootSettings.CODEC, loot);
		}
	}
}
