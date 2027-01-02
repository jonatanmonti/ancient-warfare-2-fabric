package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.mixin.MobAccessor;
import io.github.steaf23.ancientwarfare.mixin.NearestAttackableTargetGoalAccessor;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

import java.util.Comparator;

/** Everything that attacks players also attacks the npcs that would attack it. */
public final class MonsterTargets {

	private MonsterTargets() {
	}

	public static void initialize() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, _) -> {
			if (!(entity instanceof PathfinderMob mob) || entity instanceof BaseNpc) {
				return;
			}
			GoalSelector targets = ((MobAccessor) mob).ancientwarfare$getTargetSelector();
			targets.getAvailableGoals().stream()
					.filter(goal -> goal.getGoal() instanceof NearestAttackableTargetGoal<?> target && ((NearestAttackableTargetGoalAccessor) target).ancientwarfare$getTargetType() == Player.class)
					.min(Comparator.comparingInt(WrappedGoal::getPriority))
					.ifPresent(goal -> targets.addGoal(goal.getPriority(), new NearestAttackableTargetGoal<>(mob, BaseNpc.class, 10, true, false, (npc, _) -> ((BaseNpc) npc).isHostileTowards(mob))));
		});
	}
}
