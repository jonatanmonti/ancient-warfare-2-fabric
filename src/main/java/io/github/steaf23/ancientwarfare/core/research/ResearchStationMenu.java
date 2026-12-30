package io.github.steaf23.ancientwarfare.core.research;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

public class ResearchStationMenu extends ExtendedContainerMenu {

	public static final int BUTTON_USE_ADJACENT = 0;
	public static final int BUTTON_DIRECTION = 1;
	public static final int BUTTON_SIDE = 2;

	public static final String ENQUEUE = "enqueue";
	public static final String DEQUEUE = "dequeue";

	private final Container container;
	private final @Nullable ResearchStationBlockEntity station;
	private ResearchStationPayload.Status status = ResearchStationPayload.Status.EMPTY;

	public ResearchStationMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, new SimpleContainer(ResearchStationBlockEntity.SIZE), null);
	}

	// Server ctor
	public ResearchStationMenu(int containerId, Inventory playerInv, ResearchStationBlockEntity station) {
		this(containerId, playerInv, station, station);
		station.addViewer();
	}

	private ResearchStationMenu(int containerId, Inventory playerInv, Container container, @Nullable ResearchStationBlockEntity station) {
		super(AWContainerMenus.RESEARCH_STATION, containerId, playerInv);
		this.container = container;
		this.station = station;

		addSlot(new Slot(container, ResearchStationBlockEntity.BOOK_SLOT, 8, 22, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return ResearchBook.getResearcher(stack) != null;
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		for (int y = 0; y < 3; y++) {
			for (int x = 0; x < 3; x++) {
				addSlot(new Slot(container, ResearchStationBlockEntity.FIRST_RESOURCE_SLOT + y * 3 + x, 26 + 18 * x, 98 + 18 * y, Slot.Section.CONTAINER));
			}
		}
		addStandardInventorySlots(playerInv, 8, 158);
	}

	public ResearchStationPayload.Status getStatus() {
		return status;
	}

	/** Called on the client when the server sends an update. */
	public void setStatus(ResearchStationPayload.Status status) {
		this.status = status;
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (station != null && getPlayer() instanceof ServerPlayer player) {
			ResearchStationPayload.Status newStatus = station.getStatus();
			if (!newStatus.equals(status)) {
				status = newStatus;
				ServerPlayNetworking.send(player, new ResearchStationPayload(containerId, status));
			}
		}
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (station == null) {
			return false;
		}
		switch (id) {
			case BUTTON_USE_ADJACENT -> station.toggleUseAdjacentInventory();
			case BUTTON_DIRECTION -> station.cycleInventoryDirection();
			case BUTTON_SIDE -> station.cycleInventorySide();
			default -> {
				return false;
			}
		}
		return true;
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return switch (key) {
			case ENQUEUE -> queueApplier(PlayerResearch::enqueue);
			case DEQUEUE -> queueApplier(PlayerResearch::dequeue);
			default -> null;
		};
	}

	private DataApplier<ResearchStationMenu, Identifier> queueApplier(QueueChange change) {
		return new DataApplier<>((context, id) -> {
			NameAndId researcher = station == null ? null : station.getResearcher();
			if (researcher != null && stillValid(context.player())) {
				Registry<ResearchGoal> goals = ResearchGoal.registry(context.player().registryAccess());
				ResearchData.get(context.player().level().getServer()).update(researcher.id(), research -> change.apply(research, id, goals));
			}
		}, (context, id) -> {}, Identifier.STREAM_CODEC, Identifier.class);
	}

	@Override
	public @NotNull ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		int playerStart = ResearchStationBlockEntity.SIZE;
		boolean moved = index < playerStart
				? moveItemStackTo(stack, playerStart, slots.size(), true)
				: moveItemStackTo(stack, 0, playerStart, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return original;
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (station != null) {
			station.removeViewer();
		}
	}

	@FunctionalInterface
	private interface QueueChange {
		PlayerResearch apply(PlayerResearch research, Identifier goal, Registry<ResearchGoal> goals);
	}
}
