package io.github.steaf23.ancientwarfare.npc.menu;

import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.netty.buffer.ByteBuf;
import io.github.steaf23.ancientwarfare.npc.block.entity.TownHallBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

public class TownHallContainerMenu extends ExtendedContainerMenu {
	/** What a player gets to know about an npc that died. */
	public record DeathNotice(Component name, Component type, Component message, BlockPos pos, boolean isResurrected) {
		private static final StreamCodec<ByteBuf, DeathNotice> CODEC = StreamCodec.composite(
				ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC, DeathNotice::name,
				ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC, DeathNotice::type,
				ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC, DeathNotice::message,
				BlockPos.STREAM_CODEC, DeathNotice::pos,
				ByteBufCodecs.BOOL, DeathNotice::isResurrected,
				DeathNotice::new);

		public static DeathNotice of(TownHallBlockEntity.Death death) {
			return new DeathNotice(death.name(), death.type(), death.message(), death.pos(), death.isResurrected());
		}
	}

	public static final StreamCodec<ByteBuf, List<DeathNotice>> DEATHS_CODEC = DeathNotice.CODEC.apply(ByteBufCodecs.list());

	@SuppressWarnings("unchecked")
	private static final DataApplier<TownHallContainerMenu, List<DeathNotice>> DEATHS = new DataApplier<>(
			(context, deaths) -> {},
			(context, deaths) -> context.receiver().deaths = deaths,
			DEATHS_CODEC, (Class<List<DeathNotice>>) (Class<?>) List.class);

	private static final DataApplier<TownHallContainerMenu, String> NAME = new DataApplier<>(
			(context, name) -> {
				if (context.receiver().townHall instanceof TownHallBlockEntity townHall) {
					townHall.setTownName(name);
				}
			}, (context, name) -> context.receiver().name = name,
			ByteBufCodecs.STRING_UTF8, String.class);

	private static final DataApplier<TownHallContainerMenu, Integer> RANGE = new DataApplier<>(
			(context, range) -> {
				if (context.receiver().townHall instanceof TownHallBlockEntity townHall) {
					townHall.setRange(range);
				}
			}, (context, range) -> context.receiver().range = range,
			ByteBufCodecs.VAR_INT, Integer.class);

	private static final DataApplier<TownHallContainerMenu, Boolean> CLEAR_DEATHS = new DataApplier<>(
			(context, clear) -> {
				if (context.receiver().townHall instanceof TownHallBlockEntity townHall) {
					townHall.clearDeaths();
				}
			}, (context, clear) -> {},
			ByteBufCodecs.BOOL, Boolean.class);

	private final Container townHall;
	private List<DeathNotice> deaths = List.of();
	private String name = "";
	private int range;

	public TownHallContainerMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, new SimpleContainer(27));
		applyOpeningData(screenData.getOpeningData());

	}

	// Server ctor
	public TownHallContainerMenu(int containerId, Inventory playerInv, Container townHall) {
		super(AWContainerMenus.TOWN_HALL, containerId, playerInv);
		this.townHall = townHall;

		int invStartX = 8;
		int invStartY = 18;
		for (int y = 0; y < 3; y++) {
			for (int x = 0; x < 9; x++) {
				addSlot(new Slot(townHall, y * 9 + x, invStartX + 18 * x, invStartY + 18 * y, Slot.Section.CONTAINER));
			}
		}

		addStandardInventorySlots(playerInv, 8, 84);
	}


	/** How the npcs died that a priest can bring back. */
	public List<DeathNotice> getDeaths() {
		return deaths;
	}

	public static <T> byte[] encode(StreamCodec<ByteBuf, T> codec, T value) {
		ByteBuf buf = Unpooled.buffer();
		codec.encode(buf, value);
		return ByteBufUtil.getBytes(buf);
	}

	public String getTownName() {
		return name;
	}

	public void setTownName(String name) {
		this.name = name;
		sendDataToServer("name", name);
	}

	public int getRange() {
		return range;
	}

	public void setRange(int range) {
		this.range = range;
		sendDataToServer("range", range);
	}

	public void clearDeaths() {
		deaths = List.of();
		sendDataToServer("clear_deaths", true);
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return switch (key) {
			case "deaths" -> DEATHS;
			case "clear_deaths" -> CLEAR_DEATHS;
			case "name" -> NAME;
			case "range" -> RANGE;
			default -> null;
		};
	}

	@Override
	public boolean stillValid(Player player) {
		return townHall.stillValid(player);
	}
}
