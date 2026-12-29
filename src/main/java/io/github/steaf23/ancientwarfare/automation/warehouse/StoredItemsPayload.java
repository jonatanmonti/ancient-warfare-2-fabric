package io.github.steaf23.ancientwarfare.automation.warehouse;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Tells a player what changed in the storage or the warehouse that they are looking at.
 */
public record StoredItemsPayload(int containerId, int capacity, List<Entry> changed) implements CustomPacketPayload {

	/**
	 * @param id the number of this kind of item, for as long as the menu is open.
	 * @param count zero when there are none left.
	 */
	public record Entry(int id, ItemStack item, int count) {

		static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Entry::id,
				ItemStack.OPTIONAL_STREAM_CODEC, Entry::item,
				ByteBufCodecs.VAR_INT, Entry::count,
				Entry::new);
	}

	public static final Type<StoredItemsPayload> ID = new Type<>(AncientWarfare.id("stored_items"));

	private static final StreamCodec<RegistryFriendlyByteBuf, List<Entry>> ENTRIES_CODEC = Entry.CODEC.apply(ByteBufCodecs.list());

	public static final StreamCodec<RegistryFriendlyByteBuf, StoredItemsPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, StoredItemsPayload::containerId,
			ByteBufCodecs.VAR_INT, StoredItemsPayload::capacity,
			ENTRIES_CODEC, StoredItemsPayload::changed,
			StoredItemsPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}
}
