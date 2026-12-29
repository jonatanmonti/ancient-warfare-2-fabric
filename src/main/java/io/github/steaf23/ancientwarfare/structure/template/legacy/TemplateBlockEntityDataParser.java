package io.github.steaf23.ancientwarfare.structure.template.legacy;

public class TemplateBlockEntityDataParser {

	/** The names of the banner patterns used to be short. */
	public static String bannerPattern(String oldName) {
		return switch (oldName) {
			case "bs" -> "stripe_bottom";
			case "ts" -> "stripe_top";
			case "ls" -> "stripe_left";
			case "rs" -> "stripe_right";
			case "cs" -> "stripe_center";
			case "ms" -> "stripe_middle";
			case "drs" -> "stripe_downright";
			case "dls" -> "stripe_downleft";
			case "ss" -> "small_stripes";
			case "cr" -> "cross";
			case "sc" -> "straight_cross";
			case "bt" -> "triangle_bottom";
			case "tt" -> "triangle_top";
			case "bts" -> "triangles_bottom";
			case "tts" -> "triangles_top";
			case "ld" -> "diagonal_up_right";
			case "rd" -> "diagonal_up_left";
			case "lud" -> "diagonal_right";
			case "rud" -> "diagonal_left";
			case "mc" -> "circle";
			case "mr" -> "rhombus";
			case "vh" -> "half_vertical";
			case "hh" -> "half_horizontal";
			case "vhr" -> "half_vertical_right";
			case "hhb" -> "half_horizontal_bottom";
			case "bo" -> "border";
			case "cbo" -> "curly_border";
			case "gra" -> "gradient";
			case "gru" -> "gradient_up";
			case "bri" -> "bricks";
			case "cre" -> "creeper";
			case "sku" -> "skull";
			case "flo" -> "flower";
			case "moj" -> "mojang";
			case "glb" -> "globe";
			case "pig" -> "piglin";
			case "flw" -> "flow";
			case "gus" -> "guster";
			default -> "";
		};
	}
}
