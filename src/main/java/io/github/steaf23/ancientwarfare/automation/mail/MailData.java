package io.github.steaf23.ancientwarfare.automation.mail;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * The names of all mailboxes, and the items that are on their way to them.
 */
public class MailData extends SavedData {

	private static final int TICKS_PER_BLOCK = 10;
	private static final int TICKS_BETWEEN_DIMENSIONS = 100;

	/** An item that was sent, with the time and the place that it comes from. */
	private record Letter(ItemStack item, GlobalPos origin, long time) {

		private static final Codec<Letter> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ItemStack.CODEC.fieldOf("item").forGetter(Letter::item),
				GlobalPos.CODEC.fieldOf("origin").forGetter(Letter::origin),
				Codec.LONG.fieldOf("time").forGetter(Letter::time)
		).apply(instance, Letter::new));

		private boolean arrivedAt(GlobalPos target, long now) {
			double needed = origin.dimension() == target.dimension() ? Math.sqrt(origin.pos().distSqr(target.pos())) * TICKS_PER_BLOCK : TICKS_BETWEEN_DIMENSIONS;
			return now - time >= needed;
		}
	}

	/** @param owner empty when everyone can use this name. */
	private record Box(Optional<UUID> owner, String name, List<Letter> letters) {

		private static final Codec<Box> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(Box::owner),
				Codec.STRING.fieldOf("name").forGetter(Box::name),
				Letter.CODEC.listOf().<List<Letter>>xmap(ArrayList::new, List::copyOf).fieldOf("letters").forGetter(Box::letters)
		).apply(instance, Box::new));
	}

	private static final Codec<MailData> CODEC = Box.CODEC.listOf().xmap(MailData::new, data -> data.boxes.values().stream().flatMap(boxes -> boxes.values().stream()).toList());
	private static final SavedDataType<MailData> TYPE = new SavedDataType<>(AncientWarfare.id("mail"), MailData::new, CODEC, null);

	/** Sorted, because players see the names as a list. */
	private final Map<Optional<UUID>, Map<String, Box>> boxes = new java.util.HashMap<>();

	private MailData() {
	}

	private MailData(List<Box> saved) {
		for (Box box : saved) {
			boxes.computeIfAbsent(box.owner, _ -> new TreeMap<>()).put(box.name, box);
		}
	}

	public static MailData get(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	/** @param owner null for the names that everyone can use. */
	public List<String> getNames(@Nullable UUID owner) {
		return List.copyOf(boxes.getOrDefault(Optional.ofNullable(owner), Map.of()).keySet());
	}

	private @Nullable Box getBox(@Nullable UUID owner, String name) {
		return boxes.getOrDefault(Optional.ofNullable(owner), Map.of()).get(name);
	}

	public boolean hasName(@Nullable UUID owner, String name) {
		return getBox(owner, name) != null;
	}

	public void addName(@Nullable UUID owner, String name) {
		Optional<UUID> key = Optional.ofNullable(owner);
		if (boxes.computeIfAbsent(key, _ -> new TreeMap<>()).putIfAbsent(name, new Box(key, name, new ArrayList<>())) == null) {
			setDirty();
		}
	}

	/** Only does something when nothing is on its way to this name. */
	public void removeName(@Nullable UUID owner, String name) {
		Box box = getBox(owner, name);
		if (box != null && box.letters.isEmpty()) {
			boxes.get(box.owner).remove(name);
			setDirty();
		}
	}

	/** @return whether there is a mailbox with this name. */
	public boolean send(@Nullable UUID owner, String name, ItemStack item, GlobalPos origin, long now) {
		Box box = getBox(owner, name);
		if (box == null) {
			return false;
		}
		box.letters.add(new Letter(item, origin, now));
		setDirty();
		return true;
	}

	/**
	 * Hands over the first item that arrived.
	 *
	 * @param receiver puts the item away, and returns what doesn't fit.
	 */
	public void receive(@Nullable UUID owner, String name, GlobalPos target, long now, UnaryOperator<ItemStack> receiver) {
		Box box = getBox(owner, name);
		if (box == null) {
			return;
		}
		Iterator<Letter> letters = box.letters.iterator();
		for (int i = 0; letters.hasNext(); i++) {
			Letter letter = letters.next();
			if (letter.arrivedAt(target, now)) {
				ItemStack rest = receiver.apply(letter.item);
				if (rest.isEmpty()) {
					letters.remove();
					setDirty();
				} else if (rest.getCount() != letter.item.getCount()) {
					box.letters.set(i, new Letter(rest, letter.origin, letter.time));
					setDirty();
				}
				return;
			}
		}
	}
}
