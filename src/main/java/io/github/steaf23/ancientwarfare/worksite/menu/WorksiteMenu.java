package io.github.steaf23.ancientwarfare.worksite.menu;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.MenuHelper;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedArea;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity.Section;
import io.github.steaf23.ancientwarfare.worksite.farm.PlotWorksiteBlockEntity;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * The inventories of every worksite with an area. The rest of the worksite is known to the client through its block entity.
 */
public class WorksiteMenu extends ExtendedContainerMenu {

	public static final String BOUNDS = "bounds";
	public static final String EXCLUDED = "excluded";
	/** Followed by the number of the side. */
	public static final int BUTTON_SIDE = 0;
	/** Followed by twice the number of the setting, plus one to make it higher. */
	public static final int BUTTON_SETTING = 10;

	public record Label(String section, int x, int y) {
	}

	private static final int LEFT = 8;
	private static final int LABEL_HEIGHT = 11;

	private final Container container;
	private final BoundedWorksiteBlockEntity site;
	private final DataSlot energy;
	private final List<Label> labels = new ArrayList<>();
	private final int inventoryY;

	// Client ctor
	public WorksiteMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, (BoundedWorksiteBlockEntity) playerInv.player.level().getBlockEntity(screenData.getPos()), true);
	}

	public WorksiteMenu(int containerId, Inventory playerInv, BoundedWorksiteBlockEntity site) {
		this(containerId, playerInv, site, false);
	}

	private WorksiteMenu(int containerId, Inventory playerInv, BoundedWorksiteBlockEntity site, boolean client) {
		super(AWContainerMenus.WORKSITE, containerId, playerInv);
		this.site = site;
		this.container = client ? new SimpleContainer(site.getContainerSize()) : site;
		int y = 20;
		int x = LEFT;
		for (Section section : site.sections()) {
			labels.add(new Label(section.name(), x, y));
			for (int i = 0; i < section.size(); i++) {
				addSlot(new Slot(container, section.start() + i, x + i % 9 * 18, y + LABEL_HEIGHT + i / 9 * 18, Slot.Section.CONTAINER) {
					@Override
					public boolean mayPlace(ItemStack stack) {
						return section.filter().test(stack);
					}
				});
			}
			// The big one takes a row of its own, the small ones are next to each other.
			if (section.size() >= 9) {
				y += LABEL_HEIGHT + (section.size() + 8) / 9 * 18 + 5;
			} else {
				x += 90;
			}
		}
		inventoryY = x > LEFT ? y + LABEL_HEIGHT + 18 + 5 : y;
		addStandardInventorySlots(playerInv, LEFT, inventoryY + LABEL_HEIGHT);
		energy = addDataSlot(client ? DataSlot.standalone() : new DataSlot() {
			@Override
			public int get() {
				return (int) site.getEnergy();
			}

			@Override
			public void set(int value) {
			}
		});
	}

	public BoundedWorksiteBlockEntity getSite() {
		return site;
	}

	public List<Label> getLabels() {
		return labels;
	}

	public int getInventoryY() {
		return inventoryY;
	}

	/** Without the buttons at the bottom. */
	public int getHeight() {
		return inventoryY + LABEL_HEIGHT + 76 + 5;
	}

	public int getEnergy() {
		return energy.get();
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (id >= BUTTON_SETTING) {
			int setting = id - BUTTON_SETTING;
			site.changeSetting(setting / 2, setting % 2 == 0 ? -1 : 1);
			return true;
		}
		if (id >= BUTTON_SIDE && id < BoundedWorksiteBlockEntity.MachineSide.values().length) {
			site.cycleSection(BoundedWorksiteBlockEntity.MachineSide.values()[id]);
			return true;
		}
		return false;
	}

	/** For every menu that lets players change the area of a worksite. */
	public static DataApplier<ExtendedContainerMenu, BoundedArea> boundsApplier(BoundedWorksiteBlockEntity site) {
		return new DataApplier<>((context, area) -> {
			if (context.receiver().stillValid(context.player())) {
				site.setBounds(area);
			}
		}, (_, _) -> {}, BoundedArea.STREAM_CODEC, BoundedArea.class);
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return switch (key) {
			case BOUNDS -> boundsApplier(site);
			case EXCLUDED -> new DataApplier<WorksiteMenu, BitSet>((context, excluded) -> {
				if (stillValid(context.player()) && site instanceof PlotWorksiteBlockEntity plot) {
					plot.setExcluded(excluded);
				}
			}, (_, _) -> {}, ByteBufCodecs.byteArray(PlotWorksiteBlockEntity.MAX_SIZE * PlotWorksiteBlockEntity.MAX_SIZE / 8).map(BitSet::valueOf, BitSet::toByteArray), BitSet.class);
			default -> null;
		};
	}

	@Override
	public @NotNull ItemStack quickMoveStack(Player player, int index) {
		return MenuHelper.quickMove(slots.get(index), index, container.getContainerSize(), slots.size(), this::moveItemStackTo, true);
	}

	@Override
	public boolean stillValid(Player player) {
		return site.stillValid(player);
	}
}
