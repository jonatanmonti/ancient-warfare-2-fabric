package io.github.steaf23.ancientwarfare.client.npc.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.steaf23.ancientwarfare.client.core.render.RenderHelper;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.npc.order.OrderItem;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The places on the order that the player holds, numbered and with lines between them. */
public class OrderOverlay {

	private static final float TEXT_SCALE = 1.6f / 60;

	private OrderOverlay() {
	}

	/** Those of the order in one of the hands, in the dimension of the player. */
	public static List<BlockPos> getPoints(LocalPlayer player) {
		ItemStack stack = player.getMainHandItem().getItem() instanceof OrderItem<?> ? player.getMainHandItem() : player.getOffhandItem();
		if (!AWConfig.renderWorkPoints || !(stack.getItem() instanceof OrderItem<?> item)) {
			return List.of();
		}
		return item.getOrder(stack).positions().stream().filter(pos -> pos.dimension().equals(player.level().dimension())).map(GlobalPos::pos).toList();
	}

	public static void draw(LevelSubmitContext context) {
		LocalPlayer player = Minecraft.getInstance().player;
		List<BlockPos> points = player == null ? List.of() : getPoints(player);
		if (points.isEmpty()) {
			return;
		}
		RenderHelper.customGeometry(context, RenderTypes.debugQuads(), (buffer, poses, camera) -> {
			for (int i = 0; i < points.size(); i++) {
				Vec3 center = Vec3.atCenterOf(points.get(i)).subtract(camera);
				RenderHelper.renderBoxOutline(poses.last().pose(), buffer, new AABB(points.get(i)).move(camera.reverse()).inflate(0.01), 1, 1, 1, 0.8f, center.reverse().normalize());
				if (i > 0) {
					Vec3 previous = Vec3.atCenterOf(points.get(i - 1)).subtract(camera);
					Vec3 middle = center.add(previous).scale(0.5);
					RenderHelper.drawThickLine(buffer, poses.last().pose(), previous.x, previous.y, previous.z, center.x, center.y, center.z, 0.06f, middle.reverse().normalize(), 1, 1, 1, 0.4f);
				}
			}
		});
		CameraRenderState camera = context.levelState().cameraRenderState;
		Font font = Minecraft.getInstance().font;
		PoseStack poses = context.poseStack();
		for (int i = 0; i < points.size(); i++) {
			FormattedCharSequence number = Component.literal(Integer.toString(i + 1)).getVisualOrderText();
			Vec3 pos = Vec3.atBottomCenterOf(points.get(i).above()).add(0, 0.5, 0).subtract(camera.pos);
			poses.pushPose();
			poses.translate(pos.x, pos.y, pos.z);
			poses.rotate(camera.orientation);
			poses.scale(TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
			context.submitNodeCollector().submitText(poses, -font.width(number) / 2f, 0, number, false, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT, -1, 0, 0);
			poses.popPose();
		}
	}
}
