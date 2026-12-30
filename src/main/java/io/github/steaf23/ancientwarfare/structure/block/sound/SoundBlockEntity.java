package io.github.steaf23.ancientwarfare.structure.block.sound;

import net.minecraft.core.HolderGetter;
import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SoundBlockEntity extends BlockEntity {
	private static final long MIN_TIME_BETWEEN_ENTRIES = 1200;
	private static final Codec<Map<UUID, Long>> VISITS_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG);

	private SoundSettings settings = SoundSettings.EMPTY;
	private BlockState disguise = Blocks.AIR.defaultBlockState();
	/** When each player was last near. */
	private final Map<UUID, Long> visits = new HashMap<>();
	private int cooldown = 0;
	private int next = 0;
	private int played = 0;
	private boolean stopped = false;

	public SoundBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.SOUND_BLOCK, pos, state);
	}

	public BlockState disguise() {
		return disguise;
	}

	public void setDisguise(BlockState disguise) {
		this.disguise = disguise;
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	public void setSettings(SoundSettings settings) {
		this.settings = settings;
		setChanged();
	}

	public SoundSettings settings() {
		return settings;
	}

	/** Starts from the beginning with other settings, also for who already heard it. */
	public void edit(SoundSettings settings) {
		this.settings = settings;
		visits.clear();
		cooldown = 0;
		next = 0;
		played = 0;
		stopped = false;
		setChanged();
		if (level != null) {
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	/** Called when the structure is claimed. */
	public void onClaimed() {
		if (settings.stopsWhenClaimed()) {
			stopped = true;
			setChanged();
		}
	}

	public static void tick(Level level, BlockPos pos, BlockState state, SoundBlockEntity be) {
		if (be.cooldown > 0) {
			be.cooldown--;
			return;
		}
		if (be.stopped || be.settings.sounds().isEmpty() || !be.isRightTime(level)) {
			return;
		}
		if (be.settings.onEntry()) {
			be.checkEntries(level, pos);
		} else if (!be.settings.inRange() || level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, be.settings.playerRange())) {
			be.play(level, pos);
			if (be.settings.repetitions() > 0 && ++be.played >= be.settings.repetitions()) {
				be.stopped = true;
			}
			be.setChanged();
		}
	}

	private boolean isRightTime(Level level) {
		return switch (settings.time()) {
			case ANY -> true;
			case DAY -> level.isBrightOutside();
			case NIGHT -> level.isDarkOutside();
		};
	}

	private void checkEntries(Level level, BlockPos pos) {
		cooldown = 20;
		boolean entered = false;
		double range = settings.playerRange() * settings.playerRange();
		for (Player player : level.players()) {
			if (player.isSpectator() || player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > range) {
				continue;
			}
			Long last = visits.put(player.getUUID(), level.getGameTime());
			entered |= last == null || !settings.once() && level.getGameTime() - last > MIN_TIME_BETWEEN_ENTRIES;
			setChanged();
		}
		if (entered) {
			play(level, pos);
		}
	}

	private void play(Level level, BlockPos pos) {
		int index = settings.random() ? level.getRandom().nextInt(settings.sounds().size()) : next++ % settings.sounds().size();
		SoundSettings.Entry entry = settings.sounds().get(index);
		float volume = settings.soundRange() / 16f * entry.volume() / 100f;
		level.playSound(null, pos, SoundEvent.createVariableRangeEvent(entry.sound()), SoundSource.AMBIENT, volume, 1);
		int spread = Math.max(0, settings.maxDelay() - settings.minDelay()) * 20;
		cooldown = (int) (entry.length() * 20) + settings.minDelay() * 20 + (spread > 0 ? level.getRandom().nextInt(spread) : 0);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		settings = input.read("sound_settings", SoundSettings.CODEC).orElse(SoundSettings.EMPTY);
		disguise = input.read("disguise", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
		visits.clear();
		input.read("visits", VISITS_CODEC).ifPresent(visits::putAll);
		played = input.getIntOr("played", 0);
		stopped = input.getBooleanOr("stopped", false);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("sound_settings", SoundSettings.CODEC, settings);
		if (!disguise.isAir()) {
			output.store("disguise", BlockState.CODEC, disguise);
		}
		output.store("visits", VISITS_CODEC, visits);
		output.putInt("played", played);
		output.putBoolean("stopped", stopped);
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
