package io.github.steaf23.ancientwarfare.client.structure.editor;

import net.minecraft.core.Holder;
import io.github.steaf23.ancientwarfare.client.core.gui.components.ActionList;
import io.github.steaf23.ancientwarfare.structure.block.sound.SoundSettings;
import io.github.steaf23.ancientwarfare.structure.editor.EditorPayloads;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Which sounds a block plays, and when. */
public class SoundBlockScreen extends EditorScreen {
	private static final int WIDTH = 312;
	private static final int HEIGHT = 228;
	private static final int COLUMN = 144;

	private final BlockPos pos;
	private final List<SoundSettings.Entry> sounds;
	private SoundSettings settings;
	private int selected = -1;
	private ActionList list;

	public SoundBlockScreen(BlockPos pos, SoundSettings settings) {
		super(text("sound_block"), WIDTH, HEIGHT);
		this.pos = pos;
		this.settings = settings;
		this.sounds = new ArrayList<>(settings.sounds());
	}

	@Override
	protected void build() {
		int x = left + 8;
		int y = top + 20;
		addRenderableWidget(CycleButton.<Boolean>builder(entry -> text(entry ? "sound_block.on_entry" : "sound_block.loop"), settings.onEntry()).withValues(true, false).displayOnlyValue()
				.create(x, y, COLUMN, 16, text("sound_block.mode"), (_, value) -> {
					settings = with(value, settings.once(), settings.inRange());
					rebuildWidgets();
				}));
		if (settings.onEntry()) {
			toggle(text("sound_block.once"), x, y + ROW, COLUMN, settings.once(), value -> settings = with(settings.onEntry(), value, settings.inRange()));
		} else {
			toggle(text("sound_block.in_range"), x, y + ROW, COLUMN, settings.inRange(), value -> settings = with(settings.onEntry(), settings.once(), value));
		}
		number(text("sound_block.player_range"), x, y + 2 * ROW, COLUMN, 28, settings.playerRange(), 1, 256, 1, value -> settings = with(settings.minDelay(), settings.maxDelay(), (int) value, settings.soundRange(), settings.repetitions()));
		number(text("sound_block.sound_range"), x, y + 3 * ROW, COLUMN, 28, settings.soundRange(), 16, 256, 1, value -> settings = with(settings.minDelay(), settings.maxDelay(), settings.playerRange(), (int) value, settings.repetitions()));
		number(text("sound_block.min_delay"), x, y + 4 * ROW, COLUMN, 28, settings.minDelay(), 0, 3600, 1, value -> settings = with((int) value, settings.maxDelay(), settings.playerRange(), settings.soundRange(), settings.repetitions()));
		number(text("sound_block.max_delay"), x, y + 5 * ROW, COLUMN, 28, settings.maxDelay(), 0, 3600, 1, value -> settings = with(settings.minDelay(), (int) value, settings.playerRange(), settings.soundRange(), settings.repetitions()));
		number(text("sound_block.repetitions"), x, y + 6 * ROW, COLUMN, 28, settings.repetitions(), 0, 999, 1, value -> settings = with(settings.minDelay(), settings.maxDelay(), settings.playerRange(), settings.soundRange(), (int) value));
		addRenderableWidget(CycleButton.<SoundSettings.Time>builder(time -> text("sound_block.time." + time.name().toLowerCase(Locale.ROOT)), settings.time()).withValues(SoundSettings.Time.values())
				.create(x, y + 7 * ROW, COLUMN, 16, text("sound_block.time"), (_, value) -> settings = with(settings.random(), value, settings.stopsWhenClaimed())));
		toggle(text("sound_block.random"), x, y + 8 * ROW, COLUMN, settings.random(), value -> settings = with(value, settings.time(), settings.stopsWhenClaimed()));
		toggle(text("sound_block.stops_when_claimed"), x, y + 9 * ROW, COLUMN, settings.stopsWhenClaimed(), value -> settings = with(settings.random(), settings.time(), value));

		int right = left + 8 + COLUMN + 8;
		list = addRenderableWidget(new ActionList(minecraft, right, y, COLUMN, 7 * ROW - 2, true));
		updateList();
		button(text("sound_block.add"), right, y + 7 * ROW, 48, () -> choose(sounds.size()));
		if (selected >= 0) {
			SoundSettings.Entry entry = sounds.get(selected);
			button(text("sound_block.change"), right + 50, y + 7 * ROW, 48, () -> choose(selected));
			button(text("sound_block.play"), right + 100, y + 7 * ROW, 48, () -> minecraft.getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvent.createVariableRangeEvent(entry.sound())), 1, entry.volume() / 100f)));
			number(text("sound_block.volume"), right, y + 8 * ROW, COLUMN, 28, entry.volume(), 0, 100, 5, value ->
					sounds.set(selected, new SoundSettings.Entry(entry.sound(), entry.length(), (int) value)));
			button(text("sound_block.up"), right, y + 9 * ROW, 48, () -> move(-1));
			button(text("sound_block.down"), right + 50, y + 9 * ROW, 48, () -> move(1));
			button(text("sound_block.remove"), right + 100, y + 9 * ROW, 48, () -> {
				sounds.remove(selected);
				selected = Math.min(selected, sounds.size() - 1);
				rebuildWidgets();
			});
		}
		button(CommonComponents.GUI_DONE, left + WIDTH / 2 - 92, top + HEIGHT - 23, 90, this::save);
		button(CommonComponents.GUI_CANCEL, left + WIDTH / 2 + 2, top + HEIGHT - 23, 90, this::onClose);
	}

	private void updateList() {
		List<ActionList.Line> lines = new ArrayList<>();
		for (int i = 0; i < sounds.size(); i++) {
			int index = i;
			lines.add(new ActionList.Line(Component.literal(sounds.get(i).sound().getPath()), i == selected ? 0xffffff55 : 0xffffffff, true, () -> {
				selected = index;
				rebuildWidgets();
			}));
		}
		list.setLines(lines);
	}

	private void move(int by) {
		int target = selected + by;
		if (target >= 0 && target < sounds.size()) {
			sounds.add(target, sounds.remove(selected));
			selected = target;
			rebuildWidgets();
		}
	}

	private void choose(int index) {
		minecraft.setScreenAndShow(new ChooseScreen(text("sound_block.choose"), this, minecraft.getSoundManager().getAvailableSounds(), id -> {
			SoundSettings.Entry entry = new SoundSettings.Entry(id, SoundLength.of(id), index < sounds.size() ? sounds.get(index).volume() : 100);
			if (index < sounds.size()) {
				sounds.set(index, entry);
			} else {
				sounds.add(entry);
			}
			selected = index;
		}));
	}

	private SoundSettings with(boolean onEntry, boolean once, boolean inRange) {
		return new SoundSettings(sounds, settings.minDelay(), settings.maxDelay(), settings.random(), onEntry, once, inRange, settings.playerRange(), settings.soundRange(), settings.repetitions(), settings.time(), settings.stopsWhenClaimed());
	}

	private SoundSettings with(int minDelay, int maxDelay, int playerRange, int soundRange, int repetitions) {
		return new SoundSettings(sounds, minDelay, maxDelay, settings.random(), settings.onEntry(), settings.once(), settings.inRange(), playerRange, soundRange, repetitions, settings.time(), settings.stopsWhenClaimed());
	}

	private SoundSettings with(boolean random, SoundSettings.Time time, boolean stopsWhenClaimed) {
		return new SoundSettings(sounds, settings.minDelay(), settings.maxDelay(), random, settings.onEntry(), settings.once(), settings.inRange(), settings.playerRange(), settings.soundRange(), settings.repetitions(), time, stopsWhenClaimed);
	}

	/** Public for the tests. */
	public void save() {
		ClientPlayNetworking.send(new EditorPayloads.SetSounds(pos, with(settings.onEntry(), settings.once(), settings.inRange())));
		onClose();
	}

	public void add(Identifier sound) {
		sounds.add(new SoundSettings.Entry(sound, SoundLength.of(sound), 100));
		selected = sounds.size() - 1;
		rebuildWidgets();
	}
}
