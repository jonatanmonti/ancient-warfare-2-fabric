package io.github.steaf23.ancientwarfare.client.structure.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.structure.block.decor.CoffinBlock;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** The wooden coffin by Sir Squidly and the stone one by Silentine. */
public class CoffinModel {
	private static final float HALF_PI = (float) (Math.PI / 2);
	private static final float SIDE = 0.11519173f;
	private static final float SLANT = 0.43633232f;

	private static final ModelPart WOODEN = wooden().bakeRoot();
	private static final ModelPart STONE = stone().bakeRoot();

	private static LayerDefinition wooden() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition base = mesh.getRoot().addOrReplaceChild("base", CubeListBuilder.create(), PartPose.ZERO);
		box(base, "right_2", 0, 35, 1, 9, 26, -5, 15, -7.89f, -SIDE);
		box(base, "bottom", 24, 47, 16, 1, 32, -8, 22.9f, -8, 0);
		box(base, "left_2", 0, 0, 1, 9, 26, 4, 15, -7.89f, SIDE);
		box(base, "foot", 0, 10, 10, 9, 1, -5, 15, -8, 0);
		box(base, "head", 0, 0, 10, 9, 1, -5, 15, 23, 0);
		box(base, "right_1", 28, 45, 1, 9, 7, -7.96f, 15, 17.75f, SLANT);
		box(base, "left_1", 28, 10, 1, 9, 7, 7.05f, 15, 17.3f, -SLANT);
		PartDefinition lid = box(mesh.getRoot(), "lid", 24, 0, 16, 0, 32, -8, 14.1f, -8, 0);
		box(lid, "right_1", 118, 45, 1, 1, 7, 0, -0.1f, 25.6f, SLANT);
		box(lid, "right_2", 90, 27, 1, 1, 26, 3, -0.1f, 0, -SIDE);
		box(lid, "left_2", 90, 0, 1, 1, 26, 12, -0.09f, 0, SIDE);
		box(lid, "foot", 90, 2, 10, 1, 1, 3, -0.11f, 0, 0);
		box(lid, "left_1", 118, 18, 1, 1, 7, 15.1f, -0.1f, 25.2f, -SLANT);
		box(lid, "head", 90, 0, 10, 1, 1, 3, -0.11f, 31, 0);
		return LayerDefinition.create(mesh, 144, 80);
	}

	private static PartDefinition box(PartDefinition parent, String name, int u, int v, float width, float height, float depth, float x, float y, float z, float yRot) {
		return parent.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).addBox(0, 0, 0, width, height, depth), PartPose.offsetAndRotation(x, y, z, 0, yRot, 0));
	}

	private static LayerDefinition stone() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition base = mesh.getRoot().addOrReplaceChild("base", CubeListBuilder.create().texOffs(-48, 0).addBox(-12, -4, -24, 24, 4, 48), PartPose.offset(0, 24, 0));
		CubeListBuilder end = CubeListBuilder.create().texOffs(0, 52).addBox(-12, -12, -24, 24, 12, 4);
		CubeListBuilder side = CubeListBuilder.create().texOffs(0, 68).addBox(-24, -12, -12, 48, 12, 4);
		base.addOrReplaceChild("south", end, PartPose.ZERO);
		base.addOrReplaceChild("north", end, PartPose.rotation(0, (float) -Math.PI, 0));
		base.addOrReplaceChild("left", side, PartPose.rotation(0, HALF_PI, 0));
		base.addOrReplaceChild("right", side, PartPose.rotation(0, -HALF_PI, 0));
		PartDefinition lid = mesh.getRoot().addOrReplaceChild("lid", CubeListBuilder.create().texOffs(48, 0).addBox(-10, -37, -4, 20, 44, 4), PartPose.offsetAndRotation(0, 12, -15, -HALF_PI, 0, 0));
		lid.addOrReplaceChild("inside", CubeListBuilder.create().mirror().texOffs(2, 1).addBox(-9.5f, -36.5f, -3.5f, 19, 43, 3), PartPose.ZERO);
		return LayerDefinition.create(mesh, 128, 128);
	}

	private static Identifier texture(CoffinBlock.Kind kind) {
		return AncientWarfare.id("textures/entity/coffin/" + (kind.isStone() ? "stone_coffin_" : "coffin_") + kind.id() + ".png");
	}

	/** Draws it from the corner of the main block, for one that faces north. */
	public static void submit(CoffinBlock.Kind kind, boolean upright, float lidAngle, PoseStack pose, SubmitNodeCollector collector, int light, int overlay) {
		pose.pushPose();
		if (kind.isStone()) {
			pose.translate(0, 1.78f, -1);
			pose.rotateDegrees(Axis.XP, 180);
			scale(pose, 0.074f);
		} else {
			pose.translate(0.5f, upright ? 0.91f : 2.16f, upright ? 2.35f : 0.28f);
			pose.rotateDegrees(Axis.XP, upright ? 265 : 180);
			scale(pose, 0.09f);
		}
		ModelPart model = kind.isStone() ? STONE : WOODEN;
		var type = RenderTypes.entityCutout(texture(kind));
		collector.submitModelPart(model.getChild("base"), pose, type, light, overlay, null);

		// The lid turns by itself, its own pose stays the same for every coffin.
		float angle = -lidAngle;
		if (kind.isStone()) {
			pose.translate(0, 12 / 16f, -15 / 16f);
			pose.rotateDegrees(Axis.YP, angle);
			pose.translate(0, -12 / 16f, 15 / 16f);
		} else {
			pose.translate(-8 / 16f, 14.1f / 16f, 0);
			pose.rotateDegrees(Axis.ZP, angle);
			pose.translate(8 / 16f, -14.1f / 16f, 0);
		}
		collector.submitModelPart(model.getChild("lid"), pose, type, light, overlay, null);
		pose.popPose();
	}

	/** The scales of the original are for models measured in pixels. */
	private static void scale(PoseStack pose, float scale) {
		pose.scale(scale * 16, scale * 16, scale * 16);
	}
}
