package io.github.steaf23.ancientwarfare.npc.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Where an npc goes when it has nothing to do, when it is night, and when it rains.
 */
public class NpcHome {
	private @Nullable BlockPos position = null;

	public void read(ValueInput view) {
		position = view.read("home", BlockPos.CODEC).orElse(null);
	}

	public void write(ValueOutput view) {
		view.storeNullable("home", BlockPos.CODEC, position);
	}

	public @Nullable BlockPos getPosition() {
		return position;
	}

	public boolean exists() {
		return position != null;
	}

	public void clear() {
		position = null;
	}

	public void set(BlockPos pos) {
		position = pos;
	}
}
