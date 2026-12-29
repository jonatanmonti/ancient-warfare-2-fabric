package io.github.steaf23.ancientwarfare.client.automation.mail;

import io.github.steaf23.ancientwarfare.automation.mail.MailboxMenu;
import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.client.worksite.core.WorksiteSidesScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class MailboxScreen extends ExtendedScreen<MailboxMenu> {

	private static final int LABEL_COLOR = 0xff404040;
	private static final int BUTTONS_Y = 203;

	private Button nameButton;
	private Button targetButton;
	private Button privateButton;

	public MailboxScreen(MailboxMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 239);
	}

	@Override
	protected void init() {
		super.init();
		nameButton = addNameButton(false, 7);
		targetButton = addNameButton(true, 89);
		addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.worksite.sides"), _ -> minecraft.setScreenAndShow(new WorksiteSidesScreen(this, menu, menu.getMailbox())))
				.bounds(leftPos + 7, topPos + BUTTONS_Y + 15, 80, 14).build());
		privateButton = addRenderableWidget(Button.builder(Component.empty(), _ -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MailboxMenu.BUTTON_PRIVATE))
				.bounds(leftPos + 89, topPos + BUTTONS_Y + 15, 80, 14).tooltip(Tooltip.create(Component.translatable("gui.ancientwarfare.mailbox.private.tooltip"))).build());
		containerTick();
	}

	private Button addNameButton(boolean target, int x) {
		return addRenderableWidget(Button.builder(Component.empty(), _ -> minecraft.setScreenAndShow(new MailboxNamesScreen(this, menu, target)))
				.bounds(leftPos + x, topPos + BUTTONS_Y, 80, 14).tooltip(Tooltip.create(getTitle(target))).build());
	}

	static Component getTitle(boolean target) {
		return Component.translatable("gui.ancientwarfare.mailbox." + (target ? "target" : "name"));
	}

	private Component getName(boolean target) {
		String name = menu.getMailbox().getName(target);
		return name.isEmpty() ? getTitle(target).copy().append("...") : Component.literal((target ? "\u2192 " : "") + name);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		nameButton.setMessage(getName(false));
		targetButton.setMessage(getName(true));
		privateButton.setMessage(Component.translatable("gui.ancientwarfare.mailbox." + (menu.getMailbox().isPrivate() ? "private" : "public")));
	}

	@Override
	public void updateFromHandler() {
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, title, 8, 6, LABEL_COLOR, false);
		graphics.text(font, Component.translatable("gui.ancientwarfare.worksite.section.received"), 8, 16, LABEL_COLOR, false);
		graphics.text(font, Component.translatable("gui.ancientwarfare.worksite.section.to_send"), 8, 64, LABEL_COLOR, false);
		graphics.text(font, playerInventoryTitle, 8, 112, LABEL_COLOR, false);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		ScreenHelper.extractMenuBackground(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
	}
}
