package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.util.MenuBlock;

public class WarehouseStorageBlock extends MenuBlock {

	/** How many items fit in a storage of every size, from small to large. */
	public enum Size {
		SMALL(9 * 64), MEDIUM(2 * 9 * 64), LARGE(3 * 9 * 64);

		private final int capacity;

		Size(int capacity) {
			this.capacity = capacity;
		}

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private final Size size;

	public WarehouseStorageBlock(Properties properties, Size size) {
		super(properties, WarehouseStorageBlockEntity::new);
		this.size = size;
	}

	public int getCapacity() {
		return size.capacity;
	}
}
