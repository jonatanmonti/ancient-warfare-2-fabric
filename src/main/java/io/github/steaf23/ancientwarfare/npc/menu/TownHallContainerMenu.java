package io.github.steaf23.ancientwarfare.npc.menu;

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
	public static final StreamCodec<ByteBuf, List<Component>> DEATHS_CODEC = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.apply(ByteBufCodecs.list());

	@SuppressWarnings("unchecked")
	private static final DataApplier<TownHallContainerMenu, List<Component>> DEATHS = new DataApplier<>(
			(context, deaths) -> {},
			(context, deaths) -> context.receiver().deaths = deaths,
			DEATHS_CODEC, (Class<List<Component>>) (Class<?>) List.class);

	private static final DataApplier<TownHallContainerMenu, Boolean> CLEAR_DEATHS = new DataApplier<>(
			(context, clear) -> {
				if (context.receiver().townHall instanceof TownHallBlockEntity townHall) {
					townHall.clearDeaths();
				}
			}, (context, clear) -> {},
			ByteBufCodecs.BOOL, Boolean.class);

	private final Container townHall;
	private List<Component> deaths = List.of();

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
	public List<Component> getDeaths() {
		return deaths;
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
			default -> null;
		};
	}

	@Override
	public boolean stillValid(Player player) {
		return townHall.stillValid(player);
	}
}
