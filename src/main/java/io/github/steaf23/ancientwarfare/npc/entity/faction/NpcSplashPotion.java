package io.github.steaf23.ancientwarfare.npc.entity.faction;

import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Only affects the enemies of the npc that threw it. */
public class NpcSplashPotion extends ThrownSplashPotion {

	private static final double RANGE = 4;

	public NpcSplashPotion(Level level, LivingEntity owner, ItemStack stack) {
		super(level, owner, stack);
	}

	@Override
	public void onHitAsPotion(ServerLevel level, ItemStack stack, HitResult hit) {
		PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
		AABB box = getBoundingBox().move(hit.getLocation().subtract(position()));
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box.inflate(RANGE, RANGE / 2, RANGE), this::affects)) {
			double distance = Math.sqrt(box.distanceToSqr(target.getBoundingBox()));
			if (distance >= RANGE) {
				continue;
			}
			double strength = hit instanceof EntityHitResult entityHit && entityHit.getEntity() == target ? 1 : 1 - distance / RANGE;
			for (MobEffectInstance effect : contents.getAllEffects()) {
				MobEffect type = effect.getEffect().value();
				if (type.isInstantaneous()) {
					type.applyInstantaneousEffect(level, this, getOwner(), target, effect.getAmplifier(), strength);
				} else {
					MobEffectInstance scaled = new MobEffectInstance(effect.getEffect(), effect.mapDuration(duration -> (int) (strength * duration + 0.5)), effect.getAmplifier(), effect.isAmbient(), effect.isVisible());
					if (!scaled.endsWithin(20)) {
						target.addEffect(scaled, getEffectSource());
					}
				}
			}
		}
	}

	private boolean affects(LivingEntity target) {
		Entity owner = getOwner();
		return target.isAffectedByPotions() && (!(owner instanceof BaseNpc npc) || npc.isHostileTowards(target));
	}
}
