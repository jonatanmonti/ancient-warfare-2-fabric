package io.github.steaf23.ancientwarfare.npc.order;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.upkeep.NpcUpkeep;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Where an npc gets its food, and how much it eats.
 */
public record UpkeepOrder(Optional<GlobalPos> pos, Direction side, int amount) implements NpcOrder<UpkeepOrder> {

	public static final UpkeepOrder EMPTY = new UpkeepOrder(Optional.empty(), Direction.DOWN, NpcUpkeep.DEFAULT_AMOUNT);

	public static final Codec<UpkeepOrder> CODEC = RecordCodecBuilder.create(i -> i.group(
			GlobalPos.CODEC.optionalFieldOf("pos").forGetter(UpkeepOrder::pos),
			Direction.CODEC.fieldOf("side").forGetter(UpkeepOrder::side),
			Codec.INT.fieldOf("amount").forGetter(UpkeepOrder::amount)
	).apply(i, UpkeepOrder::new));

	@Override
	public List<GlobalPos> positions() {
		return pos.stream().toList();
	}

	@Override
	public @Nullable UpkeepOrder with(Level level, GlobalPos newPos, Direction newSide) {
		if (!(level.getBlockEntity(newPos.pos()) instanceof Container)) {
			return null;
		}
		return new UpkeepOrder(Optional.of(newPos), Direction.DOWN, NpcUpkeep.DEFAULT_AMOUNT);
	}

	@Override
	public UpkeepOrder apply(Edit edit, ItemStack stack) {
		return switch (edit.action()) {
			case REMOVE -> EMPTY;
			case SET_TIME -> new UpkeepOrder(pos, side, Math.clamp(edit.value(), 0, WorkOrder.MAX_TIME));
			case NEXT_SIDE -> new UpkeepOrder(pos, Direction.values()[(side.ordinal() + 1) % Direction.values().length], amount);
			default -> this;
		};
	}
}
