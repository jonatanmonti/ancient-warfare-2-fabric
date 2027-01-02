package io.github.steaf23.ancientwarfare.client.structure;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.steaf23.ancientwarfare.structure.item.LootPlacerItem;
import io.github.steaf23.ancientwarfare.structure.loot.LootLabel;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Shows players in creative or spectator mode the loot and the trap of the container that they look at. */
public final class LootLabelOverlay {
	private static final float TEXT_SCALE = 0.02f;
	private static final int LINE_HEIGHT = 10;
	/** How often it asks again, because somebody may change it. */
	private static final int REFRESH_TICKS = 20;

	private static @Nullable BlockPos asked;
	private static int ticks;
	private static @Nullable BlockPos shown;
	private static List<Component> lines = List.of();

	private LootLabelOverlay() {
	}

	public static void initialize() {
		ClientTickEvents.END_CLIENT_TICK.register(LootLabelOverlay::tick);
		LevelRenderEvents.COLLECT_SUBMITS.register(LootLabelOverlay::draw);
		ClientPlayNetworking.registerGlobalReceiver(LootLabel.Show.ID, (payload, _) -> {
			shown = payload.pos();
			lines = payload.lines();
		});
	}

	private static @Nullable BlockPos target(Minecraft minecraft) {
		if (minecraft.player == null || !LootLabel.canSee(minecraft.player) || !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS
				|| LootPlacerItem.container(minecraft.player.level(), hit.getBlockPos()) == null) {
			return null;
		}
		return hit.getBlockPos();
	}

	private static void tick(Minecraft minecraft) {
		BlockPos target = target(minecraft);
		if (target == null) {
			asked = null;
			shown = null;
			return;
		}
		if (!target.equals(asked) || ++ticks >= REFRESH_TICKS) {
			asked = target;
			ticks = 0;
			ClientPlayNetworking.send(new LootLabel.Request(target));
		}
	}

	private static void draw(LevelSubmitContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		if (shown == null || !shown.equals(asked)) {
			return;
		}
		CameraRenderState camera = context.levelState().cameraRenderState;
		Font font = minecraft.font;
		PoseStack poses = context.poseStack();
		Vec3 pos = Vec3.atBottomCenterOf(shown.above()).add(0, 0.3, 0).subtract(camera.pos);
		poses.pushPose();
		poses.translate(pos.x, pos.y, pos.z);
		poses.rotate(camera.orientation);
		poses.scale(TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
		for (int i = 0; i < lines.size(); i++) {
			context.submitNodeCollector().submitText(poses, -font.width(lines.get(i)) / 2f, (i - lines.size() + 1) * LINE_HEIGHT, lines.get(i).getVisualOrderText(), false,
					Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT, -1, 0x60000000, 0);
		}
		poses.popPose();
	}

	/** What it shows now, for the tests. */
	public static List<Component> lines() {
		return shown == null ? List.of() : lines;
	}
}
