package io.github.steaf23.ancientwarfare.structure.gate;

import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringRepresentable;

public enum GateType implements StringRepresentable {
	VERTICAL_WOODEN("vertical_wooden", Motion.RISE, true),
	VERTICAL_IRON("vertical_iron", Motion.RISE, false),
	SINGLE_WOOD("single_wood", Motion.SLIDE, true),
	SINGLE_IRON("single_iron", Motion.SLIDE, false),
	DOUBLE_WOOD("double_wood", Motion.SPLIT, true),
	DOUBLE_IRON("double_iron", Motion.SPLIT, false),
	DRAWBRIDGE("drawbridge", Motion.ROTATE, true);

	public static final Codec<GateType> CODEC = StringRepresentable.fromEnum(GateType::values);
	public static final int MAX_HEALTH = 80;

	private final String id;
	private final Motion motion;
	private final boolean wooden;

	GateType(String id, Motion motion, boolean wooden) {
		this.id = id;
		this.motion = motion;
		this.wooden = wooden;
	}

	/** How it gets out of the way. */
	public enum Motion {
		RISE, SLIDE, SPLIT, ROTATE
	}

	@Override
	public String getSerializedName() {
		return id;
	}

	public Motion motion() {
		return motion;
	}

	public boolean isWooden() {
		return wooden;
	}

	/** In blocks per tick, or degrees for the drawbridge. */
	public float speed() {
		return motion == Motion.ROTATE ? 1 : 0.025f;
	}

	/** How far it moves to be open. */
	public float distance(int width, int height) {
		return switch (motion) {
			case RISE -> height;
			case SLIDE -> width;
			case SPLIT -> width * 0.5f;
			case ROTATE -> 90;
		};
	}

	public SoundEvent moveSound() {
		return wooden ? AWSounds.WOODEN_GATE : AWSounds.IRON_GATE;
	}

	public SoundEvent hurtSound() {
		return wooden ? SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR : SoundEvents.ZOMBIE_ATTACK_IRON_DOOR;
	}

	public SoundEvent breakSound() {
		return wooden ? AWSounds.WOODEN_GATE_BREAK : AWSounds.IRON_GATE_BREAK;
	}
}
