package io.github.steaf23.ancientwarfare.vehicle;

import io.github.steaf23.ancientwarfare.core.item.DescribedItem;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.util.Ownership;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** The vehicles as items, and what they are made of and use. */
public final class VehicleItems {
	private static final List<String> MATERIAL_NAMES = List.of(
			"rough_wood", "treated_wood", "ironshod_wood", "iron_core_wood", "rough_iron", "fine_iron", "tempered_iron", "minor_alloy", "major_alloy",
			"torsion_unit", "counter_weight_unit", "powder_case", "equipment_bay", "mobility_unit", "turret_components");
	private static final List<String> AMMO_MATERIAL_NAMES = List.of(
			"flame_charge", "explosive_charge", "rocket_charge", "cluster_charge", "napalm_charge", "clay_casing", "iron_casing");

	/** The materials of each level. Wooden vehicles don't have a fifth one. */
	private static final List<String> WOOD = List.of("rough_wood", "treated_wood", "ironshod_wood", "iron_core_wood", "iron_core_wood");
	private static final List<String> IRON = List.of("rough_iron", "fine_iron", "tempered_iron", "minor_alloy", "major_alloy");

	public static final Map<String, Item> MATERIALS = new LinkedHashMap<>();
	public static final Map<VehicleUpgrade, UpgradeItem> UPGRADES = new EnumMap<>(VehicleUpgrade.class);
	public static final Map<VehicleArmor, ArmorItem> ARMOR = new EnumMap<>(VehicleArmor.class);
	public static final Map<Ammo, AmmoItem> AMMO = new LinkedHashMap<>();
	public static final Map<VehicleType, List<VehicleItem>> VEHICLES = new EnumMap<>(VehicleType.class);

	static {
		for (VehicleType type : VehicleType.ALL) {
			List<VehicleItem> levels = new ArrayList<>();
			for (int i = 0; i < VehicleLevel.COUNT; i++) {
				int level = i;
				levels.add(AWItems.registerItem(type.getSerializedName() + "_" + level, properties -> new VehicleItem(type, level, properties), new Item.Properties().stacksTo(1)));
			}
			VEHICLES.put(type, List.copyOf(levels));
		}
		for (Ammo ammo : Ammo.all()) {
			if (ammo.hasItem()) {
				AMMO.put(ammo, AWItems.registerItem(ammo.name(), properties -> new AmmoItem(ammo, properties), new Item.Properties()));
			}
		}
		for (VehicleArmor armor : VehicleArmor.ALL) {
			ARMOR.put(armor, AWItems.registerItem(armor.itemName(), properties -> new ArmorItem(armor, properties), new Item.Properties().stacksTo(1)));
		}
		for (VehicleUpgrade upgrade : VehicleUpgrade.ALL) {
			UPGRADES.put(upgrade, AWItems.registerItem(upgrade.itemName(), properties -> new UpgradeItem(upgrade, properties), new Item.Properties().stacksTo(1)));
		}
		for (String name : MATERIAL_NAMES) {
			MATERIALS.put(name, AWItems.registerItem(name, properties -> new DescribedItem(properties, "tooltip.ancientwarfare.vehicle.component"), new Item.Properties()));
		}
		for (String name : AMMO_MATERIAL_NAMES) {
			MATERIALS.put(name, AWItems.registerItem(name, properties -> new DescribedItem(properties, "tooltip.ancientwarfare.vehicle.ammo_material"), new Item.Properties()));
		}
	}

	private VehicleItems() {
	}

	public static void initialize() {
	}

	public static VehicleItem get(VehicleType type, int level) {
		return VEHICLES.get(type).get(level);
	}

	public static Item material(VehicleType type, int level) {
		return MATERIALS.get((type.isIron() ? IRON : WOOD).get(level));
	}

	/** All of them that only need a flat picture. */
	public static Stream<Item> all() {
		return Stream.of(VEHICLES.values().stream().flatMap(List::stream), AMMO.values().stream(), ARMOR.values().stream(), UPGRADES.values().stream(), MATERIALS.values().stream())
				.flatMap(items -> items.map(Item.class::cast));
	}

	private static MutableComponent tooltip(String name, Object... arguments) {
		return Component.translatable("tooltip.ancientwarfare.vehicle." + name, arguments).withStyle(ChatFormatting.GRAY);
	}

	/** Puts a vehicle in the world. */
	public static class VehicleItem extends Item {
		public final VehicleType type;
		public final int level;

		private VehicleItem(VehicleType type, int level, Properties properties) {
			super(properties);
			this.type = type;
			this.level = level;
		}

