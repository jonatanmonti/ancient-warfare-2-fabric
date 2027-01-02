package io.github.steaf23.ancientwarfare.structure.item;

import io.github.steaf23.ancientwarfare.structure.block.wardedblock.WardedBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.decor.DecorBlock;
import io.github.steaf23.ancientwarfare.structure.block.decor.AWDecorBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.structure.loot.RolledLoot;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jspecify.annotations.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.Container;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import java.util.ArrayList;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.structure.block.decor.LootDecorBlockEntity;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePayloads;
import io.github.steaf23.ancientwarfare.structure.component.CapturedBlockInfo;
import io.github.steaf23.ancientwarfare.structure.loot.LootSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Puts loot, and creatures that guard it, into chests and into the decoration that can hold it. */
public class LootPlacerItem extends Item {
	private static final int MAX_EFFECTS = 5;
	private static final int MAX_MESSAGE = 256;

	public LootPlacerItem(Properties properties) {
		super(properties);
	}

	/** Everything that it can place. */
	public static List<Item> containers() {
		List<Item> containers = new ArrayList<>(List.of(Items.CHEST, AWDecorBlocks.LOOT_BASKET.asItem(), AWDecorBlocks.URN.asItem()));
		AWDecorBlocks.GRAVESTONES.forEach(block -> containers.add(block.asItem()));
		AWDecorBlocks.COFFINS.values().forEach(block -> containers.add(block.asItem()));
		return containers;
	}

	public static ItemStack held(Player player) {
		return player.getMainHandItem().is(AWItems.LOOT_PLACER) ? player.getMainHandItem() : player.getOffhandItem();
	}

	public static LootSettings settings(ItemStack stack) {
		return stack.getOrDefault(AWComponents.LOOT_SETTINGS, LootSettings.EMPTY);
	}

	public static Item container(ItemStack stack) {
		return stack.getOrDefault(AWComponents.LOOT_CONTAINER, Items.CHEST);
	}

