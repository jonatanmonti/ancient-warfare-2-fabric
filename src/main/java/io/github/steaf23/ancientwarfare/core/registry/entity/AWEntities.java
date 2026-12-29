package io.github.steaf23.ancientwarfare.core.registry.entity;

import io.github.steaf23.ancientwarfare.structure.gate.GateEntity;
import io.github.steaf23.ancientwarfare.structure.entity.SeatEntity;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.npc.entity.BaseNpc;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.vehicle.VehicleMissile;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class AWEntities {

	public static final EntityType<PlayerOwnedNpc> PLAYER_NPC = register("player_owned_npc",
			EntityType.Builder.of(PlayerOwnedNpc::new, MobCategory.CREATURE)
					.sized(0.6f, 1.8f));

	public static final EntityType<FactionNpc> FACTION_NPC = register("faction_npc",
			EntityType.Builder.of(FactionNpc::new, MobCategory.CREATURE));

	public static final EntityType<SeatEntity> SEAT = register("seat",
			EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC).sized(0.1f, 0.1f).noSummon().noSave().fireImmune());

	public static final EntityType<GateEntity> GATE = register("gate",
			EntityType.Builder.<GateEntity>of(GateEntity::new, MobCategory.MISC).sized(1, 1).fireImmune().clientTrackingRange(10));

	public static final EntityType<WarVehicle> VEHICLE = register("vehicle",
			EntityType.Builder.<WarVehicle>of(WarVehicle::new, MobCategory.MISC).sized(2, 2).clientTrackingRange(10).updateInterval(1));

	public static final EntityType<VehicleMissile> VEHICLE_MISSILE = register("vehicle_missile",
			EntityType.Builder.<VehicleMissile>of(VehicleMissile::new, MobCategory.MISC).sized(0.4f, 0.4f).noSummon().clientTrackingRange(10).updateInterval(20));

	public static final Identifier NPC_TYPE_COMBAT = AncientWarfare.id("combat");
	public static final Identifier NPC_SUBTYPE_SOLDIER = AncientWarfare.id("soldier");
	public static final Identifier NPC_SUBTYPE_COMMANDER = AncientWarfare.id("commander");
	public static final Identifier NPC_SUBTYPE_ARCHER = AncientWarfare.id("archer");
	public static final Identifier NPC_TYPE_WORKER = AncientWarfare.id("worker");
	public static final Identifier NPC_SUBTYPE_MINER = AncientWarfare.id("miner");
	public static final Identifier NPC_SUBTYPE_SPELLCASTER = AncientWarfare.id("spellcaster");

	public static void initialize() {
		FabricDefaultAttributeRegistry.register(PLAYER_NPC, BaseNpc.createNpcAttributes());
		FabricDefaultAttributeRegistry.register(FACTION_NPC, BaseNpc.createNpcAttributes());

		registerNpcs();
		registerFactions();
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		Identifier id = AncientWarfare.id(name);
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, id, builder.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
	}

	private static void registerNpcs() {

	}

	private static void registerFactions() {

	}

	public record NpcDeclaration(String itemModelVariant, boolean spawnBaseEntity, String entityName, String npcType) {

	}

}
