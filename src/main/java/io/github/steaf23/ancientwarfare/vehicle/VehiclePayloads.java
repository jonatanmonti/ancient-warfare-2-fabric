package io.github.steaf23.ancientwarfare.vehicle;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;

/** What the driver does besides driving. Everything is for the vehicle that the player sits in. */
public final class VehiclePayloads {
	private VehiclePayloads() {
	}

	/** While the keys are held: 1 is up and to the right. */
	public record Aim(float up, float right) implements CustomPacketPayload {
		public static final Type<Aim> ID = new Type<>(AncientWarfare.id("vehicle_aim"));
		public static final StreamCodec<ByteBuf, Aim> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Aim::up, ByteBufCodecs.FLOAT, Aim::right, Aim::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public enum Action {
		TOGGLE_MOUSE_AIM, NEXT_AMMO, PREVIOUS_AMMO, LIST_AMMO;

		private static final StreamCodec<ByteBuf, Action> CODEC = ByteBufCodecs.idMapper(id -> values()[Math.floorMod(id, values().length)], Action::ordinal);
	}

	public record Act(Action action) implements CustomPacketPayload {
		public static final Type<Act> ID = new Type<>(AncientWarfare.id("vehicle_action"));
		public static final StreamCodec<ByteBuf, Act> CODEC = Action.CODEC.map(Act::new, Act::action);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public record SelectAmmo(int ammo) implements CustomPacketPayload {
		public static final Type<SelectAmmo> ID = new Type<>(AncientWarfare.id("vehicle_select_ammo"));
		public static final StreamCodec<ByteBuf, SelectAmmo> CODEC = ByteBufCodecs.VAR_INT.map(SelectAmmo::new, SelectAmmo::ammo);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/** How much there is of each kind of ammunition, to choose from. */
	public record AmmoList(Map<Integer, Integer> counts) implements CustomPacketPayload {
		public static final Type<AmmoList> ID = new Type<>(AncientWarfare.id("vehicle_ammo"));
		public static final StreamCodec<ByteBuf, AmmoList> CODEC = ByteBufCodecs.<ByteBuf, Integer, Integer, Map<Integer, Integer>>map(HashMap::new, ByteBufCodecs.VAR_INT, ByteBufCodecs.VAR_INT)
				.map(AmmoList::new, AmmoList::counts);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.serverboundPlay().register(Aim.ID, Aim.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Act.ID, Act.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SelectAmmo.ID, SelectAmmo.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(AmmoList.ID, AmmoList.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Aim.ID, (payload, context) -> {
			if (context.player().getVehicle() instanceof WarVehicle vehicle && Float.isFinite(payload.up) && Float.isFinite(payload.right)) {
				vehicle.aimManually(Math.clamp(payload.up, -1, 1), Math.clamp(payload.right, -1, 1));
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(Act.ID, (payload, context) -> {
			if (context.player().getVehicle() instanceof WarVehicle vehicle) {
				act(payload.action, vehicle, context.player());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(SelectAmmo.ID, (payload, context) -> {
			Ammo ammo = Ammo.byIndex(payload.ammo);
			if (context.player().getVehicle() instanceof WarVehicle vehicle && ammo != null) {
				vehicle.selectAmmo(ammo);
			}
		});
	}

	private static void act(Action action, WarVehicle vehicle, ServerPlayer player) {
		switch (action) {
			case TOGGLE_MOUSE_AIM -> vehicle.toggleMouseAim();
			case NEXT_AMMO -> vehicle.cycleAmmo(1);
			case PREVIOUS_AMMO -> vehicle.cycleAmmo(-1);
			case LIST_AMMO -> {
				Map<Integer, Integer> counts = new HashMap<>();
				for (Ammo ammo : Ammo.all()) {
					if (ammo.isFor(vehicle.vehicleType().weapon)) {
						counts.put(ammo.index(), vehicle.count(ammo));
					}
				}
				ServerPlayNetworking.send(player, new AmmoList(counts));
			}
		}
	}
}
