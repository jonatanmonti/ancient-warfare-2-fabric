package io.github.steaf23.ancientwarfare.npc.entity.ai;

import io.github.steaf23.ancientwarfare.core.util.OwnedBlockEntity;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.OrderProgress;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.npc.entity.NpcTask;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.work.Workable;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.order.WorkOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Works at the sites on its work order, or at the closest site that needs it when it has no order.
 */
public class WorkGoal extends NpcGoal<PlayerOwnedNpc> {

	private static final int SEARCH_TIME = 200;
	private static final int SEARCH_RANGE = 40;

	private WorkOrder order = WorkOrder.EMPTY;
	private final OrderProgress progress;
	private boolean isLoaded;
	private int searchDelay;
	private int ticksUntilWork = AWConfig.npcWorkTicks;
	private @Nullable BlockPos ownSite;

	public WorkGoal(PlayerOwnedNpc npc) {
		super(npc);
		progress = npc.orderProgress();
	}

	@Override
	public NpcTask getTask() {
		return NpcTask.WORK;
	}

	@Override
	public boolean canUse() {
		if (npc.upkeep().isHungry() || npc.shouldBeAtHome()) {
			return false;
		}
		updateOrder();
		if (!npc.getOrderStack().isEmpty()) {
			return currentPos() != null;
		}
		if (ownSite == null && --searchDelay <= 0) {
			searchDelay = reducedTickDelay(SEARCH_TIME);
			ownSite = findSite();
		}
		return ownSite != null;
	}

	private void updateOrder() {
		WorkOrder current = npc.getOrderStack().getOrDefault(AWComponents.WORK_ORDER, WorkOrder.EMPTY);
		if (!current.equals(order)) {
			if (isLoaded || progress.index >= current.entries().size()) {
				progress.index = 0;
				resetTimers();
			}
			order = current;
		}
		isLoaded = true;
		if (!npc.getOrderStack().isEmpty()) {
			ownSite = null;
		}
	}

	/** Where to work now. Skips the entries that are in another dimension. */
	private @Nullable BlockPos currentPos() {
		if (npc.getOrderStack().isEmpty()) {
			return ownSite;
		}
		for (int i = 0; i < order.entries().size(); i++) {
			WorkOrder.Entry entry = order.entries().get(progress.index);
			if (entry.pos().dimension().equals(npc.level().dimension())) {
				return entry.pos().pos();
			}
			progress.index = (progress.index + 1) % order.entries().size();
		}
		return null;
	}

	@Override
	public void start() {
		super.start();
		ticksUntilWork = AWConfig.npcWorkTicks;
	}

	private void resetTimers() {
		ticksUntilWork = AWConfig.npcWorkTicks;
		progress.ticks = 0;
	}

	@Override
	public void tick() {
		BlockPos pos = currentPos();
		if (pos == null) {
			return;
		}
		if (!isNear(pos, ACTION_RANGE)) {
			ticksUntilWork = AWConfig.npcWorkTicks;
			moveTo(pos);
			return;
		}
		stopMoving();
		npc.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);

		boolean timed = !npc.getOrderStack().isEmpty() && order.priority() == WorkOrder.Priority.TIMED;
		boolean canWork = canWorkAt(pos);
		progress.ticks++;
		if (canWork) {
			if (progress.ticks % 10 == 0) {
				npc.swingForAttack(InteractionHand.MAIN_HAND);
			}
			if (--ticksUntilWork <= 0) {
				ticksUntilWork = AWConfig.npcWorkTicks;
				npc.addExperience(AWConfig.npcXpPerWork);
				((Workable) npc.level().getBlockEntity(pos)).addEnergy(Workable.ENERGY_PER_USE * npc.getWorkEffectiveness());
			}
		}
		if (timed ? progress.ticks > order.entries().get(progress.index).time() : !canWork) {
			nextSite();
		}
	}

	private void nextSite() {
		resetTimers();
		if (npc.getOrderStack().isEmpty()) {
			ownSite = null;
			return;
		}
		List<WorkOrder.Entry> entries = order.entries();
		if (order.priority() == WorkOrder.Priority.SITE_NEED) {
			for (int i = 0; i < entries.size(); i++) {
				WorkOrder.Entry entry = entries.get(i);
				if (entry.pos().dimension().equals(npc.level().dimension()) && canWorkAt(entry.pos().pos())) {
					progress.index = i;
					return;
				}
			}
			progress.index = 0;
		} else {
			progress.index = (progress.index + 1) % entries.size();
		}
	}

	private boolean canWorkAt(BlockPos pos) {
		return npc.level().isLoaded(pos) && isUsable(npc.level().getBlockEntity(pos));
	}

	private boolean isUsable(@Nullable BlockEntity blockEntity) {
		return blockEntity instanceof Workable site && site.getWorkType() == npc.getWorkType() && site.hasWork();
	}

	/** Doesn't start on its own at the sites of someone else. An order can still send it there. */
	private boolean canUse(BlockEntity site) {
		return !(site instanceof OwnedBlockEntity owned) || npc.obeys(owned.getOwner());
	}

	private @Nullable BlockPos findSite() {
		BlockPos center = npc.blockPosition();
		BlockPos closest = null;
		for (int x = SectionPos.blockToSectionCoord(center.getX() - SEARCH_RANGE); x <= SectionPos.blockToSectionCoord(center.getX() + SEARCH_RANGE); x++) {
			for (int z = SectionPos.blockToSectionCoord(center.getZ() - SEARCH_RANGE); z <= SectionPos.blockToSectionCoord(center.getZ() + SEARCH_RANGE); z++) {
				if (!npc.level().hasChunk(x, z)) {
					continue;
				}
				LevelChunk chunk = npc.level().getChunk(x, z);
				for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
					BlockPos pos = blockEntity.getBlockPos();
					if (isUsable(blockEntity) && canUse(blockEntity) && Math.abs(pos.getX() - center.getX()) <= SEARCH_RANGE && Math.abs(pos.getZ() - center.getZ()) <= SEARCH_RANGE
							&& Math.abs(pos.getY() - center.getY()) <= SEARCH_RANGE / 2 && (closest == null || pos.distSqr(center) < closest.distSqr(center))) {
						closest = pos;
					}
				}
			}
		}
		return closest;
	}
}
