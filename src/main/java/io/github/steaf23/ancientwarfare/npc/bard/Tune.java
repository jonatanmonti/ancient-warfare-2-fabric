package io.github.steaf23.ancientwarfare.npc.bard;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * The songs that a bard knows.
 */
public enum Tune implements StringRepresentable {
	DRUMS("drums-103", 75),
	LORD("lord-112", 56),
	MASTER("master-122", 33),
	LUTE_PLAYER("suonatore_di_liuto", 28),
	TELLER("teller-130-1", 20),
	STORYTELLER("teller-130-2", 30);

	public static final Codec<Tune> CODEC = StringRepresentable.fromEnum(Tune::values);

	private final String file;
	private final int seconds;

	Tune(String file, int seconds) {
		this.file = file;
		this.seconds = seconds;
	}

	public String getFile() {
		return file;
	}

	public int getSeconds() {
		return seconds;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}
}
