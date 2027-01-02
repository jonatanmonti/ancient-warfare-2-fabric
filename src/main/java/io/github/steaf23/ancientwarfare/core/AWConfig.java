package io.github.steaf23.ancientwarfare.core;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * What players can change in config/ancientwarfare.properties. The file is written again every time that the game starts,
 * so that it has every option, with its description.
 */
public final class AWConfig {

	private static final Logger LOGGER = LoggerFactory.getLogger("ancientwarfare");
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ancientwarfare.properties");

	@Retention(RetentionPolicy.RUNTIME)
	@Target(ElementType.FIELD)
	private @interface Option {
		String value();

		double min() default 0;

		double max() default 1_000_000;
	}

	// Npcs

	@Option("An npc that dies while its town hall still exists keeps its orders, and has them when a priest brings it back. Otherwise it drops them.")
	public static boolean npcKeepsOrdersOnDeath = true;
	@Option("Only players in creative mode can pick npcs up again.")
	public static boolean npcRepackCreativeOnly = false;
	@Option(value = "The highest level of npcs that don't fight.", max = 1000)
	public static int npcWorkerMaxLevel = 10;
	@Option(value = "The highest level of npcs that fight.", max = 1000)
	public static int npcCombatMaxLevel = 10;
	@Option("The experience of an npc every time it works.")
	public static int npcXpPerWork = 1;
	@Option("The experience of an npc for every trade.")
	public static int npcXpPerTrade = 1;
	@Option("The experience of an npc every time it hits an enemy.")
	public static int npcXpPerAttack = 1;
	@Option("The experience of an npc for every enemy it kills.")
	public static int npcXpPerKill = 5;
	@Option("The experience of a courier for everything it moves.")
	public static int npcXpPerItemMoved = 1;
	@Option(value = "The ticks between two times that a worker works.", min = 1)
	public static int npcWorkTicks = 50;
	@Option("How much more damage an npc does with every level, 0.05 is 5% more.")
	public static double npcDamagePerLevel = 0.05;
	@Option(value = "From how far away the archers of players shoot. Those on a horse shoot from half as far.", min = 1, max = 128)
	public static double archerRange = 60;
	@Option("Npcs only eat at town halls, and not from any other chest.")
	public static boolean npcEatsOnlyAtTownHalls = false;
	@Option("For how many ticks an npc can go on for every point of food that it eats.")
	public static int foodMultiplier = 350;
	@Option("For how many ticks an npc can go on when it eats this, for food that is different from the others: item=ticks, with a comma in between.")
	public static String foodValues = "minecraft:apple=3000,minecraft:mushroom_stew=4500,minecraft:rotten_flesh=0,minecraft:poisonous_potato=0,minecraft:spider_eye=0";
	@Option(value = "The highest range that a town hall can have.", min = 1, max = 256)
	public static int townHallMaxRange = 100;
	@Option(value = "The ticks between two times that a town hall looks for npcs.", min = 1)
	public static int townHallTicks = 100;
	@Option("The npcs of the factions drop all of their equipment, and not just sometimes.")
	public static boolean factionNpcsDropAllEquipment = false;

	// Work and research

	@Option(value = "The energy of a machine every time that somebody works at it.", min = 1, max = 100_000)
	public static int energyPerWork = 50;
	@Option("The energy that a research station needs for every tick of research.")
	public static double energyPerResearchTick = 1;
	@Option("The recipes of the engineering station need research. Otherwise everybody can use them, also without a book.")
	public static boolean useResearch = true;
	@Option("Research needs items to begin.")
	public static boolean researchNeedsItems = true;

	// Machines

