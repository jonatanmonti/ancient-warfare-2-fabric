package io.github.steaf23.ancientwarfare.structure.builder;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.MenuHelper;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class DraftingStationMenu extends ExtendedContainerMenu {
	/** Starts the work, or stops it. */
	public static final String WORK = "work";
	private static final DataApplier<DraftingStationMenu, Boolean> WORK_APPLIER = new DataApplier<>(
			(context, start) -> context.receiver().work(context.player(), start), (_, _) -> {
	}, ByteBufCodecs.BOOL, Boolean.class);

	private final Container container;
	private final @Nullable DraftingStationBlockEntity station;
	private int knownChanges = -1;
	private StructurePayloads.DraftingStatus status = new StructurePayloads.DraftingStatus(0, "", false, 0, List.of());

	// Client ctor
	public DraftingStationMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, new SimpleContainer(DraftingStationBlockEntity.SIZE), null);
	}

	public DraftingStationMenu(int containerId, Inventory playerInv, DraftingStationBlockEntity station) {
		this(containerId, playerInv, station, station);
	}

	private DraftingStationMenu(int containerId, Inventory playerInv, Container container, @Nullable DraftingStationBlockEntity station) {
		super(AWContainerMenus.DRAFTING_STATION, containerId, playerInv);
		this.container = container;
		this.station = station;
		for (int i = 0; i < DraftingStationBlockEntity.INPUTS; i++) {
			addSlot(new Slot(container, i, 8 + i % 9 * 18, 68 + i / 9 * 18, Slot.Section.CONTAINER));
		}
		addSlot(new Slot(container, DraftingStationBlockEntity.OUTPUT, 152, 44, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return false;
			}
		});
		addStandardInventorySlots(playerInv, 8, 138);
	}

	void choose(ServerPlayer player, StructureHeader header) {
		if (station != null && stillValid(player)) {
			station.choose(header);
		}
	}

	private void work(ServerPlayer player, boolean start) {
		if (station == null || !stillValid(player)) {
			return;
		}
		if (start) {
			station.start();
		} else {
			station.stop();
		}
	}

	public StructurePayloads.DraftingStatus getStatus() {
		return status;
	}

	public void setStatus(StructurePayloads.DraftingStatus status) {
		this.status = status;
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (station != null && station.getStatusChanges() != knownChanges && getPlayer() instanceof ServerPlayer player) {
			knownChanges = station.getStatusChanges();
			StructurePlan plan = station.getPlan();
			ServerPlayNetworking.send(player, new StructurePayloads.DraftingStatus(containerId, plan == null ? "" : plan.name(), station.isStarted(), station.getTotal(), station.getMissing()));
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		int size = DraftingStationBlockEntity.SIZE;
		return MenuHelper.quickMove(slots.get(index), index, size, slots.size(), (stack, start, end, backwards) ->
				moveItemStackTo(stack, start, start == 0 ? DraftingStationBlockEntity.INPUTS : end, backwards), false);
	}

	@Override
	public boolean stillValid(Player player) {
		return container.stillValid(player);
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return key.equals(WORK) ? WORK_APPLIER : null;
	}
}
