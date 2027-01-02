package io.github.steaf23.ancientwarfare.npc.trade;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.faction.FactionShop;
import io.github.steaf23.ancientwarfare.npc.faction.FactionTrade;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/** Players in creative mode can change what the trader of a faction sells, and keep the list for other traders. */
public class TradeSetup {
	private static final Logger LOGGER = LoggerFactory.getLogger(AncientWarfare.MOD_ID);
	/** In the folder of the world. */
	private static final String FOLDER = "aw_trade_lists";
	public static final int MAX_NAME = 40;
	private static final int REACH = 32;

	/** The lists that players made. */
	private static volatile Map<Identifier, List<FactionTrade>> saved = Map.of();

	public enum Action {
		OPEN, CHANGE, USE_LIST, SAVE_LIST, SAVE_FACTION_LIST
	}

	private static final StreamCodec<RegistryFriendlyByteBuf, List<FactionTrade>> TRADES_CODEC = ByteBufCodecs.fromCodecWithRegistries(FactionTrade.LIST_CODEC);

	/** @param name of the list, for the actions that need one */
	public record Edit(int trader, Action action, String name, List<FactionTrade> trades) implements CustomPacketPayload {
		public static final Type<Edit> ID = new Type<>(AncientWarfare.id("edit_trades"));
		private static final StreamCodec<RegistryFriendlyByteBuf, Edit> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Edit::trader,
				ByteBufCodecs.idMapper(i -> Action.values()[Math.floorMod(i, Action.values().length)], Action::ordinal), Edit::action,
				ByteBufCodecs.STRING_UTF8, Edit::name,
				TRADES_CODEC, Edit::trades,
				Edit::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/** Opens the screen, or changes what it shows. */
	public record Show(int trader, List<FactionTrade> trades, List<Identifier> lists) implements CustomPacketPayload {
		public static final Type<Show> ID = new Type<>(AncientWarfare.id("show_trades"));
		private static final StreamCodec<RegistryFriendlyByteBuf, Show> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Show::trader,
				TRADES_CODEC, Show::trades,
				Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), Show::lists,
				Show::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(Show.ID, Show.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Edit.ID, Edit.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Edit.ID, (payload, context) -> onEdit(context.player(), payload));
		ServerLifecycleEvents.SERVER_STARTED.register(TradeSetup::load);
	}

	public static Map<Identifier, List<FactionTrade>> savedLists() {
		return saved;
	}

	private static void onEdit(ServerPlayer player, Edit edit) {
		if (!player.isCreative() || !(player.level().getEntity(edit.trader()) instanceof FactionNpc trader) || !trader.isTrader() || player.distanceToSqr(trader) > REACH * REACH) {
			return;
		}
		switch (edit.action()) {
			case OPEN -> {
				player.closeContainer();
				show(player, trader);
			}
			case CHANGE -> trader.setShop(new FactionShop(edit.trades()));
			case USE_LIST -> {
				List<FactionTrade> list = AWResources.tradeLists().get(Identifier.tryParse(edit.name()));
				if (list != null) {
					trader.setShop(new FactionShop(list));
					show(player, trader);
				}
			}
			case SAVE_LIST, SAVE_FACTION_LIST -> {
				trader.setShop(new FactionShop(edit.trades()));
				String name = edit.name().toLowerCase(Locale.ROOT).trim().replaceAll("[^a-z0-9_-]", "_");
				if (name.isEmpty() || name.length() > MAX_NAME) {
					return;
				}
				if (edit.action() == Action.SAVE_FACTION_LIST) {
					name = trader.getFactionKey().identifier().getPath() + "/" + name;
				}
				save(player, AncientWarfare.id(name), edit.trades());
				show(player, trader);
			}
		}
	}

	private static void show(ServerPlayer player, FactionNpc trader) {
		ServerPlayNetworking.send(player, new Show(trader.getId(), trader.getShop().trades(), AWResources.tradeLists().keySet().stream().sorted().toList()));
	}

	private static Path folder(MinecraftServer server) {
		return server.getWorldPath(LevelResource.ROOT).resolve(FOLDER);
	}

	private static void save(ServerPlayer player, Identifier id, List<FactionTrade> trades) {
		MinecraftServer server = player.level().getServer();
		try {
			JsonElement json = FactionTrade.LIST_CODEC.encodeStart(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), trades).getOrThrow(IOException::new);
			Path file = folder(server).resolve(id.getPath() + ".json");
			Files.createDirectories(file.getParent());
			Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(json));
			Map<Identifier, List<FactionTrade>> changed = new TreeMap<>(saved);
			changed.put(id, List.copyOf(trades));
			saved = changed;
			player.sendSystemMessage(Component.translatable("message.ancientwarfare.trade_list.saved", id.getPath()));
		} catch (IOException e) {
			LOGGER.error("Could not save the trades {}", id, e);
			player.sendSystemMessage(Component.translatable("message.ancientwarfare.trade_list.not_saved", id.getPath()));
		}
	}

	private static void load(MinecraftServer server) {
		Map<Identifier, List<FactionTrade>> found = new TreeMap<>();
		Path folder = folder(server);
		if (Files.isDirectory(folder)) {
			try (Stream<Path> files = Files.walk(folder)) {
				for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
					String name = folder.relativize(file).toString().replace('\\', '/');
					try {
						Identifier id = AncientWarfare.id(name.substring(0, name.length() - ".json".length()));
						found.put(id, FactionTrade.LIST_CODEC.parse(server.registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(Files.readString(file))).getOrThrow());
					} catch (RuntimeException | IOException e) {
						LOGGER.error("Could not read the trades {}", file, e);
					}
				}
			} catch (IOException e) {
				LOGGER.error("Could not read the trades of this world", e);
			}
		}
		saved = found;
	}
}
