package io.github.steaf23.ancientwarfare.automation.warehouse;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import io.netty.buffer.ByteBuf;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A menu with slots that only show what kind of item someone chose, and how many. The item itself stays with the player.
 */
public abstract class FilterMenu extends ExtendedContainerMenu {

	public static final int MAX_AMOUNT = 9999;
	private static final int BIG_STEP = 16;
	public static final String AMOUNT = "amount";

	/** A number that the player typed for a filter. */
	public record SetAmount(int slot, int amount) {

		static final StreamCodec<ByteBuf, SetAmount> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, SetAmount::slot,
				ByteBufCodecs.VAR_INT, SetAmount::amount,
				SetAmount::new);
	}

	private final @Nullable FilterHolder holder;
	private final boolean hasAmounts;

	/**
	 * @param holder null on the client.
	 * @param hasAmounts whether the filters are about a number of items, and not only about the kind.
	 */
	protected FilterMenu(MenuType<?> type, int containerId, Inventory playerInv, @Nullable FilterHolder holder, boolean hasAmounts) {
		super(type, containerId, playerInv);
		this.holder = holder;
		this.hasAmounts = hasAmounts;
	}

	/** Whether a number can be typed for this slot. */
	public boolean canSetAmount(@Nullable Slot slot) {
		return hasAmounts && slot instanceof FilterSlot && slot.hasItem();
	}

	private void setAmount(int slot, int amount) {
		if (slot >= 0 && slot < slots.size() && canSetAmount(slots.get(slot))) {
			slots.get(slot).set(withAmount(slots.get(slot).getItem(), Math.max(1, amount)));
			if (holder != null) {
				holder.onFiltersChanged();
			}
		}
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return key.equals(AMOUNT) ? new DataApplier<FilterMenu, SetAmount>((context, change) -> {
			if (stillValid(context.player())) {
				setAmount(change.slot, change.amount);
			}
		}, (_, _) -> {}, SetAmount.CODEC, SetAmount.class) : null;
	}

	/** Has to come after all other slots, so shift clicking other slots can leave these alone. */
	protected void addFilterSlots(int count, int x, int y, int xStep, int yStep) {
		FilterContainer container = new FilterContainer(holder == null ? new Filters(count) : holder.getFilters());
		for (int i = 0; i < count; i++) {
			addSlot(new FilterSlot(container, i, x + i * xStep, y + i * yStep));
		}
	}

	@Override
	public void clicked(int slotIndex, int button, ContainerInput input, Player player) {
		if (slotIndex < 0 || slotIndex >= slots.size() || !(slots.get(slotIndex) instanceof FilterSlot slot)) {
			super.clicked(slotIndex, button, input, player);
			return;
		}
		ItemStack current = slot.getItem();
		ItemStack changed = switch (input) {
			case PICKUP -> {
				if (!getCarried().isEmpty()) {
					yield getCarried().copyWithCount(hasAmounts && button == 0 ? getCarried().getCount() : 1);
				}
				yield hasAmounts ? withAmount(current, current.getCount() + (button == 0 ? 1 : -1)) : ItemStack.EMPTY;
			}
			case QUICK_MOVE -> hasAmounts ? withAmount(current, current.getCount() + (button == 0 ? BIG_STEP : -BIG_STEP)) : ItemStack.EMPTY;
			case THROW -> ItemStack.EMPTY;
			default -> current;
		};
		if (!ItemStack.matches(current, changed)) {
			slot.set(changed);
			if (holder != null) {
				holder.onFiltersChanged();
			}
		}
	}

	private static ItemStack withAmount(ItemStack stack, int amount) {
		return stack.copyWithCount(Math.clamp(amount, 0, MAX_AMOUNT));
	}

	@Override
	public boolean canDragTo(Slot slot) {
		return !(slot instanceof FilterSlot) && super.canDragTo(slot);
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		return !(slot instanceof FilterSlot) && super.canTakeItemForPickAll(stack, slot);
	}

	public static class FilterSlot extends Slot {

		FilterSlot(FilterContainer container, int slot, int x, int y) {
			super(container, slot, x, y, Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}

		@Override
		public boolean isFake() {
			return true;
		}
	}

	private static class FilterContainer extends SimpleContainer {

		private final Filters filters;

		FilterContainer(Filters filters) {
			super(filters.size());
			this.filters = filters;
		}

		@Override
		public ItemStack getItem(int slot) {
			return filters.getStack(slot).copyWithCount(filters.getAmount(slot));
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			filters.set(slot, stack, stack.getCount());
		}
	}
}
