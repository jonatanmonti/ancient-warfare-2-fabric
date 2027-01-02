package io.github.steaf23.ancientwarfare.npc.block.entity;

import io.github.steaf23.ancientwarfare.core.util.OwnedBlockEntity;
import org.jetbrains.annotations.Nullable;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.players.NameAndId;
import io.github.steaf23.ancientwarfare.core.util.Ownership;
import io.github.steaf23.ancientwarfare.core.AWConfig;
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

public class TownHallBlockEntity extends BaseContainerBlockEntity implements BlockEntityMenuProvider, OwnedBlockEntity {

	private NonNullList<ItemStack> stacks = NonNullList.withSize(27, ItemStack.EMPTY);

	public float keyRotationDegrees = 0;

	int counter = 0;

	public TownHallBlockEntity(BlockPos blockPos, BlockState blockState) {
		super(AWBlockEntities.TOWN_HALL, blockPos, blockState);

	}

	/** An npc that died, and what is needed to bring it back. */
	public record Death(Component name, Component type, Component message, BlockPos pos, boolean isResurrected, CompoundTag npc) {
		public static final Codec<Death> CODEC = RecordCodecBuilder.create(i -> i.group(
				ComponentSerialization.CODEC.optionalFieldOf("name", Component.empty()).forGetter(Death::name),
				ComponentSerialization.CODEC.optionalFieldOf("type", Component.empty()).forGetter(Death::type),
				ComponentSerialization.CODEC.fieldOf("message").forGetter(Death::message),
				BlockPos.CODEC.optionalFieldOf("pos", BlockPos.ZERO).forGetter(Death::pos),
				Codec.BOOL.optionalFieldOf("resurrected", false).forGetter(Death::isResurrected),
				CompoundTag.CODEC.fieldOf("npc").forGetter(Death::npc)
		).apply(i, Death::new));

		private Death resurrected() {
			return new Death(name, type, message, pos, true, new CompoundTag());
		}
	}

	private @Nullable NameAndId owner;
	private String name = "";
	private int range = AWConfig.townHallMaxRange;
	private boolean isAlarmActive;

	@Override
	public @Nullable NameAndId getOwner() {
		return owner;
	}

	@Override
	public void setOwner(NameAndId newOwner) {
		owner = newOwner;
		setChanged();
	}

	public void setOwner(Player player) {
		owner = Ownership.of(player);
		setChanged();
	}

	/** Those from before town halls had an owner are for everyone. */
	public boolean canUse(Player player) {
		return owner == null || Ownership.isFriend(owner, player);
	}

	public String getTownName() {
		return name;
	}

	public void setTownName(String name) {
		this.name = name.substring(0, Math.min(MAX_NAME_LENGTH, name.length()));
		setChanged();
	}

	/** How many blocks away the npcs can be that belong to it, and half of that above and below. */
	public int getRange() {
		return Math.min(range, AWConfig.townHallMaxRange);
	}

	public void setRange(int range) {
		this.range = Math.clamp(range, 1, AWConfig.townHallMaxRange);
		setChanged();
	}

	public boolean isAlarmActive() {
		return isAlarmActive;
	}

	public void setAlarmActive(boolean isAlarmActive) {
		if (this.isAlarmActive != isAlarmActive) {
			this.isAlarmActive = isAlarmActive;
			setChanged();
		}
	}

	public static final int MAX_NAME_LENGTH = 32;
	private static final int MAX_DEATHS = 50;
	private final List<Death> deaths = new ArrayList<>();

	public boolean hasDeaths() {
		return deaths.stream().anyMatch(death -> !death.isResurrected());
	}

	public List<Death> getDeaths() {
		return deaths;
	}

	public void addDeath(Death death) {
		if (deaths.size() >= MAX_DEATHS) {
			deaths.stream().filter(Death::isResurrected).findFirst().ifPresentOrElse(deaths::remove, deaths::removeFirst);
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
		for (int i = 0; i < deaths.size(); i++) {
			if (!deaths.get(i).isResurrected()) {
				if (!PlayerOwnedNpc.resurrect(level, deaths.get(i).npc(), priest)) {
					return false;
				}
				deaths.set(i, deaths.get(i).resurrected());
				setChanged();
				return true;
			}
		}
		return false;
	}

	public static void serverTick(Level level, BlockPos pos, BlockState blockState, TownHallBlockEntity townHall) {
		townHall.counter++;
		if (townHall.counter >= AWConfig.townHallTicks) {
			townHall.counter = 0;

			townHall.broadcastUpkeep();
		}
	}

	public static void clientTick(Level level, BlockPos pos, BlockState blockState, TownHallBlockEntity townHall) {
		townHall.keyRotationDegrees += 1.0f % 360f;
	}

	public void broadcastUpkeep() {
		for (PlayerOwnedNpc npc : level.getEntitiesOfClass(PlayerOwnedNpc.class, new AABB(getBlockPos()).inflate(getRange(), getRange() / 2.0, getRange()), npc -> npc.obeys(owner))) {
			npc.onTownHallNearby(getBlockPos());
		}
	}

	@Override
	public @NonNull BlockEntityScreenData getScreenOpeningData(@NonNull ServerPlayer player) {
		ScreenData data = new ScreenData();
		data.put("deaths", TownHallContainerMenu.encode(TownHallContainerMenu.DEATHS_CODEC, deaths.stream().map(TownHallContainerMenu.DeathNotice::of).toList()));
		data.put("name", TownHallContainerMenu.encode(ByteBufCodecs.STRING_UTF8, name));
		data.put("range", TownHallContainerMenu.encode(ByteBufCodecs.VAR_INT, getRange()));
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
		valueOutput.storeNullable("owner", NameAndId.CODEC, owner);
		valueOutput.putString("town_name", name);
		valueOutput.putInt("range", range);
		valueOutput.putBoolean("alarm", isAlarmActive);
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
		owner = valueInput.read("owner", NameAndId.CODEC).orElse(null);
		name = valueInput.getStringOr("town_name", "");
		range = valueInput.getIntOr("range", AWConfig.townHallMaxRange);
		isAlarmActive = valueInput.getBooleanOr("alarm", false);
	}

	@Override
	public int getContainerSize() {
		return 27;
	}
}
