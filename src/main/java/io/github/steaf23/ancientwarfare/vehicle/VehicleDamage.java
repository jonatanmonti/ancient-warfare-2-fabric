package io.github.steaf23.ancientwarfare.vehicle;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public final class VehicleDamage {
	public static final ResourceKey<DamageType> MISSILE = key("vehicle_missile");
	public static final ResourceKey<DamageType> FLAME_MISSILE = key("vehicle_flame_missile");
	public static final ResourceKey<DamageType> EXPLOSIVE_MISSILE = key("vehicle_explosive_missile");
	public static final ResourceKey<DamageType> BATTERING_RAM = key("battering_ram");

	private VehicleDamage() {
	}

	private static ResourceKey<DamageType> key(String name) {
		return ResourceKey.create(Registries.DAMAGE_TYPE, AncientWarfare.id(name));
	}
}
