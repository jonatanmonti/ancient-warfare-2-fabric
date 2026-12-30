package io.github.steaf23.ancientwarfare.client.structure;

import io.github.steaf23.ancientwarfare.client.structure.builder.StructurePreviewRenderer;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.client.core.render.RenderHelper;
import io.github.steaf23.ancientwarfare.structure.item.CornerSelection;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The box between the corners that were marked with the item in the hand of the player. */
public class CornerOverlay {

	public static void draw(LevelSubmitContext context) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		ItemStack stack = player.getMainHandItem();
		drawPlan(context, player, stack);
		if (!(stack.getItem() instanceof CornerSelection selection)) {
			return;
		}
		List<BlockPos> corners = CornerSelection.corners(stack);
		BlockPos first = corners.isEmpty() ? lookedAt(player, selection) : corners.getFirst();
		BlockPos second = corners.size() > 1 ? corners.get(1) : lookedAt(player, selection);
		if (first == null && second == null) {
			return;
		}
		AABB box = AABB.encapsulatingFullBlocks(first == null ? second : first, second == null ? first : second);
		drawBox(context, box, 1, 1, 1);
	}

	/** Where a structure would be built, or the place in front of the one that is being scanned. */
	private static void drawPlan(LevelSubmitContext context, LocalPlayer player, ItemStack stack) {
		StructurePlan plan = stack.get(AWComponents.STRUCTURE_PLAN);
		StructurePlan.Place marked = stack.get(AWComponents.MARKED_PLACE);
		if (stack.is(AWItems.STRUCTURE_SCANNER) && marked != null) {
			drawBox(context, new AABB(marked.pos()), 0.2f, 1, 0.2f);
		}
		if (plan == null) {
			return;
		}
		BlockPos looked = lookedAt(player, null);
		StructurePlan.Place place = marked != null ? marked : looked == null ? null : new StructurePlan.Place(looked, player.getDirection());
		if (place == null) {
			return;
		}
		boolean slowly = stack.is(AWItems.STRUCTURE_BUILDER_BLOCK);
		BlockPos origin = slowly ? plan.originInFrontOf(place.pos(), place.facing()) : place.pos();
		drawBox(context, AABB.of(plan.bounds(origin, place.facing())), 1, 1, marked == null ? 1 : 0.2f);
		StructurePreviewRenderer.draw(context, plan, origin, place.rotation());
	}

	private static void drawBox(LevelSubmitContext context, AABB box, float red, float green, float blue) {
		RenderHelper.customGeometry(context, RenderTypes.debugQuads(), (consumer, poses, cameraPos) -> {
			Vec3 direction = cameraPos.subtract(box.getCenter()).normalize();
			RenderHelper.renderBoxOutline(poses.last().pose(), consumer, box.move(cameraPos.reverse()), red, green, blue, 0.6f, direction);
		});
	}

	private static BlockPos lookedAt(LocalPlayer player, CornerSelection selection) {
		HitResult hit = Minecraft.getInstance().hitResult;
		return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK 
				? selection == null ? block.getBlockPos().relative(block.getDirection()) : selection.target(player, block.getBlockPos(), block.getDirection()) : null;
	}
}
