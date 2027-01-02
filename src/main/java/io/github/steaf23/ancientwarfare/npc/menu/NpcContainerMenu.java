package io.github.steaf23.ancientwarfare.npc.menu;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import io.github.steaf23.ancientwarfare.npc.entity.NpcOverrides;
import io.github.steaf23.ancientwarfare.npc.entity.NpcSkin;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.npc.bard.SongSettings;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.menu.EntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.MobEquipmentSlot;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.github.steaf23.ancientwarfare.core.util.PayloadHelper;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

public class NpcContainerMenu extends ExtendedContainerMenu {

	public static final Identifier EMPTY_SWORD_BACKGROUND_TEXTURE = Identifier.withDefaultNamespace("container/slot/sword");
	public static final Identifier EMPTY_UPKEEP_BACKGROUND_TEXTURE = AncientWarfare.id("upkeep_background");
	public static final Identifier EMPTY_ORDER_BACKGROUND_TEXTURE = AncientWarfare.id("order_background");
	public static final int UPKEEP_SLOT_X = 162;
	public static final int UPKEEP_SLOT_Y = 74;
	private static final int NPC_SLOTS = 8;
	/** The level at its job, the base level, and for how many seconds it has food. */
	private static final int STATUS_SIZE = 3;


	private static final DataApplier<NpcContainerMenu, String> NPC_NAME = new DataApplier<>(
			(context, name) -> context.receiver().npc.setNpcName(name),
			(clientCtx, data) -> clientCtx.receiver().npc.setNpcName(data),
			ByteBufCodecs.STRING_UTF8, String.class);

	private static final DataApplier<NpcContainerMenu, Boolean> FOLLOWING_PLAYER = new DataApplier<>(
			(context, following) -> {
				if (context.receiver().npc instanceof PlayerOwnedNpc playerNpc) {
					playerNpc.followPlayer(context.player(), following);
				}
			}, (clientCtx, data) -> {},
			ByteBufCodecs.BOOL, Boolean.class);

	private static final DataApplier<NpcContainerMenu, SongSettings> SONGS = new DataApplier<>(
			(context, songs) -> context.receiver().npc.setSongs(songs),
			(context, songs) -> context.receiver().npc.setSongs(songs),
			SongSettings.STREAM_CODEC, SongSettings.class);

	private static final DataApplier<NpcContainerMenu, MenuAction> ACTION = new DataApplier<>(
			(context, action) -> {
				BaseNpc npc = context.receiver().getNpc();
				switch (action) {
					case SET_HOME -> npc.getHome().set(npc.blockPosition());
					case CLEAR_HOME -> npc.getHome().clear();
					case RECALL -> {
						if (canRecall(context.player())) {
							npc.recall(context.player());
						}
					}
				}
			}, (clientCtx, data) -> {},
			MenuAction.STREAM_CODEC, MenuAction.class);

	private static final DataApplier<NpcContainerMenu, NpcSkin> SKIN = new DataApplier<>(
			(context, skin) -> context.receiver().npc.setSkin(skin),
			(context, skin) -> {},
			NpcSkin.STREAM_CODEC, NpcSkin.class);

	private static final DataApplier<NpcContainerMenu, Boolean> STANDS_GROUND = new DataApplier<>(
			(context, standsGround) -> {
				if (context.receiver().npc instanceof PlayerOwnedNpc playerNpc) {
					playerNpc.setStandsGround(standsGround);
				}
			}, (context, standsGround) -> context.receiver().standsGround = standsGround,
			ByteBufCodecs.BOOL, Boolean.class);

	private static final DataApplier<NpcContainerMenu, NpcOverrides> OVERRIDES = new DataApplier<>(
			(context, overrides) -> {
				if (context.player().hasInfiniteMaterials()) {
					context.receiver().npc.setOverrides(overrides);
				}
			}, (context, overrides) -> context.receiver().overrides = overrides,
			NpcOverrides.STREAM_CODEC, NpcOverrides.class);

