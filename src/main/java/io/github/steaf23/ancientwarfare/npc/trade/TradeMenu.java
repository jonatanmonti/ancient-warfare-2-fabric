package io.github.steaf23.ancientwarfare.npc.trade;

import net.minecraft.network.codec.ByteBufCodecs;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Shows the offers of a trader. The number of the button that is clicked is the number of the offer.
 */
public class TradeMenu extends AbstractContainerMenu {

	public static final int INVENTORY_X = 34;
	public static final int INVENTORY_Y = 150;

	/** @param setup the trader when the player can change what it sells, or -1 */
	public record OpeningData(List<TradeOffer> offers, int setup) {
		public static final StreamCodec<RegistryFriendlyByteBuf, OpeningData> CODEC = StreamCodec.composite(
				TradeOffersPayload.OFFERS_CODEC, OpeningData::offers,
				ByteBufCodecs.VAR_INT, OpeningData::setup,
				OpeningData::new);
	}

	private final Player player;
	private final @Nullable BaseNpc trader;
	/** What the client knows. */
	private List<TradeOffer> offers;
	private int setup = -1;

	// Client constructor
	public TradeMenu(int containerId, Inventory inventory, OpeningData data) {
		this(containerId, inventory, null, data.offers());
		setup = data.setup();
	}

	private TradeMenu(int containerId, Inventory inventory, @Nullable BaseNpc trader, List<TradeOffer> offers) {
		super(AWContainerMenus.TRADE, containerId);
		this.player = inventory.player;
		this.trader = trader;
		this.offers = offers;
		addStandardInventorySlots(inventory, INVENTORY_X, INVENTORY_Y);
	}

	public static void open(ServerPlayer player, BaseNpc trader) {
		List<TradeOffer> offers = trader.getOffers();
		player.openMenu(new ExtendedMenuProvider<OpeningData>() {
			@Override
			public OpeningData getScreenOpeningData(ServerPlayer player) {
				return new OpeningData(offers, player.isCreative() && trader instanceof FactionNpc ? trader.getId() : -1);
			}

			@Override
			public Component getDisplayName() {
				// Without a name of its own, it is called after its job.
				return trader.getNpcName().isEmpty() ? trader.item().getHoverName() : trader.getDisplayName();
			}

			@Override
			public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
				return new TradeMenu(containerId, inventory, trader, offers);
			}
		});
	}

	public @Nullable BaseNpc getTrader() {
		return trader;
	}

	public int getSetup() {
		return setup;
	}

	public List<TradeOffer> getOffers() {
		return offers;
	}

	public void setOffers(List<TradeOffer> offers) {
		this.offers = offers;
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (trader == null || id < 0 || id >= offers.size()) {
			return false;
		}
		List<TradeOffer> current = trader.getOffers();
		// The offer may have been replaced by another one after the player saw it.
		return id < current.size() && current.get(id).trade().equals(offers.get(id).trade()) && current.get(id).available() && trader.trade(player, id);
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (trader == null || !(player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		List<TradeOffer> current = trader.getOffers();
		if (!current.equals(offers)) {
			offers = current;
			ServerPlayNetworking.send(serverPlayer, new TradeOffersPayload(containerId, offers));
		}
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return trader == null || (trader.isAlive() && trader.canTradeWith(player) && player.distanceToSqr(trader) < 64);
	}
}