		@Override
		public InteractionResult use(Level world, Player player, InteractionHand hand) {
			BlockHitResult hit = getPlayerPOVHitResult(world, player, ClipContext.Fluid.ANY);
			if (hit.getType() != HitResult.Type.BLOCK || !world.mayInteract(player, hit.getBlockPos())) {
				return InteractionResult.PASS;
			}
			Vec3 pos = hit.getLocation();
			Direction side = hit.getDirection();
			if (side.getAxis().isHorizontal()) {
				pos = pos.add(side.getUnitVec3().scale(type.width / 2));
			}
			WarVehicle vehicle = WarVehicle.create(world, type, level);
			vehicle.snapTo(pos.x, pos.y, pos.z, player.getYRot(), 0);
			if (!world.noCollision(vehicle, vehicle.getBoundingBox().deflate(0.05).move(0, 0.05, 0))) {
				if (!world.isClientSide()) {
					player.sendOverlayMessage(Component.translatable("message.ancientwarfare.vehicle.no_room"));
				}
				return InteractionResult.FAIL;
			}
			if (world instanceof ServerLevel serverLevel) {
				ItemStack stack = player.getItemInHand(hand);
				Float health = stack.get(AWComponents.VEHICLE_HEALTH);
				if (health != null) {
					vehicle.setHealth(health);
				}
				vehicle.setOwner(Ownership.of(player));
				if (!player.hasInfiniteMaterials()) {
					if (AWConfig.vehicleSetupTime) {
						vehicle.startSetup();
					}
				}
				serverLevel.addFreshEntity(vehicle);
				stack.consume(1, player);
				player.awardStat(Stats.ITEM_USED.get(this));
			}
			return InteractionResult.SUCCESS;
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
			float maxHealth = type.health * VehicleLevel.health(level);
			Float health = stack.get(AWComponents.VEHICLE_HEALTH);
			lines.accept(tooltip("material", new ItemStack(VehicleItems.material(type, level)).getHoverName(), level + 1));
			lines.accept(tooltip("health", Math.round(health == null ? maxHealth : health), Math.round(maxHealth)));
			for (String line : description()) {
				lines.accept(tooltip(line));
			}
		}

		private List<String> description() {
			List<String> lines = new ArrayList<>();
			lines.add(switch (type.weapon) {
				case CATAPULT, BALLISTA -> "torsion";
				case CANNON, HWACHA -> "gunpowder";
				case TREBUCHET -> "weight";
				case RAM -> "ram";
				case NONE -> "no_weapon";
			});
			lines.add(type.floats ? "boat" : type.canDrive() ? "mobile" : "fixed");
			if (type.weapon.usesAmmo()) {
				lines.add(!type.canAimTurret() ? "no_turret" : type.turretRotation < 180 ? "small_turret" : "full_turret");
			}
			if (type.weapon == VehicleType.Weapon.HWACHA) {
				lines.add("barrage");
			}
			if (type.storageSlots > 0) {
				lines.add("storage");
			}
			if (type == VehicleType.TREBUCHET_GIANT) {
				lines.add("large");
			}
			return lines;
		}
	}

	public static class AmmoItem extends Item {
		public final Ammo ammo;

		private AmmoItem(Ammo ammo, Properties properties) {
			super(properties);
			this.ammo = ammo;
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
			ammo.description().ifPresent(line -> lines.accept(line.withStyle(ChatFormatting.GRAY)));
			lines.accept(tooltip("ammo_weight", ammo.weight));
			lines.accept(tooltip("ammo_damage", Math.round(ammo.projectile().damage)));
			lines.accept(tooltip(ammo.isFor(VehicleType.Weapon.CATAPULT) ? "for_catapult" : ammo.isFor(VehicleType.Weapon.BALLISTA) ? "for_ballista" : ammo.isFor(VehicleType.Weapon.CANNON) ? "for_cannon" : "for_hwacha"));
		}
	}

	public static class ArmorItem extends Item {
		public final VehicleArmor armor;

		private ArmorItem(VehicleArmor armor, Properties properties) {
			super(properties);
			this.armor = armor;
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
			lines.accept(tooltip("armor", armor.general, armor.explosion, armor.fire));
			lines.accept(tooltip("armor_weight", VehicleArmor.WEIGHT));
		}
	}

	public static class UpgradeItem extends Item {
		public final VehicleUpgrade upgrade;

		private UpgradeItem(VehicleUpgrade upgrade, Properties properties) {
			super(properties);
			this.upgrade = upgrade;
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
			lines.accept(tooltip(upgrade.itemName().replace("vehicle_", "")));
			lines.accept(tooltip("upgrade"));
		}
	}
}
