package io.github.steaf23.ancientwarfare.structure.block.decor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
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
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Who is tied to a stake. It's not a real creature, it only looks like one. */
public class StakeBlockEntity extends BlockEntity {
	private Victim victim = Victim.NONE;

	/** @param burns whether the creature is on fire, not the wood under it */
	public record Victim(Optional<Identifier> entity, boolean burns) {
		public static final Victim NONE = new Victim(Optional.empty(), false);
		public static final Codec<Victim> CODEC = RecordCodecBuilder.create(i -> i.group(
				Identifier.CODEC.optionalFieldOf("entity").forGetter(Victim::entity),
				Codec.BOOL.optionalFieldOf("burns", false).forGetter(Victim::burns)
		).apply(i, Victim::new));
	}

	public StakeBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.STAKE, pos, state);
	}

	public Victim victim() {
		return victim;
	}

	/** Also changes whether the wood is lit. */
	public void set(Victim victim, boolean lit) {
		this.victim = victim;
		setChanged();
		if (level != null && !level.isClientSide()) {
			StakeBlock.light(level, getBlockPos(), getBlockState(), lit, victim.burns());
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		victim = input.read("victim", Victim.CODEC).orElse(Victim.NONE);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("victim", Victim.CODEC, victim);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
