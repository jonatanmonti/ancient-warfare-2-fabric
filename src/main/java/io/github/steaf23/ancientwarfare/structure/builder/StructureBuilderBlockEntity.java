package io.github.steaf23.ancientwarfare.structure.builder;

import io.github.steaf23.ancientwarfare.core.util.OwnedBlockEntity;
import net.minecraft.core.HolderGetter;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTile;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.work.Workable;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** First clears the place from top to bottom, then puts one block for every bit of work. */
public class StructureBuilderBlockEntity extends BlockEntity implements OwnedBlockEntity, Workable, TorqueTile {
	private static final int CLEARING = -1;
	private static final double MAX_ENERGY = ENERGY_PER_USE * 3;

	private @Nullable StructurePlan plan;
	private Direction facing = Direction.NORTH;
	private int phase = CLEARING;
	/** How many blocks of the box were gone through in this phase. */
	private int index;
	private double energy;
	private @Nullable StructurePlacer placer;

	public StructureBuilderBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.STRUCTURE_BUILDER, pos, state);
	}

	void start(StructurePlan plan, Direction facing, StructurePlan.@Nullable Progress progress) {
		this.plan = plan;
		this.facing = facing;
		if (progress != null) {
			phase = progress.phase();
			index = progress.index();
		}
		setChanged();
		level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
	}

	/** The place of the structure, or null when there is none. */
	public @Nullable BoundingBox bounds() {
		return plan == null ? null : plan.bounds(origin(), facing);
	}

	private BlockPos origin() {
		return plan.originInFrontOf(getBlockPos(), facing);
	}

	void serverTick(ServerLevel level) {
		if (plan == null) {
			return;
		}
		if (placer == null) {
			StructureData data = StructureLibrary.get(plan.id());
			if (data == null) {
				plan = null;
				return;
			}
			placer = new StructurePlacer(data, origin(), StructurePlan.rotation(facing));
			placer.adapt(level);
		}
		if (energy < ENERGY_PER_USE) {
			return;
		}
		energy -= ENERGY_PER_USE;
		work(level);
		setChanged();
	}

	private void work(ServerLevel level) {
		BoundingBox box = placer.bounds();
		int area = box.getXSpan() * box.getZSpan();
		int volume = area * box.getYSpan();
		while (phase < BuildMaterials.PASSES) {
			while (index < volume) {
				int layer = index / area;
				BlockPos pos = new BlockPos(box.minX() + index % area % box.getXSpan(), phase == CLEARING ? box.maxY() - layer : box.minY() + layer, box.minZ() + index % area / box.getXSpan());
				index++;
				if (phase == CLEARING ? clear(level, pos) : build(level, pos)) {
					return;
				}
			}
			phase++;
			index = 0;
		}
		finish(level, box);
	}

	private boolean clear(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || pos.equals(getBlockPos()) || state.getDestroySpeed(level, pos) < 0) {
			return false;
		}
		if (state.getBlock() instanceof LiquidBlock) {
			level.removeBlock(pos, false);
		} else {
			level.destroyBlock(pos, true);
		}
		return true;
	}

	private boolean build(ServerLevel level, BlockPos pos) {
		BlockState state = placer.stateAt(pos);
		if (!BuildMaterials.canBuild(state) || BuildMaterials.pass(state) != phase || level.getBlockState(pos) == state || pos.equals(getBlockPos())) {
			return false;
		}
		placer.placeBlockForPlayer(level, pos);
		return true;
	}

	private void finish(ServerLevel level, BoundingBox box) {
		placer.placeGates(level);
		StructureMap.get(level).add(new StructureMap.Placed(plan.id(), origin(), StructurePlan.rotation(facing), box, true, false, java.util.Optional.empty()));
		plan = null;
		level.removeBlock(getBlockPos(), false);
	}

	Component describe() {
		if (plan == null) {
			return Component.translatable("tooltip.ancientwarfare.structure.none");
		}
		int volume = plan.size().getX() * plan.size().getY() * plan.size().getZ();
		int percent = (int) (100L * index / volume);
		return phase == CLEARING
				? Component.translatable("message.ancientwarfare.structure.clearing", percent)
				: Component.translatable("message.ancientwarfare.structure.building", percent, phase + 1, BuildMaterials.PASSES);
	}

	ItemStack toItem() {
		ItemStack stack = new ItemStack(AWBlocks.STRUCTURE_BUILDER);
		if (plan != null) {
			stack.set(AWComponents.STRUCTURE_PLAN, plan);
			// The next place still has to be cleared, unless it is put back in this one.
			if (phase != CLEARING || index > 0) {
				stack.set(AWComponents.BUILD_PROGRESS, new StructurePlan.Progress(phase, index));
			}
		}
		return stack;
	}

	@Override
	public WorkType getWorkType() {
		return WorkType.CRAFTING;
	}

	@Override
	public boolean hasWork() {
		return plan != null && energy < MAX_ENERGY;
	}

	@Override
	public void addEnergy(double amount) {
		energy = Math.min(MAX_ENERGY, energy + amount);
		setChanged();
	}

	@Override
	public double getMaxTorque(Direction side) {
		return MAX_ENERGY;
	}

	@Override
	public double getTorqueStored(Direction side) {
		return energy;
	}

	@Override
	public double addTorque(Direction side, double amount) {
		double used = Math.min(Math.min(amount, getMaxTorqueInput(side)), MAX_ENERGY - energy);
		addEnergy(used);
		return used;
	}

	@Override
	public boolean canInputTorque(Direction side) {
		return true;
	}

	@Override
	public double getMaxTorqueInput(Direction side) {
		return ENERGY_PER_USE;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		plan = input.read("plan", StructurePlan.CODEC).orElse(null);
		facing = input.read("facing", Direction.CODEC).orElse(Direction.NORTH);
		phase = input.getIntOr("phase", CLEARING);
		index = input.getIntOr("index", 0);
		energy = input.getDoubleOr("energy", 0);
		placer = null;
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("plan", StructurePlan.CODEC, plan);
		output.store("facing", Direction.CODEC, facing);
		output.putInt("phase", phase);
		output.putInt("index", index);
		output.putDouble("energy", energy);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
