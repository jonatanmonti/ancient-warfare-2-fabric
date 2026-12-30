package io.github.steaf23.ancientwarfare.npc.bard;

import net.minecraft.nbt.NbtAccounter;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * What a bard plays, and when.
 * @param pause how many seconds it is quiet between two songs
 */
public record SongSettings(List<Tune> tunes, boolean random, boolean onlyForPlayers, int pause) {

	public static final int MAX_PAUSE = 600;
	public static final SongSettings DEFAULT = new SongSettings(List.of(Tune.values()), true, true, 60);

	public static final Codec<SongSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
			Tune.CODEC.listOf().fieldOf("tunes").forGetter(SongSettings::tunes),
			Codec.BOOL.fieldOf("random").forGetter(SongSettings::random),
			Codec.BOOL.fieldOf("only_for_players").forGetter(SongSettings::onlyForPlayers),
			Codec.INT.fieldOf("pause").forGetter(SongSettings::pause)
	).apply(i, SongSettings::new));

	public static final StreamCodec<ByteBuf, SongSettings> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC, NbtAccounter::defaultQuota);

	public SongSettings {
		tunes = tunes.stream().distinct().sorted().toList();
		pause = Math.clamp(pause, 0, MAX_PAUSE);
	}

	public SongSettings toggle(Tune tune) {
		List<Tune> result = new ArrayList<>(tunes);
		if (!result.remove(tune)) {
			result.add(tune);
		}
		return new SongSettings(result, random, onlyForPlayers, pause);
	}

	public SongSettings toggleRandom() {
		return new SongSettings(tunes, !random, onlyForPlayers, pause);
	}

	public SongSettings toggleOnlyForPlayers() {
		return new SongSettings(tunes, random, !onlyForPlayers, pause);
	}

	public SongSettings withPause(int seconds) {
		return new SongSettings(tunes, random, onlyForPlayers, seconds);
	}
}
