package io.github.steaf23.ancientwarfare.npc.command;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.util.EntityHelper;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.item.CommandBaton;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Something that a player told an npc to do with a command baton.
 */
public record NpcCommand(Type type, Optional<BlockPos> pos, Optional<UUID> target) {

	public static final Codec<NpcCommand> CODEC = RecordCodecBuilder.create(i -> i.group(
			Type.CODEC.fieldOf("type").forGetter(NpcCommand::type),
			BlockPos.CODEC.optionalFieldOf("pos").forGetter(NpcCommand::pos),
			UUIDUtil.CODEC.optionalFieldOf("target").forGetter(NpcCommand::target)
	).apply(i, NpcCommand::new));

	public enum Type implements StringRepresentable {
		MOVE,
		ATTACK,
		/** Moves somewhere, and fights whatever is on the way. */
		ATTACK_AREA,
		GUARD,
		SET_HOME,
		CLEAR_HOME,
		SET_UPKEEP,
		CLEAR_UPKEEP,
		CLEAR_COMMAND;

		public static final Codec<Type> CODEC = StringRepresentable.fromEnum(Type::values);

		private boolean needsTarget() {
			return this == ATTACK || this == GUARD;
		}

		private boolean needsPosition() {
			return this == MOVE || this == ATTACK_AREA || this == SET_HOME || this == SET_UPKEEP;
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** What the baton does when the player looks at the given place, or null when it can't do anything there. */
	public static @Nullable NpcCommand create(CommandBaton.Mode mode, HitResult hit) {
		Optional<UUID> target = hit instanceof EntityHitResult entityHit ? Optional.of(entityHit.getEntity().getUUID()) : Optional.empty();
		Optional<BlockPos> pos = hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK ? Optional.of(blockHit.getBlockPos()) : Optional.empty();
		Type type = switch (mode) {
			case CLEAR_COMMAND -> Type.CLEAR_COMMAND;
			case ATTACK -> target.isPresent() ? Type.ATTACK : Type.ATTACK_AREA;
			case MOVE -> target.isPresent() ? Type.GUARD : Type.MOVE;
			case SET_HOME -> Type.SET_HOME;
			case CLEAR_HOME -> Type.CLEAR_HOME;
			case SET_UPKEEP -> Type.SET_UPKEEP;
			case CLEAR_UPKEEP -> Type.CLEAR_UPKEEP;
		};
		NpcCommand command = new NpcCommand(type, pos, target);
		return command.isComplete() ? command : null;
	}

	private boolean isComplete() {
		return (!type.needsPosition() || pos.isPresent()) && (!type.needsTarget() || target.isPresent());
	}

	public @Nullable Entity findTarget(ServerLevel level) {
		return target.map(level::getEntity).orElse(null);
	}

	/** Gives the command to every npc that is selected with the baton that the player holds. */
	public void handle(ServerPlayer player) {
		ItemStack baton = EntityHelper.getItemFromEitherHand(player, AWItems.COMMAND_BATONS);
		if (baton.isEmpty() || !isComplete() || !isInRange(player)) {
			return;
		}
		for (PlayerOwnedNpc npc : CommandBaton.getCommandedNpcs(player.level(), baton)) {
			if (npc.canBeCommandedBy(player)) {
				npc.handlePlayerCommand(this);
			}
		}
	}

	private boolean isInRange(ServerPlayer player) {
		double range = CommandBaton.RANGE + 8;
		if (pos.isPresent() && player.distanceToSqr(Vec3.atCenterOf(pos.get())) > range * range) {
			return false;
		}
		Entity entity = findTarget(player.level());
		return target.isEmpty() || entity != null && player.distanceToSqr(entity) <= range * range;
	}
}
