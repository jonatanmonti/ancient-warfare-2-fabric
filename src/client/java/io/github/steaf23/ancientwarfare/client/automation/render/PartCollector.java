package io.github.steaf23.ancientwarfare.client.automation.render;

import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Remembers which parts of a machine are drawn, and where.
 */
public class PartCollector {

	private static final int WHITE = 0xffffffff;
	private static final int GLASS = 0x40ffffff;

	private final List<Entry> entries = new ArrayList<>();
	private final PoseStack pose = new PoseStack();
	private Identifier texture = texture("");

	private record Entry(ObjModel.Part part, Matrix4f transform, Identifier texture, boolean glass) {
	}

	private static Identifier texture(String name) {
		return AncientWarfare.id("textures/entity/torque/" + name + ".png");
	}

	public PartCollector useTexture(String name) {
		texture = texture(name);
		return this;
	}

	public PartCollector add(ObjModel.Part part) {
		return add(part, false);
	}

	public PartCollector addGlass(ObjModel.Part part) {
		return add(part, true);
	}

	private PartCollector add(ObjModel.Part part, boolean glass) {
		entries.add(new Entry(part, new Matrix4f(pose.last().pose()), texture, glass));
		return this;
	}

	/** Models are made for machines that face north. */
	public void face(Direction facing) {
		pose.translate(0.5f, 0.5f, 0.5f);
		switch (facing) {
			case UP -> pose.rotateDegrees(Axis.XP, 90);
			case DOWN -> pose.rotateDegrees(Axis.XP, -90);
			default -> pose.rotateDegrees(Axis.YP, 180 - facing.toYRot());
		}
		pose.translate(-0.5f, -0.5f, -0.5f);
	}

	public void move(double x, double y, double z) {
		pose.translate(x, y, z);
	}

	/** Turns what is drawn inside around the given point, which is in sixteenths of a block. */
	public void turned(Axis axis, float degrees, float x, float y, float z, Runnable content) {
		pose.pushPose();
		pose.translate(x / 16, y / 16, z / 16);
		pose.rotateDegrees(axis, degrees);
		pose.translate(-x / 16, -y / 16, -z / 16);
		content.run();
		pose.popPose();
	}

	/** Turns what is drawn inside around its center. */
	public void turned(Axis axis, float degrees, Runnable content) {
		turned(axis, degrees, 8, 8, 8, content);
	}

	/** Shows the cracks of a machine that is being broken. */
	public void submitCracks(PoseStack poseStack, SubmitNodeCollector collector, ModelFeatureRenderer.CrumblingOverlay cracks) {
		for (Entry entry : entries) {
			if (!entry.glass) {
				poseStack.pushPose();
				poseStack.mulPose(entry.transform);
				collector.order(1).submitCustomGeometry(poseStack, ModelBakery.DESTROY_TYPES.get(cracks.progress()), (last, buffer) ->
						entry.part.render(last, new SheetedDecalTextureGenerator(buffer, cracks.cameraPose(), 1), WHITE, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
				poseStack.popPose();
			}
		}
	}

	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay) {
		for (Entry entry : entries) {
			RenderType type = entry.glass ? RenderTypes.entityTranslucent(entry.texture) : RenderTypes.entityCutout(entry.texture);
			poseStack.pushPose();
			poseStack.mulPose(entry.transform);
			collector.submitCustomGeometry(poseStack, type, (last, buffer) -> entry.part.render(last, buffer, entry.glass ? GLASS : WHITE, light, overlay));
			poseStack.popPose();
		}
	}
}
