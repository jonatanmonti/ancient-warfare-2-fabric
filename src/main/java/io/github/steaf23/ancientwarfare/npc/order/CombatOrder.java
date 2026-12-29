package io.github.steaf23.ancientwarfare.npc.order;

import com.mojang.serialization.Codec;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The points that a soldier patrols.
 */
public record CombatOrder(List<GlobalPos> positions) implements NpcOrder<CombatOrder> {

	public static final int MAX_SIZE = 64;
	public static final CombatOrder EMPTY = new CombatOrder(List.of());
	public static final Codec<CombatOrder> CODEC = GlobalPos.CODEC.listOf().xmap(CombatOrder::new, CombatOrder::positions);

	@Override
	public @Nullable CombatOrder with(Level level, GlobalPos pos, Direction side) {
		if (positions.size() >= MAX_SIZE) {
			return null;
		}
		// A patrol stays in one dimension, a point somewhere else starts a new one.
		List<GlobalPos> result = new ArrayList<>(positions.stream().filter(p -> p.dimension().equals(pos.dimension())).toList());
		result.add(pos);
		return new CombatOrder(List.copyOf(result));
	}

	@Override
	public CombatOrder apply(Edit edit, ItemStack stack) {
		return new CombatOrder(NpcOrder.edit(positions, edit));
	}
}
