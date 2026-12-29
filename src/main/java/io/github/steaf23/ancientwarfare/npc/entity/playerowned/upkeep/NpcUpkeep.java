package io.github.steaf23.ancientwarfare.npc.entity.playerowned.upkeep;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * How long an npc can go on before it has to eat.
 */
public class NpcUpkeep {

	/** How much an npc eats when it has no upkeep order: five minutes. */
	public static final int DEFAULT_AMOUNT = 6000;

	private final UpkeepValueProvider valueProvider;
	private int ticksRemaining;

	public NpcUpkeep(UpkeepValueProvider valueProvider) {
		this.valueProvider = valueProvider;
	}

	public void read(ValueInput values) {
		ticksRemaining = values.getIntOr("upkeep_ticks_remaining", 0);
	}

	public void write(ValueOutput values) {
		values.putInt("upkeep_ticks_remaining", ticksRemaining);
	}

	public int getTicksRemaining() {
		return ticksRemaining;
	}

	public void add(int ticks) {
		ticksRemaining += ticks;
	}

	public int getValue(ItemStack stack) {
		return stack.isEmpty() ? 0 : valueProvider.getValue(stack);
	}

	/** Eats from the given slots until it has enough for the given number of ticks. */
	public void refillFromContainer(Container source, int[] slots, int amount) {
		for (int slot : slots) {
			int value = getValue(source.getItem(slot));
			while (value > 0 && ticksRemaining < amount && !source.getItem(slot).isEmpty()) {
				source.removeItem(slot, 1);
				ticksRemaining += value;
			}
		}
		source.setChanged();
	}

	public void tick() {
		if (ticksRemaining > 0) {
			ticksRemaining--;
		}
	}

	public boolean isHungry() {
		return ticksRemaining <= 0;
	}
}
