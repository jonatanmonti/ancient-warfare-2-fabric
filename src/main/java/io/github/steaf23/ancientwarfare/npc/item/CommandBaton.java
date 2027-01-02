package io.github.steaf23.ancientwarfare.npc.item;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import java.util.function.Consumer;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

public class CommandBaton extends Item {

	/** How far away the player can point at something. */
	public static final int RANGE = 120;


	//FIXME: maybe refactor this?
	private static HitResult LAST_HIT_RESULT = null;

	public CommandBaton(Properties settings) {
		super(settings);
	}

	public static List<PlayerOwnedNpc> getCommandedNpcs(ServerLevel world, @Nullable ItemStack batonStack) {
		if (batonStack == null) {
			return List.of();
		}

		List<UUID> selected = getSelectedEntities(batonStack);

		List<PlayerOwnedNpc> result = new ArrayList<>();
		for (UUID id : selected) {
			Entity e = world.getEntity(id);
			if (e == null) continue;
			if (!(e instanceof PlayerOwnedNpc playerNpc)) {
				continue;
			}
			result.add(playerNpc);
		}

		return result;
	}

	@Override
	public InteractionResult use(Level world, Player user, InteractionHand hand) {
		if (world.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		ItemStack baton = user.getItemInHand(hand);
		if (user.isSecondaryUseActive()) {
			Mode mode = getMode(baton).next();
			baton.set(AWComponents.BATON_MODE, mode);
			user.sendOverlayMessage(mode.getDescription());
		} else if (playerRaycast(user, RANGE, 1.0f, 0.5f, false) instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof PlayerOwnedNpc npc && npc.canBeCommandedBy(user)) {
			clickNpc(npc, baton);
		}
		return InteractionResult.SUCCESS;
	}

	public static Mode getMode(ItemStack baton) {
		return baton.getOrDefault(AWComponents.BATON_MODE, Mode.CLEAR_COMMAND);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("gui.ancientwarfare.baton.mode", getMode(stack).getDescription()).withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("gui.ancientwarfare.baton.select").withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("gui.ancientwarfare.baton.command", Component.keybind("key.ancientwarfare.command")).withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("gui.ancientwarfare.baton.switch_mode").withStyle(ChatFormatting.GRAY));
	}

	/** What happens when the player presses the command key. */
	public enum Mode implements StringRepresentable {
		CLEAR_COMMAND("clear"),
		ATTACK("attack"),
		MOVE("move"),
		SET_HOME("set_home"),
		CLEAR_HOME("clear_home"),
		SET_UPKEEP("set_upkeep"),
		CLEAR_UPKEEP("clear_upkeep");

		public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
		private final String name;

		Mode(String name) {
			this.name = name;
		}

		public Mode next() {
			return next(1);
		}

		/** With a negative number of steps, one of those before it. */
		public Mode next(int steps) {
			return values()[Math.floorMod(ordinal() + steps, values().length)];
		}

		public Component getDescription() {
			return Component.translatable("gui.ancientwarfare.baton." + name);
		}

		@Override
		public String getSerializedName() {
			return name;
		}
	}

	public static HitResult getLastHitResult() {
		return LAST_HIT_RESULT;
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity entity, InteractionHand hand) {
		if (user.isSecondaryUseActive()) {
			// Changes the order, also while looking at an npc.
			return InteractionResult.PASS;
		}
		if (user.level().isClientSide()) {
			// Otherwise the client also uses the baton in the air, and the npc is selected and left out again.
			return entity instanceof PlayerOwnedNpc ? InteractionResult.SUCCESS : super.interactLivingEntity(stack, user, entity, hand);
		}

		if (entity instanceof PlayerOwnedNpc npc && npc.canBeCommandedBy(user)) {
			clickNpc(npc, user.getItemInHand(hand));
			return InteractionResult.SUCCESS;
		}

		return super.interactLivingEntity(stack, user, entity, hand);
	}

	public static HitResult playerRaycast(@NotNull Player player, double maxDistance, float tickProgress, float entityMargin, boolean includeFluids) {
		HitResult blockHit = player.pick(maxDistance, tickProgress, includeFluids);
		EntityHitResult entityHit = raycastEntities(player, maxDistance, entityMargin);

		if (entityHit != null) {
			if (blockHit.getType() != HitResult.Type.MISS) {
				// Entity got hit, but there are blocks in front of it...
				if (player.distanceToSqr(blockHit.getLocation()) < player.distanceToSqr(entityHit.getEntity())) {
					LAST_HIT_RESULT = blockHit;
					return blockHit;
				}
			}
			LAST_HIT_RESULT = entityHit;
			return entityHit;
		}

		LAST_HIT_RESULT = blockHit;
		return blockHit;
	}

	@Nullable
	public static EntityHitResult raycastEntities(Player player, double maxDistance, float margin) {
		Vec3 start = player.getEyePosition(1.0F);
		Vec3 look = player.getViewVector(1.0F);
		Vec3 end = start.add(look.scale(maxDistance));

		return ProjectileUtil.getEntityHitResult(
				player.level(),
				player,
				start,
				end,
				player.getBoundingBox().expandTowards(look.scale(maxDistance)).inflate(1.0D),
				entity -> !entity.isSpectator() && entity.isAlive() && entity.isPickable() && entity != player,
				margin
		);
	}

	public void clickNpc(PlayerOwnedNpc npc, ItemStack baton) {
		if (!(npc.level() instanceof ServerLevel world)) {
			return;
		}

		List<UUID> entities = new ArrayList<>(getSelectedEntities(baton));

		UUID npcId = npc.getUUID();

		if (entities.contains(npcId)) {
			entities.remove(npcId);
		} else {
			entities.add(npcId);
		}

		validateEntities(world, entities);

		setSelectedEntities(baton, entities);
	}

	public static List<UUID> getSelectedEntities(ItemStack baton) {
		return baton.getOrDefault(AWComponents.SELECTED_ENTITIES, List.of());
	}

	public static void setSelectedEntities(ItemStack baton, @NotNull List<UUID> entities) {
		baton.set(AWComponents.SELECTED_ENTITIES, entities);
	}

	public static void validateEntities(ServerLevel world, List<UUID> entities) {
		Iterator<UUID> it = entities.iterator();
		UUID id;
		while (it.hasNext()) {
			id = it.next();
			if (id == null || world.getEntity(id) == null) {
				it.remove();
			}
		}
	}
}
