package io.github.steaf23.ancientwarfare.structure.scanner;

import com.mojang.logging.LogUtils;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import io.github.steaf23.ancientwarfare.structure.item.CornerSelection;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructureRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

/** Saves what stands between two corners as a structure. The third block that is marked is the one in front of it. */
public class StructureScannerItem extends Item implements CornerSelection {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int MAX_BLOCKS = 4_000_000;
	private static final int MAX_SIDE = 400;

	public StructureScannerItem(Properties properties) {
		super(properties);
	}

	/** The block itself, or the one next to it when sneaking. */
	@Override
	public BlockPos target(Player player, BlockPos clicked, Direction face) {
		return player.isSecondaryUseActive() ? clicked.relative(face) : clicked;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null) {
			return InteractionResult.PASS;
		}
		if (!(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		ItemStack stack = context.getItemInHand();
		List<BlockPos> corners = CornerSelection.corners(stack);
		if (corners.size() < 2) {
			BlockPos pos = target(player, context.getClickedPos(), context.getClickedFace());
			stack.set(AWComponents.SELECTED_CORNERS, corners.isEmpty() ? List.of(pos) : List.of(corners.getFirst(), pos));
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.scanner." + (corners.isEmpty() ? "second_corner" : "key")));
		} else if (!stack.has(AWComponents.MARKED_PLACE)) {
			stack.set(AWComponents.MARKED_PLACE, new StructurePlan.Place(context.getClickedPos().relative(context.getClickedFace()), player.getDirection()));
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.scanner.ready"));
		} else {
			StructurePayloads.openScanner(serverPlayer, stack);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.isSecondaryUseActive()) {
			CornerSelection.clear(stack);
			stack.remove(AWComponents.MARKED_PLACE);
			return InteractionResult.SUCCESS;
		}
		if (stack.has(AWComponents.MARKED_PLACE) && player instanceof ServerPlayer serverPlayer) {
			StructurePayloads.openScanner(serverPlayer, stack);
		}
		return InteractionResult.SUCCESS;
	}

	/** It has the corners and the place in front of the structure. */
	public static boolean isReady(ItemStack stack) {
		return stack.has(AWComponents.MARKED_PLACE) && CornerSelection.corners(stack).size() == 2;
	}

	/** Saves what was marked with the scanner that the player holds, which forgets about it then. */
	public static void save(ServerPlayer player, ScanSettings settings) {
		ItemStack stack = held(player);
		if (save(player, stack, settings)) {
			CornerSelection.clear(stack);
			stack.remove(AWComponents.MARKED_PLACE);
			stack.remove(AWComponents.SCAN_SETTINGS);
		}
	}

	public static ItemStack held(ServerPlayer player) {
		return player.getMainHandItem().is(AWItems.STRUCTURE_SCANNER) ? player.getMainHandItem() : player.getOffhandItem();
	}

	public static boolean save(ServerPlayer player, ItemStack stack, ScanSettings settings) {
		if (!stack.is(AWItems.STRUCTURE_SCANNER) || !isReady(stack) || settings.name().isBlank()) {
			return false;
		}
		return save((ServerLevel) player.level(), player, CornerSelection.corners(stack), stack.get(AWComponents.MARKED_PLACE), settings.name().trim(), settings.rules());
	}

	private static boolean save(ServerLevel level, ServerPlayer player, List<BlockPos> corners, StructurePlan.Place front, String name, StructureRules rules) {
		BoundingBox box = BoundingBox.fromCorners(corners.getFirst(), corners.get(1));
		if (Math.max(box.getXSpan(), box.getZSpan()) > MAX_SIDE || (long) box.getXSpan() * box.getYSpan() * box.getZSpan() > MAX_BLOCKS) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.scanner.too_big"));
			return false;
		}
		if (!level.hasChunksAt(box.minX(), box.minZ(), box.maxX(), box.maxZ())) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.scanner.not_loaded"));
			return false;
		}
		// Only operators can replace the structure of someone else.
		if (StructureLibrary.header(StructureLibrary.scannedId(name)) != null && !player.isCreative()) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.scanner.exists", name));
			return false;
		}
		try {
			StructureData data = StructureScan.scan(level, box, front, StructureLibrary.scannedId(name), name, rules);
			StructureLibrary.add(data);
		} catch (IOException e) {
			LOGGER.error("Could not save the scanned structure {}", name, e);
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.scanner.failed"));
			return false;
		}
		player.sendSystemMessage(Component.translatable("message.ancientwarfare.scanner.saved", name, StructureLibrary.scannedId(name).toString()));
		return true;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("tooltip.ancientwarfare.structure_scanner").withStyle(ChatFormatting.GRAY));
	}
}
