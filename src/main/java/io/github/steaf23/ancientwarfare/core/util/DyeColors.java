package io.github.steaf23.ancientwarfare.core.util;

import net.minecraft.world.item.DyeColor;

/** The colors that the dyes have on wool and leather. */
public class DyeColors {

	public static int of(DyeColor color) {
		return switch (color) {
			case WHITE -> 0xf9fffe;
			case ORANGE -> 0xf9801d;
			case MAGENTA -> 0xc74ebd;
			case LIGHT_BLUE -> 0x3ab3da;
			case YELLOW -> 0xfed83d;
			case LIME -> 0x80c71f;
			case PINK -> 0xf38baa;
			case GRAY -> 0x474f52;
			case LIGHT_GRAY -> 0x9d9d97;
			case CYAN -> 0x169c9c;
			case PURPLE -> 0x8932b8;
			case BLUE -> 0x3c44aa;
			case BROWN -> 0x835432;
			case GREEN -> 0x5e7c16;
			case RED -> 0xb02e26;
			case BLACK -> 0x1d1d21;
		};
	}
}
