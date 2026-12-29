package io.github.steaf23.ancientwarfare.structure.item;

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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Puts loot, and creatures that guard it, into chests and into the decoration that can hold it. */
public class LootPlacerItem extends Item {
	public LootPlacerItem(Properties properties) {
		super(properties);
	}

	private static LootSettings settings(ItemStack stack) {
		return stack.getOrDefault(AWComponents.LOOT_SETTINGS, LootSettings.EMPTY);
	}

	/** Shows every loot table that there is. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!player.isCreative()) {
			return InteractionResult.PASS;
		}
		if (player.isSecondaryUseActive()) {
			player.getItemInHand(hand).remove(AWComponents.LOOT_SETTINGS);
		} else if (player instanceof ServerPlayer serverPlayer) {
			StructurePayloads.sendLootTables(serverPlayer);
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

	/** Sneaking copies what a container has, otherwise it gets what was chosen. A new chest is placed on other blocks. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null || !player.isCreative()) {
			return InteractionResult.PASS;
		}
		Level level = context.getLevel();
		ItemStack stack = context.getItemInHand();
		BlockEntity clicked = level.getBlockEntity(context.getClickedPos());
		boolean container = clicked instanceof LootDecorBlockEntity || clicked instanceof RandomizableContainer;
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (player.isSecondaryUseActive() && container) {
			stack.set(AWComponents.LOOT_SETTINGS, clicked instanceof LootDecorBlockEntity decor ? decor.loot()
					: new LootSettings(Optional.ofNullable(((RandomizableContainer) clicked).getLootTable()).map(ResourceKey::identifier), 1, Optional.empty(), new CompoundTag(), List.of(), ""));
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.loot_placer.copied"));
			return InteractionResult.SUCCESS;
		}
		LootSettings settings = settings(stack);
		if (settings.isEmpty()) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.loot_placer.empty"));
			return InteractionResult.FAIL;
		}
		if (clicked instanceof LootDecorBlockEntity decor) {
			decor.setLoot(settings);
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.loot_placer.filled"));
			return InteractionResult.SUCCESS;
		}
		BlockPos pos = container ? context.getClickedPos() : new BlockPlaceContext(context).getClickedPos();
		if (!container && !level.getBlockState(pos).canBeReplaced()) {
			return InteractionResult.FAIL;
		}
		BlockState chest = container ? level.getBlockState(pos) : Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, context.getHorizontalDirection().getOpposite());
		fill(level, pos, chest, settings);
		player.sendOverlayMessage(Component.translatable("message.ancientwarfare.loot_placer.filled"));
		return InteractionResult.SUCCESS;
	}

	/** A container that is guarded hides behind a ward. */
	private static void fill(Level level, BlockPos pos, BlockState container, LootSettings settings) {
		LootSettings trap = new LootSettings(Optional.empty(), 1, settings.entity(), settings.entityData(), settings.effects(), settings.message());
		if (trap.isEmpty()) {
			level.setBlock(pos, container, Block.UPDATE_ALL);
			if (level.getBlockEntity(pos) instanceof RandomizableContainer randomizable) {
				randomizable.setLootTable(settings.lootTable().map(id -> ResourceKey.create(Registries.LOOT_TABLE, id)).orElse(null));
				randomizable.setChanged();
			}
			return;
		}
		CompoundTag hidden = new CompoundTag();
		hidden.putString("id", net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(net.minecraft.world.level.block.entity.BlockEntityTypes.CHEST).toString());
		BlockEntity old = level.getBlockEntity(pos);
		if (old != null) {
			hidden.putString("id", net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(old.getType()).toString());
		}
		settings.lootTable().ifPresent(id -> hidden.putString("LootTable", id.toString()));
		CompoundTag ward = new CompoundTag();
		ward.store("block_capture", CapturedBlockInfo.CODEC, new CapturedBlockInfo(container, hidden));
		ward.store("trap", LootSettings.CODEC, level.registryAccess().createSerializationContext(NbtOps.INSTANCE), trap);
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
		LootSettings settings = settings(stack);
		settings.lootTable().ifPresent(id -> lines.accept(Component.translatable("tooltip.ancientwarfare.loot_placer.table", id.toString()).withStyle(ChatFormatting.GRAY)));
		settings.entity().ifPresent(type -> lines.accept(Component.translatable("tooltip.ancientwarfare.spawner_placer.creature", type.getDescription()).withStyle(ChatFormatting.GRAY)));
		lines.accept(Component.translatable("tooltip.ancientwarfare.loot_placer").withStyle(ChatFormatting.DARK_GRAY));
		lines.accept(Component.translatable("tooltip.ancientwarfare.loot_placer.copy").withStyle(ChatFormatting.DARK_GRAY));
	}
}