	/** The name of somebody who was on this server before, others are ignored. */
	private static final DataApplier<NpcContainerMenu, String> OWNER = new DataApplier<>(
			(context, name) -> {
				if (context.player().hasInfiniteMaterials() && context.receiver().npc instanceof PlayerOwnedNpc playerNpc && context.player().level() instanceof ServerLevel level) {
					ServerPlayer online = level.getServer().getPlayerList().getPlayerByName(name);
					if (online != null) {
						playerNpc.setOwner(online.nameAndId());
					} else {
						level.getServer().services().nameToIdCache().get(name).ifPresent(playerNpc::setOwner);
					}
				}
			}, (context, name) -> {},
			ByteBufCodecs.STRING_UTF8, String.class);

	private static final DataApplier<NpcContainerMenu, Boolean> CAN_RECALL = new DataApplier<>(
			(context, canRecall) -> {},
			(context, canRecall) -> context.receiver().canRecall = canRecall,
			ByteBufCodecs.BOOL, Boolean.class);

	private final BaseNpc npc;
	private final ContainerData status;
	private NpcOverrides overrides = NpcOverrides.NONE;
	private boolean standsGround;
	private boolean canRecall = true;

	// Client constructor
	public NpcContainerMenu(int containerId, Inventory playerInventory, EntityScreenData screenData) {
		this(containerId, playerInventory, (BaseNpc) playerInventory.player.level().getEntity(screenData.getUniqueId()));

		applyOpeningData(screenData.getOpeningData());
	}

	public NpcContainerMenu(int containerId, Inventory playerInventory, BaseNpc npc) {
		super(AWContainerMenus.NPC, containerId, playerInventory);
		this.npc = npc;

		addEquipmentSlot(npc, EquipmentSlot.MAINHAND, 47, 30, EMPTY_SWORD_BACKGROUND_TEXTURE);
		addEquipmentSlot(npc, EquipmentSlot.OFFHAND, 47, 58, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD);
		addEquipmentSlot(npc, EquipmentSlot.HEAD, 12, 24, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET);
		addEquipmentSlot(npc, EquipmentSlot.CHEST, 12, 43, InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE);
		addEquipmentSlot(npc, EquipmentSlot.LEGS, 12, 62, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS);
		addEquipmentSlot(npc, EquipmentSlot.FEET, 12, 81, InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS);

		addSlot(new Slot(npc.getItems(), PlayerOwnedNpc.ORDER_SLOT, 47, 86, Slot.Section.INPUT) {
			@Override
			public Identifier getNoItemIcon() {
				return EMPTY_ORDER_BACKGROUND_TEXTURE;
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return isOrderForNpc(stack);
			}
		});
		addSlot(new Slot(npc.getItems(), PlayerOwnedNpc.UPKEEP_ORDER_SLOT, UPKEEP_SLOT_X, UPKEEP_SLOT_Y, Slot.Section.INPUT) {
			@Override
			public Identifier getNoItemIcon() {
				return EMPTY_UPKEEP_BACKGROUND_TEXTURE;
			}

			@Override
			public boolean mayPlace(ItemStack stack) {
				return stack.is(AWItems.UPKEEP_ORDER);
			}
		});
		addStandardInventorySlots(playerInventory, 8, 153);

		status = npc instanceof PlayerOwnedNpc playerNpc && !npc.level().isClientSide() ? statusOf(playerNpc) : new SimpleContainerData(STATUS_SIZE);
		addDataSlots(status);
	}

