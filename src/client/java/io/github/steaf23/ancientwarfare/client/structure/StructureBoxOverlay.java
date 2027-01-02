package io.github.steaf23.ancientwarfare.client.structure;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** The boxes of the structures nearby, after /awstructure showBoundingBoxes. */
public class StructureBoxOverlay {
	private static List<BoundingBox> boxes = List.of();

	public static void setBoxes(List<BoundingBox> shown) {
		boxes = shown;
	}

	public static List<BoundingBox> boxes() {
		return boxes;
	}

	public static void draw(LevelRenderContext context) {
		for (BoundingBox box : boxes) {
			CornerOverlay.drawBox(context, AABB.of(box), 0.2f, 0.3f, 1);
		}
	}
}