	@Option("The ticks that mail needs for every block, 0 for mail that is there right away.")
	public static double mailTicksPerBlock = 10;
	@Option("The ticks that mail needs to get to another dimension.")
	public static int mailTicksBetweenDimensions = 100;
	@Option("The energy that light parts can move in a tick.")
	public static double lightTransfer = 32;
	@Option("The energy that medium parts can move in a tick.")
	public static double mediumTransfer = 192;
	@Option("The energy that heavy parts can move in a tick.")
	public static double heavyTransfer = 1024;
	@Option("The energy in every block of a light flywheel.")
	public static double lightStorage = 9600;
	@Option("The energy in every block of a medium flywheel.")
	public static double mediumStorage = 14400;
	@Option("The energy in every block of a heavy flywheel.")
	public static double heavyStorage = 24000;
	@Option(value = "The part of the energy that is left in light parts after a tick, 1 if nothing gets lost.", max = 1)
	public static double lightEfficiency = 0.9999;
	@Option(value = "The part of the energy that is left in medium parts after a tick.", max = 1)
	public static double mediumEfficiency = 0.99995;
	@Option(value = "The part of the energy that is left in heavy parts after a tick.", max = 1)
	public static double heavyEfficiency = 0.99999;
	@Option("The energy that a stirling generator makes in a tick.")
	public static double stirlingOutput = 1;
	@Option("The energy that a waterwheel makes in a tick.")
	public static double waterwheelOutput = 1;
	@Option("How much of the work at a hand cranked generator becomes energy, 1 for all of it.")
	public static double handCrankOutput = 1;
	@Option("The energy that a windmill makes in a tick for every block of its size.")
	public static double windmillOutput = 1;
	@Option("How much energy of other mods one unit of torque is worth, 0 to never give or take any.")
	public static double foreignEnergyPerTorque = 10;

	// Structures

	@Option("There are structures in new land.")
	public static boolean generateStructures = true;
	@Option("There are towns in new land.")
	public static boolean generateTowns = true;
	@Option(value = "How often there is a structure in new land, from 0 to 1 for every chunk.", max = 1)
	public static double structureChance = 0.075;
	@Option("How far away from the middle of the world the first structures are.")
	public static int structureFreeSpawn = 400;
	@Option("The blocks between two towns.")
	public static int townDistance = 1440;
	@Option(value = "The health of the vertical wooden gate.", min = 1)
	public static int gateVerticalWoodenHealth = 80;
	@Option(value = "The health of the vertical iron gate.", min = 1)
	public static int gateVerticalIronHealth = 80;
	@Option(value = "The health of the single wooden gate.", min = 1)
	public static int gateSingleWoodHealth = 80;
	@Option(value = "The health of the single iron gate.", min = 1)
	public static int gateSingleIronHealth = 80;
	@Option(value = "The health of the double wooden gate.", min = 1)
	public static int gateDoubleWoodHealth = 80;
	@Option(value = "The health of the double iron gate.", min = 1)
	public static int gateDoubleIronHealth = 80;
	@Option(value = "The health of the drawbridge.", min = 1)
	public static int drawbridgeHealth = 80;

	// Vehicles
	@Option("Vehicles that are not giant can shoot ammunition that is too heavy for them, but not as far.")
	public static boolean oversizeAmmo = true;
	@Option("The siege engineers of players need ammunition in their vehicle.")
	public static boolean ownedSoldiersUseAmmo = true;
	@Option("Vehicles turn the grass that they drive over into dirt.")
	public static boolean vehiclesTearUpGrass = true;
	@Option("What vehicles shoot breaks blocks.")
	public static boolean shotsDestroyBlocks = true;
	@Option("What vehicles shoot can start fires, and napalm leaves lava behind.")
	public static boolean shotsStartFires = true;
	@Option("Battering rams break blocks. They always damage gates.")
	public static boolean ramBreaksBlocks = true;
	@Option(value = "How often a battering ram breaks each of the blocks that it hits, from 0 to 1.", max = 1)
	public static double ramBreakChance = 0.2;
	@Option("The shots of siege engineers also hurt their friends.")
	public static boolean friendlyFire = false;
	@Option("It takes a while before a vehicle can be used after it was placed.")
	public static boolean vehicleSetupTime = true;
	@Option("Shots don't always go exactly where they are aimed.")
	public static boolean inaccurateShots = true;
	@Option("The damage of ammunition that is different from usual: name=damage, with a comma in between. For example ammo_ballista_bolt=25,ammo_iron_shot_5=12")
	public static String ammoDamage = "";
	@Option("The health of vehicles that is different from usual: name=health, with a comma in between. For example catapult_stand=150,trebuchet_giant=300")
	public static String vehicleHealth = "";

