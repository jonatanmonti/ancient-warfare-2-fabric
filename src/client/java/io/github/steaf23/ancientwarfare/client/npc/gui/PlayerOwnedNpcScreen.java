package io.github.steaf23.ancientwarfare.client.npc.gui;

import net.minecraft.client.gui.components.CycleButton;
import io.github.steaf23.ancientwarfare.client.core.gui.ScreenHelper;
import io.github.steaf23.ancientwarfare.client.core.gui.ExtendedScreen;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.menu.NpcContainerMenu;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class PlayerOwnedNpcScreen extends ExtendedScreen<NpcContainerMenu> {

	public static final Identifier MENU = AncientWarfare.id("textures/gui/player_npc.png");
	public static final Identifier TOGGLE_FOLLOW_BUTTON = AncientWarfare.id("toggle_follow_button");
	public static final Identifier SET_HOME_BUTTON = AncientWarfare.id("set_home_button");
	public static final Identifier CLEAR_HOME_BUTTON = AncientWarfare.id("clear_home_button");
	public static final Identifier RECALL_BUTTON = AncientWarfare.id("recall_button");
	public static final Identifier SKIN_BUTTON = AncientWarfare.id("skin_button");
	public static final Identifier BUTTON_PRESSED = AncientWarfare.id("button_pressed");

	private static final String[] SLOTS = {"main_hand", "offhand", "helmet", "chest", "legs", "boots", "order", "upkeep_order"};

	EditBox nameField;
	List<Button> commandButtons = new ArrayList<>();

	private float entityYRot = 0.0f;

	public PlayerOwnedNpcScreen(NpcContainerMenu handler, Inventory inventory, Component titleUnused) {
		super(handler, inventory, Component.empty(), 181, 235);
		this.inventoryLabelY = 141;
		this.inventoryLabelX = 8;
	}

	@Override
	public void updateFromHandler() {
		if (!nameField.getValue().equals(menu.getNpcName()))
		{
			nameField.setValue(menu.getNpcName());
		}
	}

	@Override
	protected void init() {
		super.init();

		nameField = new EditBox(Minecraft.getInstance().font, leftPos + 93, topPos + 110, 88, 14, Component.empty());
		nameField.setBordered(false);
		nameField.setVisible(true);
		nameField.setResponder(menu::setNpcName);
		nameField.setValue(getMenu().getNpcName());
		nameField.setCanLoseFocus(true);
		addRenderableWidget(nameField);

		commandButtons.clear();

		addCommandButton(TOGGLE_FOLLOW_BUTTON,
				Component.translatable("gui.ancientwarfare.npc.follow"),
				(btn) -> toggleFollowPlayer());

		addCommandButton(SET_HOME_BUTTON,
				Component.translatable("gui.ancientwarfare.npc.set_home"),
				(btn) -> setHome());

		addCommandButton(CLEAR_HOME_BUTTON,
				Component.translatable("gui.ancientwarfare.npc.clear_home"),
				(btn) -> clearHome());

		if (menu.canRecall()) {
			addCommandButton(RECALL_BUTTON,
					Component.translatable("gui.ancientwarfare.npc.recall"),
					(btn) -> recall());
		}

		addCommandButton(SKIN_BUTTON,
				Component.translatable("gui.ancientwarfare.skin"),
				(btn) -> minecraft.setScreenAndShow(new SkinScreen(menu, this)));

		int y = topPos + 96;
		if (menu.getNpc() instanceof PlayerOwnedNpc npc && npc.isHoldingBow()) {
			addRenderableWidget(CycleButton.onOffBuilder(menu.standsGround())
					.withTooltip(_ -> Tooltip.create(Component.translatable("gui.ancientwarfare.npc.stands_ground.tooltip")))
					.create(leftPos + 192, y, 100, 16, Component.translatable("gui.ancientwarfare.npc.stands_ground"), (_, standsGround) -> menu.setStandsGround(standsGround)));
			y += 18;
		}
		if (minecraft.player.hasInfiniteMaterials()) {
			addRenderableWidget(Button.builder(Component.translatable("gui.ancientwarfare.npc.creative"), _ -> minecraft.setScreenAndShow(new CreativeNpcScreen(menu, this)))
					.bounds(leftPos + 192, y, 100, 16).build());
		}

		boolean isBard = switch (menu.getNpc()) {
			case PlayerOwnedNpc npc -> npc.getRole() == NpcRole.BARD;
			case FactionNpc npc -> npc.getFullNpcId() != null && npc.getFullNpcId().getPath().endsWith("/bard");
			default -> false;
		};
		if (isBard) {
			addRenderableWidget(Button.builder(Component.literal("\u266b"), _ -> minecraft.setScreenAndShow(new SongScreen(menu, this)))
					.bounds(leftPos + 192, topPos + 74, 18, 18)
					.tooltip(Tooltip.create(Component.translatable("gui.ancientwarfare.songs")))
					.build());
		}

	}

	protected void addCommandButton(Identifier texture, Component tooltip, Button.OnPress action) {

		SpriteIconButton button = SpriteIconButton.builder(tooltip, action, true)
				.size(16, 16)
				.sprite(new WidgetSprites(texture), 16, 16)
				.withTootip()
				.build();
		button.setPosition(leftPos + 8 + (commandButtons.size() * 19), topPos + 117);
		commandButtons.add(button);
		addRenderableWidget(button);
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, MENU, leftPos, topPos, 0, 0, 256, 256, 256, 256);

		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ScreenHelper.GUI_BACKGROUND, leftPos + NpcContainerMenu.UPKEEP_SLOT_X - 6, topPos + NpcContainerMenu.UPKEEP_SLOT_Y - 6, 28, 28);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ScreenHelper.SLOT, leftPos + NpcContainerMenu.UPKEEP_SLOT_X - 1, topPos + NpcContainerMenu.UPKEEP_SLOT_Y - 1, 18, 18);
		extractStatus(graphics);

		entityYRot += deltaTicks / 20.0f;

		NpcPortrait.extract(graphics, leftPos + 80, topPos + 103, 100, 64.0f, 1.1f, menu.getNpc());
	}

	/** What the npc is and how it feels, on the empty place next to its equipment. */
	private void extractStatus(GuiGraphicsExtractor graphics) {
		if (!(menu.getNpc() instanceof PlayerOwnedNpc npc)) {
			return;
		}
		int seconds = menu.getUpkeepSeconds();
		List<Component> lines = List.of(
				Component.translatable("npc.ancientwarfare." + npc.getJobName()),
				Component.translatable("gui.ancientwarfare.npc.level", menu.getJobLevel(), menu.getBaseLevel()),
				Component.translatable("gui.ancientwarfare.npc.health", Math.round(npc.getHealth()), Math.round(npc.getMaxHealth())),
				seconds == 0 ? Component.translatable("gui.ancientwarfare.npc.hungry") : Component.translatable("gui.ancientwarfare.npc.food", "%d:%02d".formatted(seconds / 60, seconds % 60)));
		for (int i = 0; i < lines.size(); i++) {
			graphics.text(font, lines.get(i), leftPos + 172, topPos + 14 + i * 12, 0xffffffff, true);
		}
	}

	/** What belongs in the empty slots. */
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		Slot hovered = hoveredSlot;
		if (hovered != null && !hovered.hasItem() && hovered.index < SLOTS.length && menu.getCarried().isEmpty()) {
			graphics.setTooltipForNextFrame(Component.translatable("gui.ancientwarfare.npc.slot." + SLOTS[hovered.index]), mouseX, mouseY);
		}
	}

	public void toggleFollowPlayer() {
		menu.setFollowingPlayer(!((PlayerOwnedNpc) menu.getNpc()).isFollowingPlayer());
	}

	public void setHome() {
		menu.setHome();
	}

	public void clearHome() {
		menu.clearHome();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!nameField.isFocused()) {
			return super.keyPressed(event);
		}

		if (Minecraft.getInstance().options.keyInventory.matches(event)) {
			return false;
		}

		return super.keyPressed(event);
	}

	public void recall() {
		menu.recall();
	}
}
