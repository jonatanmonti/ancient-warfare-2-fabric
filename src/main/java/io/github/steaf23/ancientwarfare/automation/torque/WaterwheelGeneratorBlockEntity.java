package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;

/**
 * Makes energy with the wheel behind it, when water falls on one side of it or flows below it.
 */
public class WaterwheelGeneratorBlockEntity extends SingleCellBlockEntity {

	private static final int CHECK_TIME = 20;
	private static final int WHEEL_SPEED = 6;

	private enum Content {
		AIR, WATER, OTHER
	}

	private boolean hasWheel = false;
	/** 1, -1, or 0 when the water stands still. */
	private int wheelDirection = 0;
	private final Spin wheel = new Spin();

	public WaterwheelGeneratorBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.WATERWHEEL_GENERATOR, pos, state, new TorqueCell(0, 4, 32, TorqueTier.LIGHT.efficiency()));
	}

	/** Whether there is a wheel, and water for it. */
	public boolean hasWheel() {
		return hasWheel;
	}

	public float getWheelRotation(float partialTick) {
		return wheel.get(partialTick);
	}

	@Override
	protected void update(ServerLevel level) {
		if (level.getGameTime() % CHECK_TIME == 0) {
			boolean hadWheel = hasWheel;
			int oldDirection = wheelDirection;
			hasWheel = checkSurroundings(level);
			if (hasWheel != hadWheel || wheelDirection != oldDirection) {
				sync();
			}
		}
		if (hasWheel) {
			cell.setEnergy(cell.getEnergy() + AWConfig.waterwheelOutput);
		}
	}

	private boolean checkSurroundings(ServerLevel level) {
		Direction back = getFacing().getOpposite();
		BlockPos middle = getBlockPos().relative(back);
		if (get(level, middle) != Content.AIR || get(level, middle.above()) != Content.AIR) {
			return false;
		}
		BlockPos right = middle.relative(back.getClockWise());
		BlockPos left = middle.relative(back.getCounterClockWise());
		for (BlockPos side : new BlockPos[]{left, right}) {
			for (int y = -1; y <= 1; y++) {
				if (get(level, side.above(y)) == Content.OTHER) {
					return false;
				}
			}
		}
		if (isFalling(level, left)) {
			wheelDirection = -1;
			return isFree(level, right);
		} else if (isFalling(level, right)) {
			wheelDirection = 1;
			return isFree(level, left);
		}
		if (get(level, left.below()) != Content.WATER || get(level, right.below()) != Content.WATER || get(level, middle.below()) != Content.WATER) {
			return false;
		}
		wheelDirection = Integer.signum(level.getFluidState(right.below()).getAmount() - level.getFluidState(left.below()).getAmount());
		return true;
	}

	private static boolean isFalling(ServerLevel level, BlockPos side) {
		return get(level, side) == Content.WATER && get(level, side.below()) == Content.WATER;
	}

	private static boolean isFree(ServerLevel level, BlockPos side) {
		return get(level, side) == Content.AIR && get(level, side.above()) == Content.AIR;
	}

	private static Content get(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isAir() ? Content.AIR : state.getFluidState().is(FluidTags.WATER) && state.getCollisionShape(level, pos).isEmpty() ? Content.WATER : Content.OTHER;
	}

	@Override
	protected void clientTick() {
		super.clientTick();
		wheel.turn(hasWheel ? WHEEL_SPEED * wheelDirection : 0);
	}

	@Override
	public boolean canInputTorque(Direction side) {
		return false;
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		hasWheel = input.getBooleanOr("has_wheel", false);
		wheelDirection = input.getIntOr("wheel_direction", 0);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.putBoolean("has_wheel", hasWheel);
		output.putInt("wheel_direction", wheelDirection);
	}
}
