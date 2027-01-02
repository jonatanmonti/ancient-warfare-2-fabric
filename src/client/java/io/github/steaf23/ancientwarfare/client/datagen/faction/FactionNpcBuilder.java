package io.github.steaf23.ancientwarfare.client.datagen.faction;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.npc.faction.FactionNpcData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public class FactionNpcBuilder {

	private final String faction;
	private final String npcType;
	private String displayName = "";
	private Set<Identifier> spells = Set.of();
	private @Nullable TypedEntityData<EntityType<?>> mount;

	private FactionNpcBuilder(String faction, String npcType) {
		this.faction = faction;
		this.npcType = npcType;
	}

	public static FactionNpcBuilder factionBuilder(String faction) {
		return new FactionNpcBuilder(faction, "");
	}

	private FactionNpcBuilder type(String type) {
		return new FactionNpcBuilder(faction, type);
	}

	public FactionNpcBuilder name(String displayName) {
		this.displayName = displayName;
		return this;
	}

	public String getName() {
		return displayName;
	}

	public FactionNpcBuilder spells(Set<Identifier> spells) {
		this.spells = spells;
		return this;
	}

	public FactionNpcBuilder simpleMount(EntityType<?> entity) {
		this.mount = TypedEntityData.of(entity, new CompoundTag());
		return this;
	}

	public FactionNpcBuilder horseMount() {
		CompoundTag tag = new CompoundTag();
		CompoundTag saddleSlot = new CompoundTag();
		CompoundTag saddle = new CompoundTag();
		saddle.putInt("count", 1);
		saddle.putString("id", BuiltInRegistries.ITEM.getKey(Items.SADDLE).toString());

		tag.put("equipment", saddleSlot);
		saddleSlot.put("saddle", saddle);

		this.mount = TypedEntityData.of(EntityTypes.HORSE, tag);
		return this;
	}

	/** Everything that is not in this class comes from the converted registry of the original. */
	public FactionNpcData build(JsonObject registry) {
		JsonObject json = registry.getAsJsonObject(autoId().toString()).deepCopy();
		json.addProperty("id", autoId().toString());
		json.addProperty("faction", AncientWarfare.id(faction).toString());
		json.addProperty("npc_type", AncientWarfare.id(npcType).toString());
		json.addProperty("enabled", true);
		json.add("spells", Identifier.CODEC.listOf().encodeStart(JsonOps.INSTANCE, spells.stream().sorted().toList()).getOrThrow());
		if (mount != null) {
			json.add("mount", TypedEntityData.codec(EntityType.CODEC).encodeStart(JsonOps.INSTANCE, mount).getOrThrow());
		}
		return FactionNpcData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
	}

	public Identifier autoId() {
		return AncientWarfare.id(faction + "/" + npcType);
	}

	public String getTranslationKey() {
		return "npc." + AncientWarfare.MOD_ID + "." + faction + "." + npcType;
	}

	public static FactionNpcBuilder buildCavalry(FactionNpcBuilder faction) {
		return faction.type("cavalry").horseMount();
	}

	public static FactionNpcBuilder buildSoldier(FactionNpcBuilder faction) {
		return faction.type("soldier");
	}

	public static FactionNpcBuilder buildEliteSoldier(FactionNpcBuilder faction) {
		return faction.type("elite_soldier");
	}

	public static FactionNpcBuilder buildArcher(FactionNpcBuilder faction) {
		return faction.type("archer");
	}

	public static FactionNpcBuilder buildMountedArcher(FactionNpcBuilder faction) {
		return faction.type("mounted_archer").horseMount();
	}

	public static FactionNpcBuilder buildEliteArcher(FactionNpcBuilder faction) {
		return faction.type("elite_archer");
	}

	public static FactionNpcBuilder buildLeader(FactionNpcBuilder faction) {
		return faction.type("leader");
	}

	public static FactionNpcBuilder buildEliteLeader(FactionNpcBuilder faction) {
		return faction.type("elite_leader");
	}

	public static FactionNpcBuilder buildSiegeEngineer(FactionNpcBuilder faction) {
		return faction.type("siege_engineer");
	}

	public static FactionNpcBuilder buildPriest(FactionNpcBuilder faction) {
		return faction.type("priest");
	}

	public static FactionNpcBuilder buildTrader(FactionNpcBuilder faction) {
		return faction.type("trader");
	}

	public static FactionNpcBuilder buildBard(FactionNpcBuilder faction) {
		return faction.type("bard");
	}

	public static FactionNpcBuilder buildMaleCivilian(FactionNpcBuilder faction) {
		return faction.type("male_civilian");
	}

	public static FactionNpcBuilder buildFemaleCivilian(FactionNpcBuilder faction) {
		return faction.type("female_civilian");
	}

	public static FactionNpcBuilder buildSpellcaster(FactionNpcBuilder faction, int variant) {
		return faction.type(variant > 0 ? "spell_caster_" + variant : "spell_caster").spells(Set.of(Identifier.parse("ebwizardry:magic_missile")));
	}
}
