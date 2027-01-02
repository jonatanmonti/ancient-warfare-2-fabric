package io.github.steaf23.ancientwarfare.structure.gate;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringRepresentable;

public enum GateType implements StringRepresentable {
	VERTICAL_WOODEN("vertical_wooden", Motion.RISE, true, AWConfig.gateVerticalWoodenHealth),
	VERTICAL_IRON("vertical_iron", Motion.RISE, false, AWConfig.gateVerticalIronHealth),
	SINGLE_WOOD("single_wood", Motion.SLIDE, true, AWConfig.gateSingleWoodHealth),
	SINGLE_IRON("single_iron", Motion.SLIDE, false, AWConfig.gateSingleIronHealth),
	DOUBLE_WOOD("double_wood", Motion.SPLIT, true, AWConfig.gateDoubleWoodHealth),
	DOUBLE_IRON("double_iron", Motion.SPLIT, false, AWConfig.gateDoubleIronHealth),
	DRAWBRIDGE("drawbridge", Motion.ROTATE, true, AWConfig.drawbridgeHealth);

	public static final Codec<GateType> CODEC = StringRepresentable.fromEnum(GateType::values);

	private final String id;
	private final Motion motion;
	private final boolean wooden;
	private final int maxHealth;

	GateType(String id, Motion motion, boolean wooden, int maxHealth) {
		this.id = id;
		this.motion = motion;
		this.wooden = wooden;
		this.maxHealth = maxHealth;
	}

	/** How it gets out of the way. */
	public enum Motion {
		RISE, SLIDE, SPLIT, ROTATE
	}

	@Override
	public String getSerializedName() {
		return id;
	}

	public int maxHealth() {
		return maxHealth;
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
