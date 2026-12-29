package io.github.steaf23.ancientwarfare.structure.item;

import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerBlock;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.List;
import java.util.function.Consumer;

/** Takes a creature out of the world and places spawners that bring it back once, when a player comes near. */
public class SpawnerPlacerItem extends Item {
	private static final int PLAYER_RANGE = 16;

	public SpawnerPlacerItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (!player.isCreative() || target instanceof Player) {
			return InteractionResult.PASS;
		}
		if (!player.level().isClientSide()) {
			AdvancedSpawnerSettings settings = AdvancedSpawnerSettings.builder()
					.transparent(true).playerRange(PLAYER_RANGE).minDelayTicks(10).maxDelayTicks(10)
					.groups(List.of(new AdvancedSpawnerSettings.SpawnGroup(1, List.of(new AdvancedSpawnerSettings.SpawnEntry(1, 1, 1, BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()), capture(target))))))
					.build();
			// In creative mode the game would give back the item as it was.
			player.getItemInHand(hand).set(AWComponents.SPAWNER_SETTINGS, settings);
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.spawner_placer.taken", target.getDisplayName()));
			target.discard();
		}
		return InteractionResult.SUCCESS;
	}

	/** What makes an entity what it is, but not where it is or what it was doing. */
	static CompoundTag capture(Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
		entity.saveWithoutId(output);
		CompoundTag tag = output.buildResult();
		for (String key : List.of("UUID", "Pos", "Motion", "Rotation", "OnGround", "Air", "Fire", "fall_distance", "PortalCooldown", "Passengers", "leash", "sleeping_pos", "home_pos", "Brain")) {
			tag.remove(key);
		}
		return tag;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null || !player.isCreative()) {
			return InteractionResult.PASS;
		}
		AdvancedSpawnerSettings settings = context.getItemInHand().get(AWComponents.SPAWNER_SETTINGS);
		Level level = context.getLevel();
		if (settings == null) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.spawner_placer.empty"));
			return InteractionResult.FAIL;
		}
		BlockPos pos = new BlockPlaceContext(context).getClickedPos();
		if (!level.getBlockState(pos).canBeReplaced()) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide()) {
			BlockState state = AWBlocks.ADVANCED_SPAWNER.defaultBlockState().setValue(AdvancedSpawnerBlock.TRANSPARENT, settings.transparent());
			level.setBlock(pos, state, Block.UPDATE_ALL);
			if (level.getBlockEntity(pos) instanceof AdvancedSpawnerBlockEntity spawner) {
				AdvancedSpawnerBlockEntity.updateSettings(level, pos, state, spawner, settings);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		AdvancedSpawnerSettings settings = stack.get(AWComponents.SPAWNER_SETTINGS);
		lines.accept((settings == null || settings.groups().isEmpty() || settings.groups().getFirst().entries().isEmpty() ? Component.translatable("tooltip.ancientwarfare.spawner_placer.empty")
				: Component.translatable("tooltip.ancientwarfare.spawner_placer.creature", BuiltInRegistries.ENTITY_TYPE.getValue(settings.groups().getFirst().entries().getFirst().entity()).getDescription())).withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("tooltip.ancientwarfare.spawner_placer").withStyle(ChatFormatting.DARK_GRAY));
	}
}
