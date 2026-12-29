package io.github.steaf23.ancientwarfare.structure.block.sound;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * What a sound block plays, and when.
 *
 * @param minDelay seconds between two sounds
 * @param onEntry  play when a player comes near, instead of all the time
 * @param once     only the first time a player comes near
 * @param inRange  only play while a player is near
 * @param repetitions how many times it plays before it goes silent, 0 when it never does
 * @param stopsWhenClaimed the sounds end when the structure is claimed
 */
public record SoundSettings(List<Entry> sounds, int minDelay, int maxDelay, boolean random, boolean onEntry, boolean once, boolean inRange,
							int playerRange, int soundRange, int repetitions, Time time, boolean stopsWhenClaimed) {
	public static final SoundSettings EMPTY = new SoundSettings(List.of(), 0, 0, false, false, false, false, 20, 16, 0, Time.ANY, false);

	public static final Codec<SoundSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
			Entry.CODEC.listOf().optionalFieldOf("sounds", List.of()).forGetter(SoundSettings::sounds),
			Codec.INT.optionalFieldOf("min_delay", 0).forGetter(SoundSettings::minDelay),
			Codec.INT.optionalFieldOf("max_delay", 0).forGetter(SoundSettings::maxDelay),
			Codec.BOOL.optionalFieldOf("random", false).forGetter(SoundSettings::random),
			Codec.BOOL.optionalFieldOf("on_entry", false).forGetter(SoundSettings::onEntry),
			Codec.BOOL.optionalFieldOf("once", false).forGetter(SoundSettings::once),
			Codec.BOOL.optionalFieldOf("in_range", false).forGetter(SoundSettings::inRange),
			Codec.INT.optionalFieldOf("player_range", 20).forGetter(SoundSettings::playerRange),
			Codec.INT.optionalFieldOf("sound_range", 16).forGetter(SoundSettings::soundRange),
			Codec.INT.optionalFieldOf("repetitions", 0).forGetter(SoundSettings::repetitions),
			Codec.INT.xmap(id -> Time.values()[Math.floorMod(id, Time.values().length)], Time::ordinal).optionalFieldOf("time", Time.ANY).forGetter(SoundSettings::time),
			Codec.BOOL.optionalFieldOf("stops_when_claimed", false).forGetter(SoundSettings::stopsWhenClaimed)
	).apply(i, SoundSettings::new));

	private static final int MAX_SOUNDS = 64;
	private static final int MAX_DELAY = 3600;

	public SoundSettings {
		sounds = sounds.size() > MAX_SOUNDS ? List.copyOf(sounds.subList(0, MAX_SOUNDS)) : List.copyOf(sounds);
		minDelay = Math.clamp(minDelay, 0, MAX_DELAY);
		maxDelay = Math.clamp(maxDelay, 0, MAX_DELAY);
		playerRange = Math.clamp(playerRange, 1, 256);
		soundRange = Math.clamp(soundRange, 16, 256);
		repetitions = Math.clamp(repetitions, 0, 999);
	}

	public enum Time {
		ANY, DAY, NIGHT
	}

	/** @param length in seconds */
	public record Entry(Identifier sound, float length, int volume) {
		public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
				Identifier.CODEC.fieldOf("sound").forGetter(Entry::sound),
				Codec.FLOAT.optionalFieldOf("length", 5f).forGetter(Entry::length),
				Codec.INT.optionalFieldOf("volume", 100).forGetter(Entry::volume)
		).apply(i, Entry::new));
	}
}
