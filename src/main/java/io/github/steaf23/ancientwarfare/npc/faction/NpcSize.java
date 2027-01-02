package io.github.steaf23.ancientwarfare.npc.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** How tall an npc can be, in blocks, and how wide it is compared to others of its height. */
public record NpcSize(float minHeight, float maxHeight, float thinness) {

	/** The height of the model. */
	public static final float MODEL_HEIGHT = 1.8f;
	public static final NpcSize DEFAULT = new NpcSize(1.7f, 1.8f, 1);

	public static final Codec<NpcSize> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.FLOAT.fieldOf("min_height").forGetter(NpcSize::minHeight),
			Codec.FLOAT.fieldOf("max_height").forGetter(NpcSize::maxHeight),
			Codec.FLOAT.fieldOf("thinness").forGetter(NpcSize::thinness)
	).apply(i, NpcSize::new));

	public float randomScale(RandomSource random) {
		return Mth.lerp(random.nextFloat(), minHeight, maxHeight) / MODEL_HEIGHT;
	}
}
