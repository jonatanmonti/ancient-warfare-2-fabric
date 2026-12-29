package io.github.steaf23.ancientwarfare.client.structure.gate;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/** The pieces of one block of a gate, by Shadowmage. */
final class GateModel {
	static final ModelPart WALL = bake(new Cubes().add(0, 0, -1, -16, -8, 2, 16, 16));
	static final ModelPart BARS = bake(new Cubes()
			.add(0, 75, -1, -13, -8, 2, 2, 16)
			.add(0, 33, -1, -5, -8, 2, 2, 16)
			.add(0, 52, -1, -16, -5, 2, 3, 2).add(0, 58, -1, -11, -5, 2, 6, 2).add(0, 67, -1, -3, -5, 2, 3, 2)
			.add(27, 52, -1, -16, 3, 2, 3, 2).add(27, 58, -1, -11, 3, 2, 6, 2).add(27, 67, -1, -3, 3, 2, 3, 2));
	static final ModelPart TOP = bake(new Cubes()
			.add(41, 26, 4, -16, -8, 2, 6, 16).add(39, 0, 1, -16, -8, 3, 8, 16)
			.add(39, 0, -4, -16, -8, 3, 8, 16).add(41, 26, -6, -16, -8, 2, 6, 16));
	static final ModelPart SIDE = bake(side(new Cubes()));
	static final ModelPart CORNER = bake(side(new Cubes())
			.add(39, 49, 1, -16, 0, 3, 8, 8).add(39, 66, 4, -16, -2, 2, 6, 10)
			.add(62, 49, -4, -16, 0, 3, 8, 8).add(64, 66, -6, -16, -2, 2, 6, 10));

	static final ModelPart BRIDGE_BASE = bake(new Cubes().add(0, 0, -8, -8, -8, 16, 16, 16));
	static final ModelPart BRIDGE_WALL = bake(new Cubes().add(0, 33, -8, -8, -8, 16, 16, 8));
	static final ModelPart BRIDGE_TOP = bake(new Cubes().add(49, 58, -8, -8, 0, 16, 9, 3).add(49, 72, -8, -8, 3, 16, 6, 3));
	static final ModelPart BRIDGE_SIDE_1 = bake(bridgeSide1());
	static final ModelPart BRIDGE_SIDE_2 = bake(bridgeSide2());
	static final ModelPart BRIDGE_CORNER_1 = bake(bridgeSide1().add(49, 34, -8, -8, 0, 6, 9, 3).add(49, 47, -8, -8, 3, 10, 6, 3));
	static final ModelPart BRIDGE_CORNER_2 = bake(bridgeSide2().add(49, 34, 2, -8, 0, 6, 9, 3).add(49, 47, -2, -8, 3, 10, 6, 3));

	private GateModel() {
	}

	private static Cubes side(Cubes cubes) {
		return cubes.add(39, 83, 1, -16, -8, 3, 16, 8).add(62, 83, 4, -16, -8, 2, 16, 6)
				.add(39, 108, -4, -16, -8, 3, 16, 8).add(62, 108, -6, -16, -8, 2, 16, 6);
	}

	private static Cubes bridgeSide1() {
		return new Cubes().add(0, 58, -2, -8, 0, 10, 16, 3).add(27, 58, 2, -8, 3, 6, 16, 3);
	}

	private static Cubes bridgeSide2() {
		return new Cubes().add(0, 58, -8, -8, 0, 10, 16, 3).add(27, 58, -8, -8, 3, 6, 16, 3);
	}

	private static ModelPart bake(Cubes cubes) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("piece", cubes.builder, PartPose.ZERO);
		return LayerDefinition.create(mesh, 256, 256).bakeRoot().getChild("piece");
	}

	private static class Cubes {
		private final CubeListBuilder builder = CubeListBuilder.create();

		private Cubes add(int u, int v, float x, float y, float z, float width, float height, float depth) {
			builder.texOffs(u, v).addBox(x, y, z, width, height, depth);
			return this;
		}
	}
}