	// Only for whoever plays
	@Option("Shows the vehicle that you are on in the first person.")
	public static boolean renderOwnVehicle = true;
	@Option("Shows the names of vehicles.")
	public static boolean renderVehicleNames = true;
	@Option("Shows the health of vehicles next to their name.")
	public static boolean renderVehicleHealth = true;
	@Option("Shows the state of the vehicle that you are on.")
	public static boolean renderVehicleHud = true;
	@Option("Shows where the vehicle that you are on would shoot.")
	public static boolean renderVehiclePath = true;

	@Option("Shows the area of quarries, farms and other work sites. A key changes it too.")
	public static boolean renderWorkBounds = true;

	@Option("Shows what your npcs are doing, with icons above them.")
	public static boolean renderNpcTasks = true;
	@Option("Shows where the orders in your hand go.")
	public static boolean renderWorkPoints = true;
	@Option("Always shows the names of friendly npcs.")
	public static boolean renderFriendlyNames = false;
	@Option("Always shows the names of hostile npcs.")
	public static boolean renderHostileNames = false;
	@Option("Shows the health of friendly npcs next to their name.")
	public static boolean renderFriendlyHealth = true;
	@Option("Shows the health of hostile npcs next to their name.")
	public static boolean renderHostileHealth = true;

	private AWConfig() {
	}

	/** The number for a name in a list like a=1,b=2. */
	public static float number(String list, String name, float usual) {
		for (String entry : list.split(",")) {
			String[] parts = entry.trim().split("=");
			if (parts.length == 2 && parts[0].trim().equals(name)) {
				try {
					return Math.clamp(Float.parseFloat(parts[1].trim()), 0, 100_000);
				} catch (NumberFormatException e) {
					LOGGER.warn("{} is not a number in {}", parts[1], FILE);
				}
			}
		}
		return usual;
	}

	/** Reads the file, and writes it again with what was missing. */
	public static void load() {
		Properties properties = new Properties();
		if (Files.exists(FILE)) {
			try (Reader reader = Files.newBufferedReader(FILE)) {
				properties.load(reader);
			} catch (IOException | IllegalArgumentException e) {
				LOGGER.error("Could not read {}", FILE, e);
				return;
			}
		}
		for (Field field : AWConfig.class.getDeclaredFields()) {
			Option option = field.getAnnotation(Option.class);
			String value = properties.getProperty(key(field));
			if (option != null && value != null) {
				read(field, option, value.trim());
			}
		}
		save();
	}

	private static void read(Field field, Option option, String value) {
		try {
			switch (field.get(null)) {
				case Boolean _ -> field.setBoolean(null, Boolean.parseBoolean(value));
				case Integer _ -> field.setInt(null, (int) Math.clamp(Integer.parseInt(value), option.min(), option.max()));
				case Double _ -> field.setDouble(null, Math.clamp(Double.parseDouble(value), option.min(), option.max()));
				default -> field.set(null, value);
			}
		} catch (NumberFormatException e) {
			LOGGER.warn("{} is not a number in {}, using {}", value, FILE, key(field));
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	public static void save() {
		StringBuilder text = new StringBuilder("# Ancient Warfare 2. Changes work after starting the game again.\n");
		try {
			for (Field field : AWConfig.class.getDeclaredFields()) {
				Option option = field.getAnnotation(Option.class);
				if (option != null) {
					text.append("\n# ").append(option.value()).append('\n').append(key(field)).append('=').append(field.get(null)).append('\n');
				}
			}
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, text);
		} catch (IOException e) {
			LOGGER.error("Could not write {}", FILE, e);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	/** npcWorkTicks is npc_work_ticks in the file. */
	private static String key(Field field) {
		return field.getName().replaceAll("([A-Z])", "_$1").toLowerCase(Locale.ROOT);
	}
}
