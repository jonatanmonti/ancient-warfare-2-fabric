package io.github.steaf23.ancientwarfare.npc.block.entity;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityMenuProvider;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.menu.TownHallContainerMenu;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.github.steaf23.ancientwarfare.core.menu.ScreenData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class TownHallBlockEntity extends BaseContainerBlockEntity implements BlockEntityMenuProvider {

	private NonNullList<ItemStack> stacks = NonNullList.withSize(27, ItemStack.EMPTY);

	public float keyRotationDegrees = 0;

	int counter = 0;

	public TownHallBlockEntity(BlockPos blockPos, BlockState blockState) {
		super(AWBlockEntities.TOWN_HALL, blockPos, blockState);

	}

	/** An npc that died, and what is needed to bring it back. */
	public record Death(Component message, CompoundTag npc) {
		public static final Codec<Death> CODEC = RecordCodecBuilder.create(i -> i.group(
				ComponentSerialization.CODEC.fieldOf("message").forGetter(Death::message),
				CompoundTag.CODEC.fieldOf("npc").forGetter(Death::npc)
		).apply(i, Death::new));
	}

	private static final int MAX_DEATHS = 50;
	private final List<Death> deaths = new ArrayList<>();

	public boolean hasDeaths() {
		return !deaths.isEmpty();
	}

	public void addDeath(Death death) {
		if (deaths.size() >= MAX_DEATHS) {
			deaths.removeFirst();
		}
		deaths.add(death);
		setChanged();
	}

	public void clearDeaths() {
		deaths.clear();
		setChanged();
	}

	/** Brings the npc back that died first. */
	public boolean resurrectNext(ServerLevel level, PlayerOwnedNpc priest) {
		if (deaths.isEmpty() || !PlayerOwnedNpc.resurrect(level, deaths.getFirst().npc(), priest)) {
			return false;
		}
		deaths.removeFirst();
		setChanged();
		return true;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState blockState, TownHallBlockEntity townHall) {
		townHall.counter++;
		if (townHall.counter >= AncientWarfare.ONE_SECOND * 3) {
			townHall.counter = 0;

			townHall.broadcastUpkeep();
		}
	}

	public static void clientTick(Level level, BlockPos pos, BlockState blockState, TownHallBlockEntity townHall) {
		townHall.keyRotationDegrees += 1.0f % 360f;
	}

	public void broadcastUpkeep() {
		for (PlayerOwnedNpc npc : level.getEntitiesOfClass(PlayerOwnedNpc.class, AABB.ofSize(Vec3.atCenterOf(getBlockPos()), 30.0, 30.0, 30.0))) {
			npc.onTownHallNearby(getBlockPos());
		}
	}

	@Override
	public @NonNull BlockEntityScreenData getScreenOpeningData(@NonNull ServerPlayer player) {
		ScreenData data = new ScreenData();
		ByteBuf buf = Unpooled.buffer();
		TownHallContainerMenu.DEATHS_CODEC.encode(buf, deaths.stream().map(Death::message).toList());
		data.put("deaths", buf.array());
		return new BlockEntityScreenData(this, data);
	}

	@Override
	protected @NotNull AbstractContainerMenu createMenu(int containerId, @NonNull Inventory inventory) {
		return new TownHallContainerMenu(containerId, inventory, this);
	}

	@Override
	public @NotNull NonNullList<ItemStack> getItems() {
		return stacks;
	}

	@Override
	protected void setItems(@NonNull NonNullList<ItemStack> nonNullList) {
		stacks = nonNullList;
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput valueOutput) {
		super.saveAdditional(valueOutput);

		ContainerHelper.saveAllItems(valueOutput, stacks);
		valueOutput.store("deaths", Death.CODEC.listOf(), deaths);
	}

	@Override
	protected @NotNull Component getDefaultName() {
		return Component.translatable(getBlockState().getBlock().getDescriptionId());
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput valueInput) {
		super.loadAdditional(valueInput);

		ContainerHelper.loadAllItems(valueInput, stacks);
		deaths.clear();
		deaths.addAll(valueInput.read("deaths", Death.CODEC.listOf()).orElse(List.of()));
	}

	@Override
	public int getContainerSize() {
		return 27;
	}
}
