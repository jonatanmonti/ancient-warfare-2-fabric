package io.github.steaf23.ancientwarfare.structure.entity;

import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What someone sitting on a chair rides. It has no looks of its own and goes away when they stand up. */
public class SeatEntity extends Entity {

	public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public static void sit(ServerLevel level, BlockPos pos, double height, Player player) {
		if (!level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) {
			return;
		}
		SeatEntity seat = new SeatEntity(AWEntities.SEAT, level);
		seat.setPos(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5);
		level.addFreshEntity(seat);
		player.startRiding(seat);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide() && (getPassengers().isEmpty() || level().getBlockState(blockPosition()).isAir())) {
			discard();
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		return new Vec3(getX(), blockPosition().getY() + 1, getZ());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
