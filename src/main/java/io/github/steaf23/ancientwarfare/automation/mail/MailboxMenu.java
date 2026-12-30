package io.github.steaf23.ancientwarfare.automation.mail;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.MenuHelper;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity.MachineSide;
import io.github.steaf23.ancientwarfare.worksite.menu.WorksiteMenu;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.BiConsumer;

public class MailboxMenu extends ExtendedContainerMenu {

	public static final String NAME = "name";
	public static final String TARGET = "target";
	public static final String ADD = "add";
	public static final String DELETE = "delete";
	public static final int BUTTON_PRIVATE = 10;
	public static final int MAX_NAME_LENGTH = 32;

	private static final int SECTION_SIZE = MailboxBlockEntity.SECTION_SIZE;

	private final MailboxBlockEntity mailbox;
	private final Container container;
	private List<String> names = List.of();

	// Client ctor
	public MailboxMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, (MailboxBlockEntity) playerInv.player.level().getBlockEntity(screenData.getPos()), new SimpleContainer(2 * SECTION_SIZE));
	}

	public MailboxMenu(int containerId, Inventory playerInv, MailboxBlockEntity mailbox) {
		this(containerId, playerInv, mailbox, mailbox);
	}

	private MailboxMenu(int containerId, Inventory playerInv, MailboxBlockEntity mailbox, Container container) {
		super(AWContainerMenus.MAILBOX, containerId, playerInv);
		this.mailbox = mailbox;
		this.container = container;
		for (int i = 0; i < 2 * SECTION_SIZE; i++) {
			boolean received = i < SECTION_SIZE;
			int row = i % SECTION_SIZE / 9;
			addSlot(new Slot(container, i, 8 + i % 9 * 18, (received ? 26 : 74) + row * 18, Slot.Section.CONTAINER) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return !received;
				}
			});
		}
		addStandardInventorySlots(playerInv, 8, 122);
	}

	public MailboxBlockEntity getMailbox() {
		return mailbox;
	}

	public List<String> getNames() {
		return names;
	}

	public void setNames(List<String> names) {
		this.names = names;
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (getPlayer() instanceof ServerPlayer player) {
			List<String> current = MailData.get(player.level().getServer()).getNames(mailbox.getNamesOwner());
			if (!current.equals(names)) {
				names = current;
				ServerPlayNetworking.send(player, new MailboxNamesPayload(containerId, names));
			}
		}
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		int side = id - WorksiteMenu.BUTTON_SIDE;
		if (id == BUTTON_PRIVATE) {
			mailbox.togglePrivate();
			return true;
		} else if (side >= 0 && side < MachineSide.values().length) {
			mailbox.cycleSection(MachineSide.values()[side]);
			return true;
		}
		return false;
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return switch (key) {
			case NAME, TARGET -> onServer((mail, name) -> {
				if (name.isEmpty() || mail.hasName(mailbox.getNamesOwner(), name)) {
					mailbox.setName(key.equals(TARGET), name);
				}
			});
			case ADD -> onServer((mail, name) -> {
				if (!name.isBlank()) {
					mail.addName(mailbox.getNamesOwner(), name.strip());
				}
			});
			case DELETE -> onServer((mail, name) -> mail.removeName(mailbox.getNamesOwner(), name));
			default -> null;
		};
	}

	private DataApplier<MailboxMenu, String> onServer(BiConsumer<MailData, String> action) {
		return new DataApplier<>((context, name) -> {
			if (stillValid(context.player())) {
				action.accept(MailData.get(context.player().level().getServer()), name);
			}
		}, (_, _) -> {}, ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH), String.class);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		// Nothing goes to the received items.
		return MenuHelper.quickMove(slots.get(index), index, 2 * SECTION_SIZE, slots.size(), (stack, start, end, backwards) -> moveItemStackTo(stack, Math.max(start, SECTION_SIZE), end, backwards), false);
	}

	@Override
	public boolean stillValid(Player player) {
		return mailbox.stillValid(player);
	}
}
