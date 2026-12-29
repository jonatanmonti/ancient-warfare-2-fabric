package io.github.steaf23.ancientwarfare.client.datagen;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.sounds.SoundEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWSounds;
import net.fabricmc.fabric.api.client.datagen.v1.builder.SoundTypeBuilder;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricSoundsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;

import java.util.concurrent.CompletableFuture;

public class AWSoundProvider extends FabricSoundsProvider {

	public AWSoundProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	protected void configure(HolderLookup.Provider registryLookup, SoundExporter exporter) {
		AWSounds.TUNES.forEach((tune, sound) -> exporter.add(sound, SoundTypeBuilder.of().sound(SoundTypeBuilder.RegistrationBuilder.ofFile(AncientWarfare.id("npc/bard/" + tune.getFile())).stream(true))));
		exporter.add(AWSounds.COIN_STACK_BREAK, SoundTypeBuilder.of().sound(SoundTypeBuilder.RegistrationBuilder.ofFile(AncientWarfare.id("block/coinstack_break")).volume(0.2f)));
		exporter.add(AWSounds.COIN_STACK_INTERACT, SoundTypeBuilder.of().sound(SoundTypeBuilder.RegistrationBuilder.ofFile(AncientWarfare.id("block/coinstack_interact"))));
		addBlockSound(exporter, AWSounds.COFFIN_OPENS, "coffin_opens");
		addBlockSound(exporter, AWSounds.STONE_COFFIN_OPENS, "stone_coffin");
		addBlockSound(exporter, AWSounds.SANDSTONE_SARCOPHAGUS_OPENS, "sandstone_sarcophagus");
		addBlockSound(exporter, AWSounds.PRISMARINE_COFFIN_OPENS, "prismarine_coffin");
		addBlockSound(exporter, AWSounds.DEMONIC_COFFIN_OPENS, "demonic_coffin", "demonic_coffin_2");
		addBlockSound(exporter, AWSounds.URN_BREAK, "urn_break");
		addBlockSound(exporter, AWSounds.IRON_GATE, "iron_gate");
		addBlockSound(exporter, AWSounds.IRON_GATE_BREAK, "iron_gate_break");
		addBlockSound(exporter, AWSounds.WOODEN_GATE, "wooden_gate");
		addBlockSound(exporter, AWSounds.WOODEN_GATE_BREAK, "wooden_gate_break_1", "wooden_gate_break_2");
		addBlockSound(exporter, AWSounds.PROTECTION_FLAG_CLAIM, "protection_flag_claim");
		addSound(exporter, AWSounds.BALLISTA_LAUNCH, "vehicle/", "ballista_launch_1", "ballista_launch_2");
		addSound(exporter, AWSounds.BALLISTA_RELOAD, "vehicle/", "ballista_reload");
		addSound(exporter, AWSounds.BALLISTA_BOLT_HIT_ENTITY, "vehicle/", "ballista_bolt_hit_entity");
		addSound(exporter, AWSounds.BALLISTA_BOLT_HIT_GROUND, "vehicle/", "ballista_bolt_hit_ground");
		addSound(exporter, AWSounds.BATTERING_RAM_LAUNCH, "vehicle/", "battering_ram_launch");
		addSound(exporter, AWSounds.BATTERING_RAM_HIT_IRON, "vehicle/", "battering_ram_hit_iron_1", "battering_ram_hit_iron_2");
		addSound(exporter, AWSounds.BATTERING_RAM_HIT_STONE, "vehicle/", "battering_ram_hit_stone_1", "battering_ram_hit_stone_2");
		addSound(exporter, AWSounds.BATTERING_RAM_HIT_WOOD, "vehicle/", "battering_ram_hit_wood_1", "battering_ram_hit_wood_2");
		addSound(exporter, AWSounds.CATAPULT_LAUNCH, "vehicle/", "catapult_launch_1", "catapult_launch_2", "catapult_launch_3");
		addSound(exporter, AWSounds.CATAPULT_RELOAD, "vehicle/", "catapult_reload");
		addSound(exporter, AWSounds.TREBUCHET_LAUNCH, "vehicle/", "trebuchet_launch_1", "trebuchet_launch_2");
		addSound(exporter, AWSounds.TREBUCHET_RELOAD, "vehicle/", "trebuchet_reload");
		addSound(exporter, AWSounds.GIANT_TREBUCHET_LAUNCH, "vehicle/", "giant_trebuchet_launch");
		addSound(exporter, AWSounds.VEHICLE_MOVING, "vehicle/", "vehicle_moving");
		addStructureSounds(exporter);
	}

	private static void addBlockSound(SoundExporter exporter, SoundEvent sound, String... files) {
		addSound(exporter, sound, "block/", files);
	}

	private static void addSound(SoundExporter exporter, SoundEvent sound, String folder, String... files) {
		SoundTypeBuilder builder = SoundTypeBuilder.of();
		for (String file : files) {
			builder.sound(SoundTypeBuilder.RegistrationBuilder.ofFile(AncientWarfare.id(folder + file)));
		}
		exporter.add(sound, builder);
	}

	/** The sound blocks play these by their name, so they are not registered. */
	private static void addStructureSounds(SoundExporter exporter) {
		Path folder = FabricLoader.getInstance().getModContainer(AncientWarfare.MOD_ID).flatMap(mod -> mod.findPath("assets/ancientwarfare/sounds/structure")).orElseThrow();
		try (Stream<Path> files = Files.list(folder)) {
			files.map(file -> file.getFileName().toString().replace(".ogg", "")).sorted().forEach(name ->
					exporter.add(SoundEvent.createVariableRangeEvent(AncientWarfare.id("structure." + name)),
							SoundTypeBuilder.of().sound(SoundTypeBuilder.RegistrationBuilder.ofFile(AncientWarfare.id("structure/" + name)).stream(true))));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public String getName() {
		return "Ancient Warfare Sounds";
	}
}
