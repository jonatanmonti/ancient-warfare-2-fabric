package io.github.steaf23.ancientwarfare.npc.entity;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** What an npc is doing, as shown above its head. */
public enum NpcTask {
	ATTACK, UPKEEP, IDLE_HUNGRY, HOME, WORK, PATROL, GUARD, FOLLOW, WANDER, MOVE, ALARM, FLEE, SLEEP, RAIN;

	/** The name of its picture. */
	public String getTexture() {
		return "task_" + (this == IDLE_HUNGRY ? "upkeep2" : name().toLowerCase(Locale.ROOT));
	}

	public int mask() {
		return 1 << ordinal();
	}

	public static List<NpcTask> fromMask(int mask) {
		return Arrays.stream(values()).filter(task -> (mask & task.mask()) != 0).toList();
	}
}
