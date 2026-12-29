package io.github.steaf23.ancientwarfare.structure.block.statue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * What a statue looks like: a creature whose parts can be moved, turned and lost.
 *
 * @param model   one of the names of {@link #MODELS}
 * @param overall in blocks and degrees
 * @param parts   in blocks and radians, by the name of the part
 */
public record StatueInfo(String model, Transform overall, Map<String, Transform> parts) {
	public static final java.util.List<String> MODELS = java.util.List.of("Zombie", "Enderman", "Skeleton", "Vex", "Zombie Villager", "Elder Guardian", "Guardian");
	public static final StatueInfo DEFAULT = new StatueInfo("Zombie", Transform.NONE, Map.of());
	private static final int MAX_PARTS = 32;

	public static final Codec<StatueInfo> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.optionalFieldOf("model", "Zombie").forGetter(StatueInfo::model),
			Transform.CODEC.optionalFieldOf("overall", Transform.NONE).forGetter(StatueInfo::overall),
			Codec.unboundedMap(Codec.STRING, Transform.CODEC).optionalFieldOf("parts", Map.of()).forGetter(StatueInfo::parts)
	).apply(i, StatueInfo::new));

	public StatueInfo {
		model = MODELS.contains(model) ? model : MODELS.getFirst();
		parts = parts.size() > MAX_PARTS ? Map.of() : Map.copyOf(parts);
	}

	public Transform part(String name) {
		return parts.getOrDefault(name, Transform.NONE);
	}

	public StatueInfo withModel(String model) {
		return new StatueInfo(model, overall, parts);
	}

	public StatueInfo withOverall(UnaryOperator<Transform> change) {
		return new StatueInfo(model, change.apply(overall), parts);
	}

	public StatueInfo withPart(String name, UnaryOperator<Transform> change) {
		Map<String, Transform> changed = new HashMap<>(parts);
		Transform transform = change.apply(part(name));
		if (transform.equals(Transform.NONE)) {
			changed.remove(name);
		} else {
			changed.put(name, transform);
		}
		return new StatueInfo(model, overall, changed);
	}

	public record Transform(float x, float y, float z, float rotX, float rotY, float rotZ, float scale) {
		public static final Transform NONE = new Transform(0, 0, 0, 0, 0, 0, 1);
		private static final float MAX_OFFSET = 16;

		public static final Codec<Transform> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.FLOAT.optionalFieldOf("x", 0f).forGetter(Transform::x),
				Codec.FLOAT.optionalFieldOf("y", 0f).forGetter(Transform::y),
				Codec.FLOAT.optionalFieldOf("z", 0f).forGetter(Transform::z),
				Codec.FLOAT.optionalFieldOf("rot_x", 0f).forGetter(Transform::rotX),
				Codec.FLOAT.optionalFieldOf("rot_y", 0f).forGetter(Transform::rotY),
				Codec.FLOAT.optionalFieldOf("rot_z", 0f).forGetter(Transform::rotZ),
				Codec.FLOAT.optionalFieldOf("scale", 1f).forGetter(Transform::scale)
		).apply(i, Transform::new));

		public Transform {
			x = limit(x, MAX_OFFSET);
			y = limit(y, MAX_OFFSET);
			z = limit(z, MAX_OFFSET);
			rotX = limit(rotX, 360);
			rotY = limit(rotY, 360);
			rotZ = limit(rotZ, 360);
			scale = Float.isFinite(scale) ? Math.clamp(scale, 0.1f, 10) : 1;
		}

		private static float limit(float value, float max) {
			return Float.isFinite(value) ? Math.clamp(value, -max, max) : 0;
		}

		/** The values in order: offset, rotation and scale. */
		public float get(int index) {
			return switch (index) {
				case 0 -> x;
				case 1 -> y;
				case 2 -> z;
				case 3 -> rotX;
				case 4 -> rotY;
				case 5 -> rotZ;
				default -> scale;
			};
		}

		public Transform with(int index, float value) {
			float[] all = {x, y, z, rotX, rotY, rotZ, scale};
			all[index] = value;
			return new Transform(all[0], all[1], all[2], all[3], all[4], all[5], all[6]);
		}
	}
}
