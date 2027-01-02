package io.github.steaf23.ancientwarfare.structure.block.wardedblock;

import java.util.Optional;
import io.github.steaf23.ancientwarfare.structure.loot.RolledLoot;
import net.minecraft.core.HolderGetter;
import io.github.steaf23.ancientwarfare.structure.loot.LootSettings;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.Nullable;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.structure.component.CapturedBlockInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;

public class WardedBlockEntity extends BlockEntity {

	private CapturedBlockInfo blockToRestore = CapturedBlockInfo.EMPTY;
	private LootSettings trap = LootSettings.EMPTY;
	private @NotNull WardInfo wardingData = new WardInfo(null, null);

	public WardedBlockEntity(BlockPos worldPosition, BlockState blockState) {
		super(AWBlockEntities.WARDED_BLOCK, worldPosition, blockState);
	}

	public void setBlockToRestore(BlockState state, CompoundTag tag) {
		this.blockToRestore = new CapturedBlockInfo(state, tag);
		if (level != null) {
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	public void setBlockToRestore(CapturedBlockInfo block) {
		this.blockToRestore = block;
	}

	public boolean isCapturedBlockLootable() {
		return blockToRestore.capturedBlockEntityData().contains("LootTable");
	}

	public void setLootTableForCapturedBlock(Identifier lootTable, long seed) {
		// While it probably doesn't hurt to set a loot table always, it may cause weird effects with other mods etc...
		if (!isCapturedBlockLootable()) {
			return;
		}

		CompoundTag tag = blockToRestore.capturedBlockEntityData();
		tag.putString("LootTable", lootTable.toString());
		tag.putLong("LootTableSeed", seed);

		blockToRestore = new CapturedBlockInfo(blockToRestore.state(), tag);
	}

	public CapturedBlockInfo getBlockToRestore() {
		return blockToRestore;
	}

	/** The trap together with the loot of what is hidden. */
	public LootSettings settings() {
		RolledLoot loot = blockToRestore.capturedBlockEntityData().getString("LootTable").map(Identifier::tryParse).map(RolledLoot::of).orElse(null);
		return new LootSettings(Optional.ofNullable(loot).map(RolledLoot::table), loot == null ? 1 : loot.rolls(), trap.entity(), trap.entityData(), trap.effects(), trap.message());
	}

	public WardInfo getWard() {
		return wardingData;
	}

	/** What was hidden comes back, together with the trap. */
	public void activate(ServerLevel serverLevel, @Nullable Player player) {
		BlockPos pos = getBlockPos();
		restore();
		trap.springTrap(serverLevel, pos, player);
		if (wardingData.entityToSpawn() != null) {
			wardingData.entityToSpawn().spawn(serverLevel, pos.above(), EntitySpawnReason.TRIGGERED);
		}
		if (wardingData.effect() != null && player != null) {
			player.addEffect(new MobEffectInstance(wardingData.effect()));
		}
	}

	public void restore() {
		if (level == null || blockToRestore == null) return;

		level.setBlock(getBlockPos(), blockToRestore.state(), Block.UPDATE_ALL);
		HolderLookup.Provider provider = level.registryAccess();

		if (!blockToRestore.capturedBlockEntityData().isEmpty()) {
			BlockEntity be = BlockEntity.loadStatic(getBlockPos(), blockToRestore.state(), blockToRestore.capturedBlockEntityData(), provider);
			level.setBlockEntity(be);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);

		blockToRestore = input.read("block_capture", CapturedBlockInfo.CODEC).orElse(CapturedBlockInfo.EMPTY);
		wardingData = input.read("ward_info", WardInfo.CODEC).orElse(new WardInfo(null, null));
		trap = input.read("trap", LootSettings.CODEC).orElse(LootSettings.EMPTY);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);

		output.store("block_capture", CapturedBlockInfo.CODEC, blockToRestore);
		output.store("ward_info", WardInfo.CODEC, wardingData);
		if (!trap.isEmpty()) {
			output.store("trap", LootSettings.CODEC, trap);
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public @org.jspecify.annotations.Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
