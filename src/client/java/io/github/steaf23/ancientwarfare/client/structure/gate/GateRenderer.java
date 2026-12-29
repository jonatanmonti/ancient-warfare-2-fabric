package io.github.steaf23.ancientwarfare.client.structure.gate;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.structure.gate.GateEntity;
import io.github.steaf23.ancientwarfare.structure.gate.GateType;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;

/** Draws a gate block by block: a frame around it and the wall that moves. */
public class GateRenderer extends EntityRenderer<GateEntity, GateRenderer.State> {
	private static final Identifier WOOD = texture("gate_wood_1");
	private static final Identifier IRON = texture("gate_iron_1");
	private static final Identifier BRIDGE = texture("gate_bridge_wood_1");

	public static class State extends EntityRenderState {
		private GateType type = GateType.VERTICAL_WOODEN;
		private boolean wideOnX;
		private int width;
		private int height;
		private float edge;
		private boolean reverse;
		private Direction facing = Direction.NORTH;
		private int color = -1;
	}

	public GateRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	private static Identifier texture(String name) {
		return AncientWarfare.id("textures/entity/gate/" + name + ".png");
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(GateEntity gate, State state, float partialTick) {
		super.extractRenderState(gate, state, partialTick);
		state.type = gate.gateType();
		state.wideOnX = gate.isWideOnX();
		state.width = gate.width();
		state.height = gate.height();
		state.edge = gate.edge(partialTick);
		state.reverse = gate.first().getX() > gate.second().getX() || gate.first().getZ() < gate.second().getZ();
		state.facing = gate.facing();
		int light = 255 - (int) (gate.hurtAmount() * 255);
		state.color = ARGB.color(255, 255, light, light);
	}

	/** An opened bridge lies far outside the gate. */
	@Override
	protected AABB getBoundingBoxForCulling(GateEntity gate, float partialTick) {
		return AABB.encapsulatingFullBlocks(gate.first(), gate.second()).inflate(gate.gateType() == GateType.DRAWBRIDGE ? gate.height() : 0.5);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		pose.pushPose();
		pose.scale(-1, -1, 1);
		if (state.type == GateType.DRAWBRIDGE) {
			submitBridge(state, pose, collector);
		} else {
			submitGate(state, pose, collector);
		}
		pose.popPose();
	}

	private static void submitGate(State state, PoseStack pose, SubmitNodeCollector collector) {
		RenderType type = RenderTypes.entityCutout(state.type.isWooden() ? WOOD : IRON);
		float angle = state.wideOnX ? 90 : 0;
		for (int y = 0; y < state.height; y++) {
			for (int x = 0; x < state.width; x++) {
				boolean top = y == state.height - 1;
				boolean first = x == 0;
				boolean last = x == state.width - 1;
				if (top && !first && !last) {
					part(state, pose, collector, type, GateModel.TOP, x, y, angle);
				}
				if (first) {
					part(state, pose, collector, type, top ? GateModel.CORNER : GateModel.SIDE, x, y, angle);
				}
				if (last) {
					part(state, pose, collector, type, top ? GateModel.CORNER : GateModel.SIDE, x, y, angle + 180);
				}

				float wallX = x;
				float wallY = y;
				boolean visible;
				switch (state.type.motion()) {
					case SLIDE -> {
						wallX = state.reverse ? x - state.edge : x + state.edge;
						visible = state.reverse ? wallX > -0.5f : wallX < state.width - 0.5f;
					}
					case SPLIT -> {
						boolean left = x < state.width * 0.5f;
						wallX = left ? x - state.edge : x + state.edge;
						visible = left ? wallX > -0.5f : wallX <= state.width - 0.475f;
					}
					default -> {
						wallY = y + state.edge;
						visible = wallY <= state.height - 0.475f;
					}
				}
				if (visible) {
					part(state, pose, collector, type, state.type.isWooden() ? GateModel.WALL : GateModel.BARS, wallX, wallY, angle);
				}
			}
		}
	}

	private static void submitBridge(State state, PoseStack pose, SubmitNodeCollector collector) {
		RenderType type = RenderTypes.entityCutout(BRIDGE);
		boolean invert = state.facing == Direction.SOUTH || state.facing == Direction.EAST;
		pose.translate(0, -0.5f, 0);
		pose.rotateDegrees(state.wideOnX ? Axis.XP : Axis.ZP, invert ? -state.edge : state.edge);
		if (invert) {
			pose.rotateDegrees(Axis.YP, 180);
		}
		float angle = state.wideOnX ? 180 : 90;
		for (int y = 0; y < state.height; y++) {
			for (int x = 0; x < state.width; x++) {
				boolean first = x == 0;
				boolean last = x == state.width - 1;
				if (y == 0) {
					part(state, pose, collector, type, GateModel.BRIDGE_BASE, x, y, angle);
				} else {
					part(state, pose, collector, type, GateModel.BRIDGE_WALL, x, y, angle);
				}
				if (y == state.height - 1) {
					part(state, pose, collector, type, first ? GateModel.BRIDGE_CORNER_1 : last ? GateModel.BRIDGE_CORNER_2 : GateModel.BRIDGE_TOP, x, y, angle);
				} else if (y > 0 && first) {
					part(state, pose, collector, type, GateModel.BRIDGE_SIDE_1, x, y, angle);
				} else if (y > 0 && last) {
					part(state, pose, collector, type, GateModel.BRIDGE_SIDE_2, x, y, angle);
				}
			}
		}
	}

	private static void part(State state, PoseStack pose, SubmitNodeCollector collector, RenderType type, ModelPart part, float x, float y, float angle) {
		float along = x - (state.width - 1) * 0.5f;
		pose.pushPose();
		pose.translate(state.wideOnX ? along : 0, -y, state.wideOnX ? 0 : along);
		pose.rotateDegrees(Axis.YP, angle);
		collector.submitModelPart(part, pose, type, state.lightCoords, OverlayTexture.NO_OVERLAY, null, state.color);
		pose.popPose();
	}
}
