package io.github.steaf23.ancientwarfare.structure.block.decor;

import net.minecraft.core.HolderGetter;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** A coffin opens its lid slowly and lets out what is inside when it is open. */
public class CoffinBlockEntity extends LootDecorBlockEntity {
	private static final float OPEN_ANGLE = 15;

	private boolean opening = false;
	private boolean open = false;
	private int openTime = 0;

	public CoffinBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.COFFIN, pos, state);
	}

	public CoffinBlock.Kind kind() {
		return getBlockState().getBlock() instanceof CoffinBlock coffin ? coffin.kind() : CoffinBlock.Kind.OAK;
	}

	public boolean isOpen() {
		return open;
	}

	@Override
	public void open(Player player) {
		if (level != null && !opening && !open) {
			opening = true;
			level.playSound(null, getBlockPos(), kind().sound(), SoundSource.BLOCKS, 1, 1);
			sync();
		}
	}

	public static void tick(Level level, BlockPos pos, BlockState state, CoffinBlockEntity be) {
		if (!be.opening || be.open) {
			return;
		}
		be.openTime++;
		if (be.openTime >= be.kind().openTime() && !level.isClientSide()) {
			be.open = true;
			be.dropLoot(pos.above(), level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 100, false));
			be.sync();
		}
	}

	/** Degrees the lid has turned. */
	public float lidAngle(float partialTick) {
		if (open) {
			return OPEN_ANGLE;
		}
		float progress = opening ? Math.clamp((openTime + partialTick) / kind().openTime(), 0, 1) : 0;
		return OPEN_ANGLE * progress * progress * (3 - 2 * progress);
	}

	private void sync() {
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		opening = input.getBooleanOr("opening", false);
		open = input.getBooleanOr("open", false);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("opening", opening);
		output.putBoolean("open", open);
	}

	/** Only the lid is sent, the loot stays a secret. */
	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("opening", opening);
		tag.putBoolean("open", open);
		return tag;
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
