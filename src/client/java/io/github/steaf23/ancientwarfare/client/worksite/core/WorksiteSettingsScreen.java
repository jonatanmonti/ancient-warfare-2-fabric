package io.github.steaf23.ancientwarfare.client.worksite.core;

import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity.Setting;
import io.github.steaf23.ancientwarfare.worksite.menu.WorksiteMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The settings that only some worksites have.
 */
public class WorksiteSettingsScreen extends WorksiteSubScreen<WorksiteMenu> {

	private static final int ROW_HEIGHT = 16;

	public WorksiteSettingsScreen(Screen parent, WorksiteMenu menu) {
		super(parent, menu, Component.translatable("gui.ancientwarfare.worksite.settings"), 180, 22 + menu.getSite().getSettings().size() * ROW_HEIGHT + 24);
	}

	@Override
	protected void init() {
		super.init();
		List<Setting> settings = menu.getSite().getSettings();
		for (int i = 0; i < settings.size(); i++) {
			if (settings.get(i).isToggle()) {
				addButton(i, 1, 142, 30, "O");
			} else {
				addButton(i, 0, 112, 14, "-");
				addButton(i, 1, 158, 14, "+");
			}
		}
	}

	private void addButton(int setting, int direction, int x, int width, String text) {
		addRenderableWidget(Button.builder(Component.literal(text), _ -> clickMenuButton(WorksiteMenu.BUTTON_SETTING + setting * 2 + direction))
				.bounds(left + x, top + 20 + setting * ROW_HEIGHT, width, 14).build());
	}

	@Override
	public void drawBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
		super.drawBackground(graphics, mouseX, mouseY, deltaTicks);
		List<Setting> settings = menu.getSite().getSettings();
		for (int i = 0; i < settings.size(); i++) {
			Setting setting = settings.get(i);
			int y = top + 23 + i * ROW_HEIGHT;
			graphics.text(font, Component.translatable("gui.ancientwarfare.worksite.setting." + setting.name()), left + 8, y, WorksiteScreen.LABEL_COLOR, false);
			Component value = setting.isToggle() ? (setting.value() > 0 ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF) : Component.literal(Integer.toString(setting.value()));
			graphics.text(font, value, left + (setting.isToggle() ? 128 : 142) - font.width(value) / 2, y, WorksiteScreen.LABEL_COLOR, false);
		}
	}
}
