package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import io.github.steaf23.ancientwarfare.npc.bard.SongSettings;
import io.github.steaf23.ancientwarfare.npc.bard.Tune;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Plays songs, while doing something else.
 */
public class SingGoal extends Goal {

	private static final int PLAYER_RANGE = 20;
	private static final int CHECK_TIME = 20;
	private static final float VOLUME = 2.0f;

	private final BaseNpc npc;
	private final BooleanSupplier isBard;
	private long nextSong;
	private int lastTune = -1;

	public SingGoal(BaseNpc npc, BooleanSupplier isBard) {
		this.npc = npc;
		this.isBard = isBard;
	}

	@Override
	public boolean canUse() {
		SongSettings songs = npc.getSongs();
		long time = npc.level().getGameTime();
		if (!isBard.getAsBoolean() || songs.tunes().isEmpty() || time < nextSong || npc.isSleeping()) {
			return false;
		}
		nextSong = time + CHECK_TIME;
		return !songs.onlyForPlayers() || npc.level().getNearestPlayer(npc, PLAYER_RANGE) != null;
	}

	@Override
	public boolean canContinueToUse() {
		return false;
	}

	@Override
	public void start() {
		SongSettings songs = npc.getSongs();
		List<Tune> tunes = songs.tunes();
		if (songs.random() && tunes.size() > 1) {
			// Any song but the last one.
			lastTune = Math.floorMod(lastTune + 1 + npc.getRandom().nextInt(tunes.size() - 1), tunes.size());
		} else {
			lastTune = (lastTune + 1) % tunes.size();
		}
		Tune tune = tunes.get(lastTune);
		npc.level().playSound(null, npc, AWSounds.TUNES.get(tune), SoundSource.NEUTRAL, VOLUME, 1);
		nextSong = npc.level().getGameTime() + 20L * (tune.getSeconds() + songs.pause());
	}
}
