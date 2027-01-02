package io.github.steaf23.ancientwarfare.structure.protection;

import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import io.github.steaf23.ancientwarfare.core.util.Ownership;
import io.github.steaf23.ancientwarfare.npc.faction.Faction;
import io.github.steaf23.ancientwarfare.structure.block.factionbanner.FactionBannerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public class ProtectionFlagBlockEntity extends FactionBannerBlockEntity {
	private @Nullable NameAndId owner;

	public ProtectionFlagBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.PROTECTION_FLAG, pos, state);
	}

	public @Nullable NameAndId owner() {
		return owner;
	}

	/** Nobody can touch what it protects until it is claimed, and then only the owner and friends. */
	public boolean isProtectedFrom(Player player) {
		return owner == null || !Ownership.isFriend(owner, player);
	}

	/** It still belongs to whoever claimed it. */
	@Override
	public ItemStack getItem() {
		ItemStack stack = super.getItem();
		if (owner != null) {
			CompoundTag data = new CompoundTag();
			data.store("owner", NameAndId.CODEC, owner);
			stack.set(DataComponents.BLOCK_ENTITY_DATA, TypedEntityData.of(getType(), data));
		}
		return stack;
	}

	void claim(ServerLevel level, ServerPlayer player) {
		if (owner != null) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.flag.owner", owner.name()));
			return;
		}
		StructureMap map = StructureMap.get(level);
		StructureMap.Placed structure = map.structureAt(getBlockPos());
		if (structure == null || !StructureProtection.checkConquered(level, structure.bounds(), player)) {
			return;
		}
		StructureProtection.silence(level, structure.bounds());
		owner = Ownership.of(player);
		setChanged();
		level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		map.conquer(structure);
		StructureHeader header = StructureLibrary.header(structure.id());
		player.sendOverlayMessage(Component.translatable("message.ancientwarfare.flag.conquered", header == null ? structure.id().getPath() : header.name()));
		level.playSound(null, getBlockPos(), AWSounds.PROTECTION_FLAG_CLAIM, SoundSource.BLOCKS, 1, 1);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		owner = input.read("owner", NameAndId.CODEC).orElse(null);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("owner", NameAndId.CODEC, owner);
	}
}