	/** What a player chose in the screen. */
	public static void save(ServerPlayer player, LootSettings settings, Identifier container) {
		ItemStack stack = held(player);
		if (!player.isCreative() || !stack.is(AWItems.LOOT_PLACER)) {
			return;
		}
		String message = settings.message().length() > MAX_MESSAGE ? settings.message().substring(0, MAX_MESSAGE) : settings.message();
		stack.set(AWComponents.LOOT_SETTINGS, new LootSettings(settings.lootTable(), Math.clamp(settings.rolls(), 1, RolledLoot.MAX_ROLLS), settings.entity(),
				settings.entity().isPresent() ? settings.entityData() : new CompoundTag(), settings.effects().stream().limit(MAX_EFFECTS).toList(), message));
		containers().stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).equals(container)).findFirst().ifPresent(item -> stack.set(AWComponents.LOOT_CONTAINER, item));
	}

	/** Shows what it can place. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!player.isCreative()) {
			return InteractionResult.PASS;
		}
		if (player.isSecondaryUseActive()) {
			player.getItemInHand(hand).remove(AWComponents.LOOT_SETTINGS);
			player.getItemInHand(hand).remove(AWComponents.LOOT_CONTAINER);
		} else if (player instanceof ServerPlayer serverPlayer) {
			StructurePayloads.openLootPlacer(serverPlayer);
		}
		return InteractionResult.SUCCESS;
	}

	public static void choose(ItemStack stack, Identifier table) {
		LootSettings old = settings(stack);
		stack.set(AWComponents.LOOT_SETTINGS, new LootSettings(Optional.of(table), old.rolls(), old.entity(), old.entityData(), old.effects(), old.message()));
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (!player.isCreative() || target instanceof Player) {
			return InteractionResult.PASS;
		}
		if (!player.level().isClientSide()) {
			LootSettings old = settings(stack);
			player.getItemInHand(hand).set(AWComponents.LOOT_SETTINGS, new LootSettings(old.lootTable(), old.rolls(), Optional.of(target.getType()), SpawnerPlacerItem.capture(target), old.effects(), old.message()));
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.spawner_placer.taken", target.getDisplayName()));
			target.discard();
		}
		return InteractionResult.SUCCESS;
	}

	/** Where the loot is of the block that was clicked: big decoration has it in one of its parts. */
	private static BlockPos main(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof DecorBlock decor ? decor.mainPos(pos, state) : pos;
	}

	private static boolean isContainer(@Nullable BlockEntity be) {
		return be instanceof LootDecorBlockEntity || be instanceof RandomizableContainer || be instanceof WardedBlockEntity;
	}

	/** Whether using the item on this block is about its loot, instead of opening it. */
	public static boolean fills(ItemStack stack, Player player, BlockPos pos) {
		return stack.is(AWItems.LOOT_PLACER) && player.isCreative() && isContainer(player.level().getBlockEntity(main(player.level(), pos)));
	}

	/** Sneaking copies what a container has, otherwise it gets what was chosen. A new one is placed on other blocks. */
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
		BlockPos clicked = main(level, context.getClickedPos());
		BlockEntity container = level.getBlockEntity(clicked);
		if (player.isSecondaryUseActive() && isContainer(container)) {
			copy(stack, container);
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.loot_placer.copied"));
			return InteractionResult.SUCCESS;
		}
		LootSettings settings = settings(stack);
		if (settings.isEmpty()) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.loot_placer.empty"));
			return InteractionResult.FAIL;
		}
		if (!isContainer(container)) {
			BlockPlaceContext place = new BlockPlaceContext(player, context.getHand(), new ItemStack(container(stack)), new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside()));
			if (!(container(stack) instanceof BlockItem item) || !item.place(place).consumesAction()) {
				return InteractionResult.FAIL;
			}
			clicked = main(level, place.getClickedPos());
		}
		fill(level, clicked, settings);
		player.sendOverlayMessage(Component.translatable("message.ancientwarfare.loot_placer.filled"));
		return InteractionResult.SUCCESS;
	}

	/** What is there to hold loot, or null. */
	public static @Nullable BlockEntity container(Level level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(main(level, pos));
		return isContainer(be) ? be : null;
	}

	/** The loot and the trap of a container. */
	public static LootSettings read(BlockEntity container) {
		if (container instanceof LootDecorBlockEntity decor) {
			return decor.loot();
		} else if (container instanceof WardedBlockEntity ward) {
			return ward.settings();
		} else {
			ResourceKey<LootTable> table = ((RandomizableContainer) container).getLootTable();
			RolledLoot loot = table == null ? null : RolledLoot.of(table.identifier());
			return new LootSettings(Optional.ofNullable(loot).map(RolledLoot::table), loot == null ? 1 : loot.rolls(), Optional.empty(), new CompoundTag(), List.of(), "");
		}
	}

	private static void copy(ItemStack stack, BlockEntity container) {
		BlockState state = container instanceof WardedBlockEntity ward ? ward.getBlockToRestore().state() : container.getBlockState();
		stack.set(AWComponents.LOOT_SETTINGS, read(container));
		Item item = state.getBlock().asItem();
		if (containers().contains(item)) {
			stack.set(AWComponents.LOOT_CONTAINER, item);
		}
	}

	private static void fill(Level level, BlockPos pos, LootSettings settings) {
		BlockEntity container = level.getBlockEntity(pos);
		if (container instanceof LootDecorBlockEntity decor) {
			decor.setLoot(settings);
			return;
		}
		if (container instanceof WardedBlockEntity ward) {
			ward.restore();
			container = level.getBlockEntity(pos);
		}
		if (!(container instanceof RandomizableContainer randomizable)) {
			return;
		}
		if (settings.lootTable().isPresent()) {
			// A chest with a loot table forgets what it has.
			((Container) randomizable).clearContent();
			randomizable.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, new RolledLoot(settings.lootTable().get(), settings.rolls()).id()));
			container.setChanged();
		}
		LootSettings trap = new LootSettings(Optional.empty(), 1, settings.entity(), settings.entityData(), settings.effects(), settings.message());
		if (!trap.isEmpty()) {
			ward(level, pos, container, trap);
		}
	}

	/** A container that is guarded hides behind a ward. */
	private static void ward(Level level, BlockPos pos, BlockEntity container, LootSettings trap) {
		BlockState state = level.getBlockState(pos);
		CompoundTag ward = new CompoundTag();
		ward.store("block_capture", CapturedBlockInfo.CODEC, new CapturedBlockInfo(state, container.saveWithFullMetadata(level.registryAccess())));
		ward.store("trap", LootSettings.CODEC, level.registryAccess().createSerializationContext(NbtOps.INSTANCE), trap);
		// Or else everything would fall out of it.
		((RandomizableContainer) container).setLootTable(null);
		((Container) container).clearContent();
		level.removeBlock(pos, false);
		level.setBlock(pos, AWBlocks.WARDED_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		BlockEntity warded = level.getBlockEntity(pos);
		if (warded != null) {
			warded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), ward));
			warded.setChanged();
			level.sendBlockUpdated(pos, warded.getBlockState(), warded.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("tooltip.ancientwarfare.loot_placer.container", new ItemStack(container(stack)).getHoverName()).withStyle(ChatFormatting.GRAY));
		describe(settings(stack), lines, context.tickRate());
		lines.accept(Component.translatable("tooltip.ancientwarfare.loot_placer").withStyle(ChatFormatting.DARK_GRAY));
		lines.accept(Component.translatable("tooltip.ancientwarfare.loot_placer.copy").withStyle(ChatFormatting.DARK_GRAY));
	}

	public static void describe(LootSettings settings, Consumer<Component> lines, float tickRate) {
		settings.lootTable().ifPresent(id -> lines.accept((settings.rolls() > 1 ? Component.translatable("tooltip.ancientwarfare.loot_placer.rolls", id.toString(), settings.rolls())
				: Component.translatable("tooltip.ancientwarfare.loot_placer.table", id.toString())).withStyle(ChatFormatting.GRAY)));
		settings.entity().ifPresent(type -> lines.accept(Component.translatable("tooltip.ancientwarfare.spawner_placer.creature", type.getDescription()).withStyle(ChatFormatting.GRAY)));
		if (!settings.effects().isEmpty()) {
			PotionContents.addPotionTooltip(settings.effects(), lines, 1, tickRate);
		}
		if (!settings.message().isEmpty()) {
			lines.accept(Component.translatable("tooltip.ancientwarfare.loot_placer.message", settings.message()).withStyle(ChatFormatting.GRAY));
		}
	}
}
