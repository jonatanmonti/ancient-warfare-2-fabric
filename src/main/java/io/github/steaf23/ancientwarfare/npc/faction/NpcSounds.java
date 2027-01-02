package io.github.steaf23.ancientwarfare.npc.faction;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** What the npcs of a faction sound like. */
public record NpcSounds(SoundEvent hurt, SoundEvent death, @Nullable SoundEvent attack) {

	public static final Identifier NONE = AncientWarfare.id("none");
	private static final NpcSounds SILENT = new NpcSounds(SoundEvents.GENERIC_HURT, SoundEvents.GENERIC_DEATH, null);
	private static final Map<Identifier, NpcSounds> SETS = new HashMap<>();

	static {
		for (String name : new String[]{"human", "human_female", "zombie", "norska", "malice", "ent", "monster", "barbarian", "giant", "gnome", "gremlin", "lizardman",
				"brigand", "hobbit", "pirate", "ishtari_mummy", "ishtari_anubite", "ishtari_pharoah", "orc", "orc_uruk", "vampire", "vampire_bride", "vampire_boss",
				"kobold", "gargoyle", "owlbear", "klown", "coven_scarecrow", "coven_puppet", "coven_satyr", "coven_dryad", "coven_familiar", "coven_witch"}) {
			SETS.put(AncientWarfare.id(name), new NpcSounds(AWSounds.registerSound("npc." + name + ".hurt"), AWSounds.registerSound("npc." + name + ".death"), AWSounds.registerSound("npc." + name + ".attack")));
		}
	}

	/** Those of the set, or what all living things sound like when there is no such set. */
	public static NpcSounds get(@Nullable Identifier set) {
		return SETS.getOrDefault(set, SILENT);
	}

	public static NpcSounds get(String set) {
		return get(AncientWarfare.id(set));
	}

	public static void initialize() {
	}
}
