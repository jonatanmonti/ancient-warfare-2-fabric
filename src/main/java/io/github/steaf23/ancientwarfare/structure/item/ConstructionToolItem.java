package io.github.steaf23.ancientwarfare.structure.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/** Fills places with a block, for builders in creative mode. */
public class ConstructionToolItem extends Item implements CornerSelection {
	private static final long MAX_BLOCKS = 1_000_000;
	/** How far a hole or a layer is filled. */
	private static final int MAX_DISTANCE = 40;

	public enum Mode implements StringRepresentable {
		/** Everything between two corners. */
		SOLID,
		/** Only the outside of what is between two corners. */
		BOX,
		/** The same blocks next to the clicked one, also further down. */
		LAKE,
		/** The same blocks next to the clicked one, at the same height. */
		LAYER;

		public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}

		public boolean usesCorners() {
			return this == SOLID || this == BOX;
		}

		public Component description() {
			return Component.translatable("gui.ancientwarfare.construction." + getSerializedName());
		}
	}

	public record Settings(Mode mode, BlockState block) {
		public static final Settings DEFAULT = new Settings(Mode.SOLID, Blocks.STONE.defaultBlockState());
		public static final Codec<Settings> CODEC = RecordCodecBuilder.create(i -> i.group(
				Mode.CODEC.fieldOf("mode").forGetter(Settings::mode),
				BlockState.CODEC.fieldOf("block").forGetter(Settings::block)
		).apply(i, Settings::new));
	}

	public ConstructionToolItem(Properties properties) {
		super(properties);
	}

	private static Settings settings(ItemStack stack) {
		return stack.getOrDefault(AWComponents.CONSTRUCTION, Settings.DEFAULT);
	}

	@Override
	public BlockPos target(Player player, BlockPos clicked, Direction face) {
		return clicked;
	}

	/** Marks the corners and then fills, or fills right away. Sneaking takes the block that is going to be used. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null || !player.isCreative()) {
			return InteractionResult.PASS;
		}
		Level level = context.getLevel();
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		ItemStack stack = context.getItemInHand();
		Settings settings = settings(stack);
		BlockPos clicked = context.getClickedPos();
		if (player.isSecondaryUseActive()) {
			BlockState block = level.getBlockState(clicked);
			stack.set(AWComponents.CONSTRUCTION, new Settings(settings.mode(), block));
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.construction.block", block.getBlock().getName()));
			return InteractionResult.SUCCESS;
		}
		if (!settings.mode().usesCorners()) {
			// The air next to the block, so that holes can be filled by clicking on their ground.
			BlockPos start = settings.mode() == Mode.LAKE ? clicked.relative(context.getClickedFace()) : clicked;
			report(player, fill(level, flood(level, start, settings.mode() == Mode.LAKE), settings.block()));
			return InteractionResult.SUCCESS;
		}
		List<BlockPos> corners = CornerSelection.corners(stack);
		if (corners.size() < 2) {
			stack.set(AWComponents.SELECTED_CORNERS, corners.isEmpty() ? List.of(clicked) : List.of(corners.getFirst(), clicked));
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.construction." + (corners.isEmpty() ? "second_corner" : "ready")));
		} else {
			fillCorners(level, player, stack, corners, settings);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!player.isCreative()) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		ItemStack stack = player.getItemInHand(hand);
		List<BlockPos> corners = CornerSelection.corners(stack);
		Settings settings = settings(stack);
		if (player.isSecondaryUseActive()) {
			if (!corners.isEmpty()) {
				CornerSelection.clear(stack);
			} else {
				Mode next = Mode.values()[(settings.mode().ordinal() + 1) % Mode.values().length];
				stack.set(AWComponents.CONSTRUCTION, new Settings(next, settings.block()));
				player.sendOverlayMessage(next.description());
			}
		} else if (corners.size() == 2) {
			fillCorners(level, player, stack, corners, settings);
		}
		return InteractionResult.SUCCESS;
	}

	private static void fillCorners(Level level, Player player, ItemStack stack, List<BlockPos> corners, Settings settings) {
		BoundingBox box = BoundingBox.fromCorners(corners.getFirst(), corners.get(1));
		if ((long) box.getXSpan() * box.getYSpan() * box.getZSpan() > MAX_BLOCKS || !level.hasChunksAt(box.minX(), box.minZ(), box.maxX(), box.maxZ())) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.scanner.too_big"));
			return;
		}
		int changed = 0;
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			boolean outside = pos.getX() == box.minX() || pos.getX() == box.maxX() || pos.getY() == box.minY() || pos.getY() == box.maxY() || pos.getZ() == box.minZ() || pos.getZ() == box.maxZ();
			if ((settings.mode() == Mode.SOLID || outside) && level.setBlock(pos, settings.block(), Block.UPDATE_ALL)) {
				changed++;
			}
		}
		CornerSelection.clear(stack);
		report(player, changed);
	}

	private static void report(Player player, int changed) {
		player.sendOverlayMessage(Component.translatable("message.ancientwarfare.construction.filled", changed));
	}

	static int fill(Level level, Set<BlockPos> places, BlockState block) {
		int changed = 0;
		for (BlockPos pos : places) {
			if (level.setBlock(pos, block, Block.UPDATE_ALL)) {
				changed++;
			}
		}
		return changed;
	}

	/** Every block that is like the one at the start and connected with it. */
	static Set<BlockPos> flood(Level level, BlockPos start, boolean down) {
		BlockState searched = level.getBlockState(start);
		Set<BlockPos> found = new HashSet<>(Set.of(start));
		Deque<BlockPos> open = new ArrayDeque<>(List.of(start));
		while (!open.isEmpty()) {
			BlockPos pos = open.remove();
			for (Direction direction : Direction.values()) {
				if (direction == Direction.UP || direction == Direction.DOWN && !down) {
					continue;
				}
				BlockPos next = pos.relative(direction);
				if (next.distChessboard(start) <= MAX_DISTANCE && !level.isOutsideBuildHeight(next) && !found.contains(next) && level.isLoaded(next) && level.getBlockState(next) == searched) {
					found.add(next);
					open.add(next);
				}
			}
		}
		return found;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		Settings settings = settings(stack);
		lines.accept(settings.mode().description().copy().append(": ").append(settings.block().getBlock().getName()).withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("tooltip.ancientwarfare.construction_tool").withStyle(ChatFormatting.DARK_GRAY));
		lines.accept(Component.translatable("tooltip.ancientwarfare.construction_tool.mode").withStyle(ChatFormatting.DARK_GRAY));
	}

	/** Fills a hole with water, up to where it was used. */
	public static class Lakes extends Item {
		public Lakes(Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult useOn(UseOnContext context) {
			Level level = context.getLevel();
			BlockPos start = context.getClickedPos().relative(context.getClickedFace());
			if (!level.getBlockState(start).isAir()) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide()) {
				fill(level, flood(level, start, true), Blocks.WATER.defaultBlockState());
				if (context.getPlayer() != null) {
					context.getItemInHand().consume(1, context.getPlayer());
				}
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
			lines.accept(Component.translatable("tooltip.ancientwarfare.construction_tool_lakes").withStyle(ChatFormatting.GRAY));
		}
	}
}
