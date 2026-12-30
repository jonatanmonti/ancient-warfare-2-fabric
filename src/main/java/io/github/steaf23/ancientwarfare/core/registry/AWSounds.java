package io.github.steaf23.ancientwarfare.core.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.npc.bard.Tune;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.sounds.BlockSoundSet;

public class AWSounds {

	public static final SoundEvent COIN_STACK_INTERACT = registerSound("coin_stack_interact");
	public static final SoundEvent COIN_STACK_BREAK = registerSound("coin_stack_break");

	public static final SoundEvent COFFIN_OPENS = registerSound("coffin_opens");
	public static final SoundEvent STONE_COFFIN_OPENS = registerSound("stone_coffin_opens");
	public static final SoundEvent SANDSTONE_SARCOPHAGUS_OPENS = registerSound("sandstone_sarcophagus_opens");
	public static final SoundEvent PRISMARINE_COFFIN_OPENS = registerSound("prismarine_coffin_opens");
	public static final SoundEvent DEMONIC_COFFIN_OPENS = registerSound("demonic_coffin_opens");
	public static final SoundEvent URN_BREAK = registerSound("urn_break");
	public static final SoundEvent IRON_GATE = registerSound("iron_gate");
	public static final SoundEvent IRON_GATE_BREAK = registerSound("iron_gate_break");
	public static final SoundEvent WOODEN_GATE = registerSound("wooden_gate");
	public static final SoundEvent WOODEN_GATE_BREAK = registerSound("wooden_gate_break");
	public static final SoundEvent PROTECTION_FLAG_CLAIM = registerSound("protection_flag_claim");

	public static final SoundEvent BALLISTA_LAUNCH = registerSound("ballista_launch");
	public static final SoundEvent BALLISTA_RELOAD = registerSound("ballista_reload");
	public static final SoundEvent BALLISTA_BOLT_HIT_ENTITY = registerSound("ballista_bolt_hit_entity");
	public static final SoundEvent BALLISTA_BOLT_HIT_GROUND = registerSound("ballista_bolt_hit_ground");
	public static final SoundEvent BATTERING_RAM_LAUNCH = registerSound("battering_ram_launch");
	public static final SoundEvent BATTERING_RAM_HIT_IRON = registerSound("battering_ram_hit_iron");
	public static final SoundEvent BATTERING_RAM_HIT_STONE = registerSound("battering_ram_hit_stone");
	public static final SoundEvent BATTERING_RAM_HIT_WOOD = registerSound("battering_ram_hit_wood");
	public static final SoundEvent CATAPULT_LAUNCH = registerSound("catapult_launch");
	public static final SoundEvent CATAPULT_RELOAD = registerSound("catapult_reload");
	public static final SoundEvent TREBUCHET_LAUNCH = registerSound("trebuchet_launch");
	public static final SoundEvent TREBUCHET_RELOAD = registerSound("trebuchet_reload");
	public static final SoundEvent GIANT_TREBUCHET_LAUNCH = registerSound("giant_trebuchet_launch");
	public static final SoundEvent VEHICLE_MOVING = registerSound("vehicle_moving");

	public static final Map<Tune, SoundEvent> TUNES = Arrays.stream(Tune.values()).collect(Collectors.toMap(tune -> tune, tune -> registerSound("bard." + tune.getSerializedName())));

	/** What these are made of is in data/ancientwarfare/block_sound_set. */
	public static final ResourceKey<BlockSoundSet> COIN_STACK_BLOCK = ResourceKey.create(Registries.BLOCK_SOUND_SET, AncientWarfare.id("coin_stack"));
	public static final ResourceKey<BlockSoundSet> URN = ResourceKey.create(Registries.BLOCK_SOUND_SET, AncientWarfare.id("urn"));

	private static SoundEvent registerSound(String id) {
		Identifier identifier = AncientWarfare.id(id);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, identifier, SoundEvent.createVariableRangeEvent(identifier));
	}

	public static void initialize() {
	}
}
