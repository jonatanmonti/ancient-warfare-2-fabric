package io.github.steaf23.ancientwarfare.client.automation.warehouse;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockSignBlock;
import io.github.steaf23.ancientwarfare.automation.warehouse.StockViewerBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Writes the items and how many there are on the board.
 */
public class StockSignRenderer implements BlockEntityRenderer<StockViewerBlockEntity, StockSignRenderer.State> {

	/** Pixels in the width of a block. */
	private static final float PIXELS = 200;
	private static final int ROW_HEIGHT = 18;
	private static final int FULL_BRIGHT = 0xF000F0;

	public static class State extends BlockEntityRenderState {
		float rotation;
		final List<Row> rows = new ArrayList<>();
	}

	record Row(int index, ItemStackRenderState item, String name, String count, int countWidth) {
	}

	private final Font font;
	private final ItemModelResolver items;

	public StockSignRenderer(BlockEntityRendererProvider.Context context) {
		font = context.font();
		items = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(StockViewerBlockEntity sign, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(sign, state, partialTick, camera, crumbling);
		state.rotation = 180 - sign.getBlockState().getValue(StockSignBlock.FACING).toYRot();
		state.rows.clear();
		for (int i = 0; i < StockViewerBlockEntity.FILTER_COUNT; i++) {
			ItemStack stack = sign.getFilters().getStack(i);
			if (!stack.isEmpty()) {
				ItemStackRenderState item = new ItemStackRenderState();
				items.updateForTopItem(item, stack, ItemDisplayContext.GUI, sign.getLevel(), null, i);
				String count = String.valueOf(sign.getCount(i));
				state.rows.add(new Row(i, item, font.plainSubstrByWidth(stack.getHoverName().getString(), 126 - font.width(count)), count, font.width(count)));
			}
		}
	}

	@Override
	public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
		poses.pushPose();
		poses.translate(0.5f, 0.5f, 0.5f);
		// Now the board is at the back, when looking to the south.
		poses.rotateDegrees(Axis.YP, state.rotation);
		poses.translate(0.5f, 0.375f, 0.37f);
		// From the top left corner, x to the right and y down.
		poses.scale(-1 / PIXELS, -1 / PIXELS, 1 / PIXELS);
		for (Row row : state.rows) {
			int y = 6 + row.index * ROW_HEIGHT;
			write(collector, poses, row.name, 44, y + 4);
			write(collector, poses, row.count, 175 - row.countWidth, y + 4);
			poses.pushPose();
			poses.translate(32, y + 8, 0);
			poses.scale(-16, -16, -0.01f);
			row.item.submit(poses, collector, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
			poses.popPose();
		}
		poses.popPose();
	}

	private static void write(SubmitNodeCollector collector, PoseStack poses, String text, int x, int y) {
		collector.submitText(poses, x, y, Component.literal(text).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, FULL_BRIGHT, 0xffffffff, 0, 0);
	}
}
