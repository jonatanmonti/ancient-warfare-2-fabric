package io.github.steaf23.ancientwarfare.structure.item;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerSettings;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Changes the spawner in the hand of a player. */
public record SpawnerItemPayload(AdvancedSpawnerSettings settings) implements CustomPacketPayload {
	public static final Type<SpawnerItemPayload> ID = new Type<>(AncientWarfare.id("spawner_item"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SpawnerItemPayload> CODEC = AdvancedSpawnerSettings.STREAM_CODEC.<RegistryFriendlyByteBuf>cast().map(SpawnerItemPayload::new, SpawnerItemPayload::settings);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return ID;
	}

	/** The item whose settings can be changed, or an empty one. */
	public static ItemStack held(Player player) {
		return isSpawner(player.getMainHandItem()) ? player.getMainHandItem() : isSpawner(player.getOffhandItem()) ? player.getOffhandItem() : ItemStack.EMPTY;
	}

	private static boolean isSpawner(ItemStack stack) {
		return stack.getItem() instanceof AdvancedSpawnerItem || stack.getItem() instanceof SpawnerPlacerItem;
	}

	public void handle(Player player) {
		ItemStack stack = held(player);
		if (player.isCreative() && !stack.isEmpty()) {
			stack.set(AWComponents.SPAWNER_SETTINGS, settings);
		}
	}
}
