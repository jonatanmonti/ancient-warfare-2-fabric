package io.github.steaf23.ancientwarfare.npc.item;

import net.fabricmc.fabric.api.item.v1.EnchantingContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A weapon that does something special to whoever it hits.
 */
public class WeaponItem extends Item {

	public enum Effect {
		NONE,
		/** Throws the target into the air. */
		KNOCKBACK,
		/** Makes the target slow. */
		FREEZE,
		WITHER
	}

	private final Effect effect;

	public WeaponItem(Properties properties, Effect effect) {
		super(properties);
		this.effect = effect;
	}

	/** A weapon that throws its targets away already can't do it better. */
	@Override
	public boolean canBeEnchantedWith(ItemStack stack, Holder<Enchantment> enchantment, EnchantingContext context) {
		return !(effect == Effect.KNOCKBACK && enchantment.is(Enchantments.KNOCKBACK)) && super.canBeEnchantedWith(stack, enchantment, context);
	}

	@Override
	public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		switch (effect) {
			case NONE -> {
			}
			case KNOCKBACK -> {
				Vec3 direction = target.position().subtract(attacker.position()).multiply(1, 0, 1).normalize();
				target.push(direction.x * 0.6, 0.1, direction.z * 0.6);
			}
			case FREEZE -> {
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50), attacker);
				target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 150), attacker);
			}
			case WITHER -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100), attacker);
		}
	}

	/** Also harvests all the plants around the one that was broken. */
	public static class Scythe extends WeaponItem {
		private static final int HARVEST_RADIUS = 2;

		public Scythe(Properties properties, Effect effect) {
			super(properties, effect);
		}

		@Override
		public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity user) {
			if (!(state.getBlock() instanceof VegetationBlock)) {
				return super.mineBlock(stack, level, state, pos, user);
			}
			if (level instanceof ServerLevel) {
				for (BlockPos other : BlockPos.betweenClosed(pos.offset(-HARVEST_RADIUS, -HARVEST_RADIUS, -HARVEST_RADIUS), pos.offset(HARVEST_RADIUS, HARVEST_RADIUS, HARVEST_RADIUS))) {
					if (level.getBlockState(other).getBlock() instanceof VegetationBlock && level.mayInteract(user, other)) {
						level.destroyBlock(other, true, user);
					}
				}
				stack.hurtAndBreak(2, user, EquipmentSlot.MAINHAND);
			}
			return true;
		}
	}
}
