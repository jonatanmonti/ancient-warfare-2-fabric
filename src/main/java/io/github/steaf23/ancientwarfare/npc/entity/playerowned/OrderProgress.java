package io.github.steaf23.ancientwarfare.npc.entity.playerowned;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * How far an npc is with its order, so that it goes on with it after the world was closed.
 */
public class OrderProgress {

	/** The entry of the order that it does now. */
	public int index;
	/** For how long it does that. */
	public int ticks;
	/** The point that a trader restocks at, or -1 when it isn't restocking. */
	public int restockPoint = -1;

	public void reset() {
		index = 0;
		ticks = 0;
		restockPoint = -1;
	}

	void read(ValueInput values) {
		index = Math.max(0, values.getIntOr("order_index", 0));
		ticks = Math.max(0, values.getIntOr("order_ticks", 0));
		restockPoint = values.getIntOr("order_restock_point", -1);
	}

	void write(ValueOutput values) {
		values.putInt("order_index", index);
		values.putInt("order_ticks", ticks);
		values.putInt("order_restock_point", restockPoint);
	}
}
