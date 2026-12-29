package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Shows everything in a storage or in a warehouse. The items don't have slots, players put them in and take them out by clicking the list.
 */
public abstract class StoredItemsMenu extends FilterMenu {

	public static final String CLICK = "click";

	/**
	 * A click on the list.
	 *
	 * @param id the item that was clicked, or -1 for none.
	 */
	public record Click(int id, boolean right, boolean shift) {

		static final StreamCodec<ByteBuf, Click> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT.map(id -> id - 1, id -> id + 1), Click::id,
				ByteBufCodecs.BOOL, Click::right,
				ByteBufCodecs.BOOL, Click::shift,
				Click::new);
	}

	private final @Nullable ItemSource source;
	private int playerStart;

	// What the player knows about. The numbers of the items never change while the menu is open.
	private final Map<ItemKey, Integer> ids = new HashMap<>();
	private final List<ItemKey> items = new ArrayList<>();
	private Map<ItemKey, Integer> knownContents = Map.of();
	private int knownChanges;
	private int knownCapacity = -1;

	// The same on the client.
	private final Map<Integer, StoredItemsPayload.Entry> entries = new LinkedHashMap<>();
	private int capacity;
	private int revision;

	protected StoredItemsMenu(MenuType<?> type, int containerId, Inventory playerInv, @Nullable ItemSource source, @Nullable FilterHolder holder) {
		super(type, containerId, playerInv, holder, false);
		this.source = source;
	}

	protected void addPlayerSlots(Inventory playerInv, int x, int y) {
		playerStart = slots.size();
		addStandardInventorySlots(playerInv, x, y);
	}

	// ---- What the client knows ----

	public Iterable<StoredItemsPayload.Entry> getEntries() {
		return entries.values();
	}

	public int getStoredCount() {
		return entries.values().stream().mapToInt(StoredItemsPayload.Entry::count).sum();
	}

	public int getCapacity() {
		return capacity;
	}

	/** Changes whenever the list does. */
	public int getRevision() {
		return revision;
	}

	public void update(StoredItemsPayload payload) {
		capacity = payload.capacity();
		for (StoredItemsPayload.Entry entry : payload.changed()) {
			if (entry.count() > 0) {
				entries.put(entry.id(), entry);
			} else {
				entries.remove(entry.id());
			}
		}
		revision++;
	}

	// ---- The server ----

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (source == null || !(getPlayer() instanceof ServerPlayer player)) {
			return;
		}
		int changes = source.getChanges();
		int currentCapacity = source.getCapacity();
		if (changes == knownChanges && currentCapacity == knownCapacity) {
			return;
		}
		Map<ItemKey, Integer> contents = Map.copyOf(source.getContents());
		Set<ItemKey> all = new HashSet<>(knownContents.keySet());
		all.addAll(contents.keySet());
		List<StoredItemsPayload.Entry> changed = new ArrayList<>();
		for (ItemKey item : all) {
			int count = contents.getOrDefault(item, 0);
			if (count != knownContents.getOrDefault(item, 0)) {
				int id = ids.computeIfAbsent(item, key -> {
					items.add(key);
					return items.size() - 1;
				});
				changed.add(new StoredItemsPayload.Entry(id, count > 0 ? item.toStack(1) : ItemStack.EMPTY, count));
			}
		}
		if (!changed.isEmpty() || currentCapacity != knownCapacity) {
			ServerPlayNetworking.send(player, new StoredItemsPayload(containerId, currentCapacity, changed));
		}
		knownContents = contents;
		knownChanges = changes;
		knownCapacity = currentCapacity;
	}

	private void click(Player player, Click click) {
		if (source == null || !stillValid(player)) {
			return;
		}
		ItemStack carried = getCarried();
		ItemKey item = click.id >= 0 && click.id < items.size() ? items.get(click.id) : null;
		if (click.shift && item != null) {
			if (click.right) {
				takeOneMore(item, carried);
			} else {
				takeToInventory(player, item);
			}
		} else if (!carried.isEmpty()) {
			int amount = click.right ? 1 : carried.getCount();
			int stored = amount - source.insert(carried.copyWithCount(amount)).getCount();
			setCarried(carried.copyWithCount(carried.getCount() - stored));
		} else if (item != null) {
			int stack = Math.min(source.getContents().getOrDefault(item, 0), item.getMaxStackSize());
			int taken = source.extract(item, click.right ? (stack + 1) / 2 : stack);
			setCarried(taken > 0 ? item.toStack(taken) : ItemStack.EMPTY);
		}
	}

	private void takeOneMore(ItemKey item, ItemStack carried) {
		if (carried.isEmpty() || ItemKey.of(carried).equals(item) && carried.getCount() < item.getMaxStackSize()) {
			if (source.extract(item, 1) > 0) {
				setCarried(item.toStack(carried.getCount() + 1));
			}
		}
	}

	private void takeToInventory(Player player, ItemKey item) {
		int taken = source.extract(item, item.getMaxStackSize());
		if (taken > 0) {
			ItemStack stack = item.toStack(taken);
			player.getInventory().add(stack);
			ItemStack rest = stack.isEmpty() ? ItemStack.EMPTY : source.insert(stack);
			if (!rest.isEmpty()) {
				player.getInventory().placeItemBackInInventory(rest, Prediction.SERVER_ONLY);
			}
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (source != null && index >= playerStart && slot.hasItem()) {
			slot.setByPlayer(source.insert(slot.getItem()));
		}
		// It is done at once, there is no need to try again.
		return ItemStack.EMPTY;
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return key.equals(CLICK) ? new DataApplier<StoredItemsMenu, Click>((context, click) -> click(context.player(), click), (_, _) -> {}, Click.CODEC, Click.class) : null;
	}

	@Override
	public boolean stillValid(Player player) {
		return source == null || source.stillValid(player);
	}
}
