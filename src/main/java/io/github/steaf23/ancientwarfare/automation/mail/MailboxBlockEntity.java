package io.github.steaf23.ancientwarfare.automation.mail;

import io.github.steaf23.ancientwarfare.core.util.OwnedBlockEntity;
import net.minecraft.core.HolderGetter;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.util.SidedContainer;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity.MachineSide;
import io.github.steaf23.ancientwarfare.worksite.core.SidedSections;
import io.github.steaf23.ancientwarfare.worksite.core.WorksiteBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Sends items to the mailboxes with another name, also in other dimensions, and gets the items that were sent to its own name.
 */
public class MailboxBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, BlockEntityMenuProvider, OwnedBlockEntity, SidedSections {

	public static final int SECTION_SIZE = 18;
	private static final int RECEIVED = 0;
	private static final int TO_SEND = 1;
	private static final List<String> SECTIONS = List.of("received", "to_send");
	private static final int[] RECEIVED_SLOTS = IntStream.range(0, SECTION_SIZE).toArray();
	private static final int[] TO_SEND_SLOTS = IntStream.range(SECTION_SIZE, 2 * SECTION_SIZE).toArray();

	private NonNullList<ItemStack> stacks = NonNullList.withSize(2 * SECTION_SIZE, ItemStack.EMPTY);
	private final int[] sides = new int[MachineSide.values().length];
	private @Nullable UUID owner;
	private boolean isPrivate = false;
	/** Empty when nobody chose one. */
	private String name = "";
	private String target = "";

	public MailboxBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.MAILBOX, pos, state);
		Arrays.fill(sides, NO_SECTION);
		sides[MachineSide.TOP.ordinal()] = TO_SEND;
		sides[MachineSide.BOTTOM.ordinal()] = RECEIVED;
	}

	void serverTick(ServerLevel level) {
		if (name.isEmpty()) {
			return;
		}
		MailData mail = MailData.get(level.getServer());
		GlobalPos here = GlobalPos.of(level.dimension(), getBlockPos());
		// The same for all dimensions.
		long now = level.getServer().overworld().getGameTime();
		mail.receive(getNamesOwner(), name, here, now, this::store);
		if (!target.isEmpty()) {
			for (int slot : TO_SEND_SLOTS) {
				if (!getItem(slot).isEmpty()) {
					if (mail.send(getNamesOwner(), target, getItem(slot).copy(), here, now)) {
						setItem(slot, ItemStack.EMPTY);
					}
					break;
				}
			}
		}
	}

	private ItemStack store(ItemStack stack) {
		// The side only decides which slots are used, and players can't put things in these slots.
		return SidedContainer.insert(this, RECEIVED_SLOTS, stack);
	}

	public void setOwner(UUID owner) {
		this.owner = owner;
		setChanged();
	}

	/** Whose names this mailbox uses, null for the names of everyone. */
	public @Nullable UUID getNamesOwner() {
		return isPrivate ? owner : null;
	}

	public boolean isPrivate() {
		return isPrivate;
	}

	public void togglePrivate() {
		if (owner != null) {
			isPrivate = !isPrivate;
			name = "";
			target = "";
			sync();
		}
	}

	public String getName(boolean ofTarget) {
		return ofTarget ? target : name;
	}

	public void setName(boolean ofTarget, String chosen) {
		if (ofTarget) {
			target = chosen;
		} else {
			name = chosen;
		}
		sync();
	}

	private void sync() {
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	// ---- The sides ----

	@Override
	public Direction getFront() {
		return getBlockState().getValue(WorksiteBlock.FACING);
	}

	@Override
	public List<String> getSectionNames() {
		return SECTIONS;
	}

	@Override
	public int getSection(MachineSide side) {
		return sides[side.ordinal()];
	}

	@Override
	public void cycleSection(MachineSide side) {
		int next = sides[side.ordinal()] + 1;
		sides[side.ordinal()] = next >= SECTIONS.size() ? NO_SECTION : next;
		sync();
	}

	@Override
	public int[] getSlotsForFace(Direction side) {
		return switch (getSection(MachineSide.of(side, getFront()))) {
			case RECEIVED -> RECEIVED_SLOTS;
			case TO_SEND -> TO_SEND_SLOTS;
			default -> new int[0];
		};
	}

	@Override
	public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
		return slot >= SECTION_SIZE;
	}

	@Override
	public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
		return slot < SECTION_SIZE;
	}

	// ---- Everything else ----

	@Override
	public @NonNull BlockEntityScreenData getScreenOpeningData(@NonNull ServerPlayer player) {
		return new BlockEntityScreenData(this, new ScreenData());
	}

	@Override
	protected @NonNull AbstractContainerMenu createMenu(int containerId, @NonNull Inventory inventory) {
		return new MailboxMenu(containerId, inventory, this);
	}

	@Override
	protected @NonNull Component getDefaultName() {
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
	}

	@Override
	protected @NonNull NonNullList<ItemStack> getItems() {
		return stacks;
	}

	@Override
	protected void setItems(@NonNull NonNullList<ItemStack> items) {
		stacks = items;
	}

	@Override
	public int getContainerSize() {
		return stacks.size();
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = saveCustomOnly(registries);
		tag.remove(ContainerHelper.TAG_ITEMS);
		return tag;
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		stacks = NonNullList.withSize(2 * SECTION_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, stacks);
		owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
		isPrivate = input.getBooleanOr("private", false);
		name = input.getStringOr("name", "");
		target = input.getStringOr("target", "");
		input.getIntArray("side_sections").filter(saved -> saved.length == sides.length).ifPresent(saved -> {
			for (int i = 0; i < saved.length; i++) {
				sides[i] = Math.clamp(saved[i], NO_SECTION, SECTIONS.size() - 1);
			}
		});
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, stacks);
		output.storeNullable("owner", UUIDUtil.CODEC, owner);
		output.putBoolean("private", isPrivate);
		output.putString("name", name);
		output.putString("target", target);
		output.putIntArray("side_sections", sides);
	}
}
