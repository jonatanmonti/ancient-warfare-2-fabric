package io.github.steaf23.ancientwarfare.npc.trade;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.util.CountedItem;
import io.github.steaf23.ancientwarfare.core.util.SidedContainer;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Prediction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * What a player has to give, and what they get for it.
 */
public record Trade(List<CountedItem> input, List<CountedItem> output) {

	public static final int MAX_ITEMS = 9;
	public static final Trade EMPTY = new Trade(List.of(), List.of());

	public static final Codec<Trade> CODEC = RecordCodecBuilder.create(i -> i.group(
			CountedItem.CODEC.listOf().fieldOf("input").forGetter(Trade::input),
			CountedItem.CODEC.listOf().fieldOf("output").forGetter(Trade::output)
	).apply(i, Trade::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, Trade> STREAM_CODEC = StreamCodec.composite(
			CountedItem.STREAM_CODEC.apply(ByteBufCodecs.list()), Trade::input,
			CountedItem.STREAM_CODEC.apply(ByteBufCodecs.list()), Trade::output,
			Trade::new);

	public boolean isValid() {
		return !input.isEmpty() && !output.isEmpty();
	}

	/** Whether the inventory has everything that the player gets. */
	public boolean isInStock(SidedContainer storage) {
		return has(storage, output);
	}

	private static boolean has(SidedContainer container, List<CountedItem> items) {
		return items.stream().allMatch(item -> container.count(item::matches) >= item.count());
	}

	/**
	 * Trades once, or not at all when something is missing.
	 * @param storage where the items of the trader come from and go to, or null when it has as much as it wants
	 */
	public boolean perform(Player player, @Nullable SidedContainer storage) {
		// Without the armor, so that nobody sells the helmet they wear.
		SimpleContainer pockets = new SimpleContainer(Inventory.INVENTORY_SIZE);
		copy(player.getInventory().getNonEquipmentItems(), pockets.getItems());
		SidedContainer playerItems = SidedContainer.of(pockets);
		if (!isValid() || !has(playerItems, input)) {
			return false;
		}
		// Everything is tried on copies first, so that nothing changes when it doesn't fit.
		SimpleContainer newStorage = storage == null ? new SimpleContainer(27 * 4) : new SimpleContainer(storage.container().getContainerSize()) {
			@Override
			public boolean canPlaceItem(int slot, ItemStack stack) {
				return storage.container().canPlaceItem(slot, stack);
			}
		};
		SidedContainer traderItems = SidedContainer.of(newStorage);
		if (storage != null) {
			for (int i = 0; i < newStorage.getContainerSize(); i++) {
				newStorage.getItems().set(i, storage.container().getItem(i).copy());
			}
			if (!isInStock(traderItems)) {
				return false;
			}
		}
		SimpleContainer goods = new SimpleContainer(27 * 4);
		if (storage != null) {
			for (CountedItem item : output) {
				if (traderItems.moveTo(SidedContainer.of(goods), item::matches, item.count()) < item.count()) {
					return false;
				}
			}
		} else {
			for (CountedItem item : output) {
				for (int left = item.count(); left > 0; left -= item.stack().getMaxStackSize()) {
					goods.addItem(item.stack().copyWithCount(Math.min(left, item.stack().getMaxStackSize())));
				}
			}
		}
		for (CountedItem item : input) {
			// A trader without a storage throws away what it doesn't need.
			SidedContainer target = storage == null ? SidedContainer.of(new SimpleContainer(27 * 8)) : traderItems;
			if (playerItems.moveTo(target, item::matches, item.count()) < item.count()) {
				return false;
			}
		}

		copy(pockets.getItems(), player.getInventory().getNonEquipmentItems());
		player.getInventory().setChanged();
		if (storage != null) {
			for (int i = 0; i < newStorage.getContainerSize(); i++) {
				storage.container().setItem(i, newStorage.getItem(i));
			}
			storage.container().setChanged();
		}
		for (ItemStack stack : goods.removeAllItems()) {
			player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
		}
		return true;
	}

	private static void copy(NonNullList<ItemStack> from, NonNullList<ItemStack> to) {
		for (int i = 0; i < Math.min(from.size(), to.size()); i++) {
			to.set(i, from.get(i).copy());
		}
	}
}