	private static ContainerData statusOf(PlayerOwnedNpc npc) {
		return new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case 0 -> npc.getLevel();
					case 1 -> npc.getBaseLevel();
					// These are sent as a short.
					default -> Math.min(Short.MAX_VALUE, Math.ceilDiv(npc.upkeep().getTicksRemaining(), 20));
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return STATUS_SIZE;
			}
		};
	}

	public int getJobLevel() {
		return status.get(0);
	}

	public int getBaseLevel() {
		return status.get(1);
	}

	public int getUpkeepSeconds() {
		return status.get(2);
	}

	public void setNpcName(String name) {
		npc.setNpcName(name);
		sendDataToServer("name", name);
	}

	public void setSongs(SongSettings songs) {
		npc.setSongs(songs);
		sendDataToServer("songs", songs);
	}

	public static boolean canRecall(Player player) {
		return !AWConfig.npcRepackCreativeOnly || player.hasInfiniteMaterials();
	}

	public boolean canRecall() {
		return canRecall;
	}

	public void setSkin(NpcSkin skin) {
		npc.setSkin(skin);
		sendDataToServer("skin", skin);
	}

	public boolean standsGround() {
		return standsGround;
	}

	public void setStandsGround(boolean standsGround) {
		this.standsGround = standsGround;
		sendDataToServer("stands_ground", standsGround);
	}

	public NpcOverrides getOverrides() {
		return overrides;
	}

	public void setOverrides(NpcOverrides overrides) {
		this.overrides = overrides;
		sendDataToServer("overrides", overrides);
	}

	public void setOwner(String name) {
		sendDataToServer("owner", name);
	}

	public void setFollowingPlayer(Boolean follow) {
		sendDataToServer("follow_player", follow);
	}

	public void setHome() {
		sendDataToServer("action", MenuAction.SET_HOME);
	}

	public void clearHome() {
		sendDataToServer("action", MenuAction.CLEAR_HOME);
	}

	public void recall() {
		sendDataToServer("action", MenuAction.RECALL);
	}

	public String getNpcName() {
		return npc.getNpcName();
	}

	private boolean isOrderForNpc(ItemStack stack) {
		if (!(npc instanceof PlayerOwnedNpc playerNpc)) {
			return false;
		}
		return switch (playerNpc.getRole()) {
			case WORKER -> stack.is(AWItems.WORK_ORDER);
			case COMBAT -> stack.is(AWItems.COMBAT_ORDER);
			case COURIER -> stack.is(AWItems.ROUTING_ORDER);
			case TRADER -> stack.is(AWItems.TRADE_ORDER);
			default -> false;
		};
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		if (index < NPC_SLOTS) {
			if (!moveItemStackTo(stack, NPC_SLOTS, slots.size(), true)) {
				return ItemStack.EMPTY;
			}
		} else {
			boolean moved = false;
			// The hands accept everything, so they come last.
			for (int target : new int[]{2, 3, 4, 5, 6, 7, 0, 1}) {
				if (!moved && slots.get(target).mayPlace(stack)) {
					moved = moveItemStackTo(stack, target, target + 1, false);
				}
			}
			if (!moved) {
				return ItemStack.EMPTY;
			}
		}
		slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
		return original;
	}

	@Override
	public boolean stillValid(Player player) {
		return npc.isAlive() && player.distanceToSqr(npc) < 64;
	}

	private void addEquipmentSlot(BaseNpc npc, EquipmentSlot slot, int x, int y, Identifier background) {
		addSlot(new MobEquipmentSlot(npc, slot.getId(), x, y, slot, background) {
			@Override
			public @Nullable Identifier getNoItemIcon() {
				return background;
			}
		});
	}

	public BaseNpc getNpc() {
		return npc;
	}

	@Override
	public @Nullable DataApplier<? extends ExtendedContainerMenu, ?> getDataApplier(String name) {
		return switch (name) {
			case "action" -> NpcContainerMenu.ACTION;
			case "songs" -> NpcContainerMenu.SONGS;
			case "skin" -> NpcContainerMenu.SKIN;
			case "stands_ground" -> NpcContainerMenu.STANDS_GROUND;
			case "overrides" -> NpcContainerMenu.OVERRIDES;
			case "owner" -> NpcContainerMenu.OWNER;
			case "can_recall" -> NpcContainerMenu.CAN_RECALL;
			case "name" -> NpcContainerMenu.NPC_NAME;
			case "follow_player" -> NpcContainerMenu.FOLLOWING_PLAYER;
			default -> throw new IllegalStateException("Unexpected value, data applier with name {" + name + "} does not exist for " + NpcContainerMenu.class);
		};
	}

	public enum MenuAction {
		SET_HOME,
		CLEAR_HOME,
		RECALL,
		;

		private static final StreamCodec<ByteBuf, MenuAction> STREAM_CODEC = StreamCodec.of(
				(buf, cmd) -> {
					PayloadHelper.writeString(cmd.toString(), buf);
				},
				(buf) -> MenuAction.valueOf(PayloadHelper.readString(buf)));
	}
}
