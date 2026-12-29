package io.github.steaf23.ancientwarfare.client.structure.editor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** The server doesn't have the sounds, so the client tells it how long they are. */
final class SoundLength {
	private static final float UNKNOWN = 5;
	/** Where the first page of a Vorbis file has the samples per second. */
	private static final int RATE_OFFSET = 40;

	private SoundLength() {
	}

	/** In seconds. */
	static float of(Identifier sound) {
		Minecraft client = Minecraft.getInstance();
		WeighedSoundEvents event = client.getSoundManager().getSoundEvent(sound);
		if (event == null) {
			return UNKNOWN;
		}
		try (InputStream stream = client.getResourceManager().open(event.getSound(RandomSource.create()).getPath())) {
			return read(ByteBuffer.wrap(stream.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN));
		} catch (IOException e) {
			return UNKNOWN;
		}
	}

	/** The last page says how many samples there were until its end. */
	private static float read(ByteBuffer ogg) {
		if (ogg.limit() < RATE_OFFSET + 4) {
			return UNKNOWN;
		}
		int rate = ogg.getInt(RATE_OFFSET);
		for (int i = ogg.limit() - 14; i >= 0; i--) {
			if (ogg.get(i) == 'O' && ogg.get(i + 1) == 'g' && ogg.get(i + 2) == 'g' && ogg.get(i + 3) == 'S') {
				long samples = ogg.getLong(i + 6);
				return rate > 0 && samples > 0 ? (float) samples / rate : UNKNOWN;
			}
		}
		return UNKNOWN;
	}
}
