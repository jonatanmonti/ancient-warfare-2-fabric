package io.github.steaf23.ancientwarfare.npc.entity.playerowned;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.Map;

/**
 * The experience of an npc: one level for everything it did, which gives health, and one for each kind of work, which makes it better at that.
 */
public class NpcLevels {

	private record Entry(int xp, int level) {
		private static final Entry NONE = new Entry(0, 0);
		private static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("xp").forGetter(Entry::xp),
				Codec.INT.fieldOf("level").forGetter(Entry::level)
		).apply(i, Entry::new));
	}

	private static final Codec<Map<String, Entry>> CODEC = Codec.unboundedMap(Codec.STRING, Entry.CODEC);

	private Entry base = Entry.NONE;
	private final Map<String, Entry> types = new HashMap<>();

	public int getBaseLevel() {
		return base.level;
	}

	public int getLevel(String type) {
		return types.getOrDefault(type, Entry.NONE).level;
	}

	/** Returns whether a level was gained. */
	public boolean add(String type, int amount, int maxLevel) {
		Entry oldBase = base;
		Entry old = types.getOrDefault(type, Entry.NONE);
		Entry updated = gain(old, amount, 1, maxLevel);
		types.put(type, updated);
		base = gain(base, amount, 0, maxLevel);
		return updated.level != old.level || base.level != oldBase.level;
	}

	private static Entry gain(Entry entry, int amount, int offset, int maxLevel) {
		int xp = entry.xp + amount;
		int level = entry.level;
		while (level < maxLevel && xp >= xpToLevel(level + offset)) {
			xp -= xpToLevel(level + offset);
			level++;
		}
		return new Entry(xp, level);
	}

	private static int xpToLevel(int level) {
		return (level + 3) * (level + 3);
	}

	public void read(ValueInput values) {
		base = values.read("experience", Entry.CODEC).orElse(Entry.NONE);
		types.clear();
		types.putAll(values.read("experience_by_type", CODEC).orElse(Map.of()));
	}

	public void write(ValueOutput values) {
		values.store("experience", Entry.CODEC, base);
		values.store("experience_by_type", CODEC, types);
	}
}
