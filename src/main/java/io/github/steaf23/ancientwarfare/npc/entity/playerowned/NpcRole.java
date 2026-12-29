package io.github.steaf23.ancientwarfare.npc.entity.playerowned;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * What a player owned npc was hired for. What it does exactly also depends on what it holds, see {@link PlayerOwnedNpc#getSubtype()}.
 */
public enum NpcRole implements StringRepresentable {
	WORKER("worker"),
	COMBAT("combat"),
	PRIEST("priest"),
	COURIER("courier"),
	TRADER("trader"),
	BARD("bard"),
	SIEGE_ENGINEER("siege_engineer");

	public static final Codec<NpcRole> CODEC = StringRepresentable.fromEnum(NpcRole::values);

	private final String name;

	NpcRole(String name) {
		this.name = name;
	}

	/** Whether it looks for enemies instead of running away, and stays awake at night. */
	public boolean fights() {
		return this == COMBAT || this == SIEGE_ENGINEER;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
