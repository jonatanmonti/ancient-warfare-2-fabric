package io.github.steaf23.ancientwarfare.client.datagen.faction;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class FactionNpcDefinitions implements Iterable<FactionNpcBuilder> {

	private final FactionDefinitions factions = new FactionDefinitions();

	private final List<FactionNpcBuilder> builders = new ArrayList<>();

	public FactionDefinitions factions() {
		return factions;
	}

	/** The names, mounts and spells. Everything else is in aw2_data/npcs.json. */
	public FactionNpcDefinitions() {
		var amazon = FactionNpcBuilder.factionBuilder("amazon");
		register(FactionNpcBuilder.buildSoldier(amazon).name("Amazon Mankiller"));
		register(FactionNpcBuilder.buildEliteSoldier(amazon).name("Amazon Heroine"));
		register(FactionNpcBuilder.buildCavalry(amazon).name("Amazon Cataphract"));
		register(FactionNpcBuilder.buildLeader(amazon).name("Amazon Princess"));
		register(FactionNpcBuilder.buildEliteLeader(amazon).name("Amazon Queen"));
		register(FactionNpcBuilder.buildArcher(amazon).name("Amazon Widowmaker"));
		register(FactionNpcBuilder.buildEliteArcher(amazon).name("Amazon Sentinel"));
		register(FactionNpcBuilder.buildMountedArcher(amazon).name("Amazon Headhunter"));
		register(FactionNpcBuilder.buildSiegeEngineer(amazon).name("Amazon Warmaker"));
		register(FactionNpcBuilder.buildPriest(amazon).name("Amazon Priestess"));
		register(FactionNpcBuilder.buildBard(amazon).name("Amazon Singer"));
		register(FactionNpcBuilder.buildTrader(amazon).name("Amazon Bargainer"));
		register(FactionNpcBuilder.buildFemaleCivilian(amazon).name("Amazon Childbearer"));
		register(FactionNpcBuilder.buildMaleCivilian(amazon).name("Amazon Male Slave"));

		var barbarian = FactionNpcBuilder.factionBuilder("barbarian");
		register(FactionNpcBuilder.buildSoldier(barbarian).name("Barbarian Warrior"));
		register(FactionNpcBuilder.buildLeader(barbarian).name("Barbarian Chief"));
		register(FactionNpcBuilder.buildPriest(barbarian).name("Barbarian Shaman"));
		register(FactionNpcBuilder.buildArcher(barbarian).name("Barbarian Archer"));

		var beast = FactionNpcBuilder.factionBuilder("beast");
		register(FactionNpcBuilder.buildSoldier(beast).name("Kobold"));
		register(FactionNpcBuilder.buildEliteSoldier(beast).name("Gargoyle"));
		register(FactionNpcBuilder.buildLeader(beast).name("Owlbear"));
		register(FactionNpcBuilder.buildEliteLeader(beast).name("Huorn"));

		var brigand = FactionNpcBuilder.factionBuilder("brigand");
		register(FactionNpcBuilder.buildSoldier(brigand).name("Brigand"));
		register(FactionNpcBuilder.buildEliteSoldier(brigand).name("Brigand Cuthroat"));
		register(FactionNpcBuilder.buildArcher(brigand).name("Brigand Backshooter"));
		register(FactionNpcBuilder.buildEliteArcher(brigand).name("Brigand Lookout"));
		register(FactionNpcBuilder.buildCavalry(brigand).name("Brigand Reiver"));
		register(FactionNpcBuilder.buildMountedArcher(brigand).name("Highwayman"));
		register(FactionNpcBuilder.buildLeader(brigand).name("Brigand Chief"));
		register(FactionNpcBuilder.buildEliteLeader(brigand).name("Brigand Warlord"));
		register(FactionNpcBuilder.buildFemaleCivilian(brigand).name("Brigandess"));
		register(FactionNpcBuilder.buildSiegeEngineer(brigand).name("Renegade Artificier"));
		register(FactionNpcBuilder.buildPriest(brigand).name("Heretic Priest"));
		register(FactionNpcBuilder.buildBard(brigand).name("Brigand Talespinner"));
		register(FactionNpcBuilder.buildTrader(brigand).name("Brigand Fence"));
		register(FactionNpcBuilder.buildMaleCivilian(brigand).name("Brigand"));

		var buffloka = FactionNpcBuilder.factionBuilder("buffloka");
		register(FactionNpcBuilder.buildSoldier(buffloka).name("Buffloka Warrior"));
		register(FactionNpcBuilder.buildEliteSoldier(buffloka).name("Buffloka Brave"));
		register(FactionNpcBuilder.buildCavalry(buffloka).name("Buffloka Raider"));
		register(FactionNpcBuilder.buildLeader(buffloka).name("Buffloka Chief"));
		register(FactionNpcBuilder.buildEliteLeader(buffloka).name("Buffloka Big Chief"));
		register(FactionNpcBuilder.buildPriest(buffloka).name("Buffloka Medicine Man"));
		register(FactionNpcBuilder.buildTrader(buffloka).name("Buffloka Bargainer"));
		register(FactionNpcBuilder.buildFemaleCivilian(buffloka).name("Buffloka Woman"));
		register(FactionNpcBuilder.buildArcher(buffloka).name("Buffloka Bowman"));
		register(FactionNpcBuilder.buildEliteArcher(buffloka).name("Buffloka Lookout"));
		register(FactionNpcBuilder.buildMountedArcher(buffloka).name("Buffloka Hunter"));
		register(FactionNpcBuilder.buildSiegeEngineer(buffloka).name("Buffloka Bigshot"));
		register(FactionNpcBuilder.buildBard(buffloka).name("Buffloka Legendweaver"));
		register(FactionNpcBuilder.buildMaleCivilian(buffloka).name("Buffloka Man"));

		var coven = FactionNpcBuilder.factionBuilder("coven");
		register(FactionNpcBuilder.buildArcher(coven).name("Coven Satyr"));
		register(FactionNpcBuilder.buildEliteArcher(coven).name("Coven Dryad"));
		register(FactionNpcBuilder.buildSoldier(coven).name("Coven Scarecrow"));
		register(FactionNpcBuilder.buildEliteSoldier(coven).name("Coven Witch Puppet"));
		register(FactionNpcBuilder.buildCavalry(coven).name("Coven Headless Horseman")
				.simpleMount(EntityTypes.SKELETON_HORSE));
		register(FactionNpcBuilder.buildLeader(coven).name("Coven Familiar"));
		register(FactionNpcBuilder.buildEliteLeader(coven).name("Coven Leader"));
		register(FactionNpcBuilder.buildSpellcaster(coven, 0).name("Coven Spellcaster")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(coven, 1).name("Coven Crone")
				.spells(Set.of(Identifier.parse("ebwizardry:smoke_bomb"), Identifier.parse("ebwizardry:dart"), Identifier.parse("ebwizardry:poison_bomb"), Identifier.parse("ebwizardry:snare"))));
		register(FactionNpcBuilder.buildSpellcaster(coven, 2).name("Coven Hag")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:snare"), Identifier.parse("ebwizardry:fireball"), Identifier.parse("ebwizardry:summon_skeleton"))));
		register(FactionNpcBuilder.buildSpellcaster(coven, 3).name("Coven Witch")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:snare"), Identifier.parse("ebwizardry:cobwebs"), Identifier.parse("ebwizardry:poison"), Identifier.parse("ebwizardry:spider_swarm"))));
		register(FactionNpcBuilder.buildSpellcaster(coven, 4).name("Coven Enchantress")
				.spells(Set.of(Identifier.parse("ebwizardry:lightning_web"), Identifier.parse("ebwizardry:entrapment"), Identifier.parse("ebwizardry:greater_ward"), Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:summon_shadow_wraith"), Identifier.parse("ebwizardry:curse_of_undeath"))));
		register(FactionNpcBuilder.buildPriest(coven).name("Coven Witch"));
		register(FactionNpcBuilder.buildTrader(coven).name("Coven Enchantress"));

		var demon = FactionNpcBuilder.factionBuilder("demon");
		register(FactionNpcBuilder.buildSoldier(demon).name("Demon"));
		register(FactionNpcBuilder.buildEliteSoldier(demon).name("Demon of the Pit"));
		register(FactionNpcBuilder.buildCavalry(demon).name("Demon Hell Knight"));
		register(FactionNpcBuilder.buildMountedArcher(demon).name("Demon Hell Rider"));
		register(FactionNpcBuilder.buildLeader(demon).name("Demon Warlord"));
		register(FactionNpcBuilder.buildEliteLeader(demon).name("Demon Archfiend"));
		register(FactionNpcBuilder.buildSiegeEngineer(demon).name("Demoness"));
		register(FactionNpcBuilder.buildPriest(demon).name("Demon Hell Priest"));
		register(FactionNpcBuilder.buildFemaleCivilian(demon).name("Demon Succubus"));
		register(FactionNpcBuilder.buildMaleCivilian(demon).name("Demon Damned Soul"));
		register(FactionNpcBuilder.buildSpellcaster(demon, 0).name("Diabolus")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(demon, 1).name("Baphomet")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(demon, 2).name("Mephistopheles")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(demon, 3).name("Archfiend")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(demon, 4).name("Demon Prince")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildArcher(demon).name("Demon Goatkin"));
		register(FactionNpcBuilder.buildEliteArcher(demon).name("Demon Guardian"));
		register(FactionNpcBuilder.buildBard(demon).name("Demon Jester"));
		register(FactionNpcBuilder.buildTrader(demon).name("Demon Soul Thief"));

		var dwarf = FactionNpcBuilder.factionBuilder("dwarf");
		register(FactionNpcBuilder.buildArcher(dwarf).name("Dwarf Crossbowman"));
		register(FactionNpcBuilder.buildSoldier(dwarf).name("Dwarf Warrior"));
		register(FactionNpcBuilder.buildEliteSoldier(dwarf).name("Dwarf Hero"));
		register(FactionNpcBuilder.buildLeader(dwarf).name("Dwarf Warlord"));
		register(FactionNpcBuilder.buildEliteLeader(dwarf).name("Dwarf Noble"));
		register(FactionNpcBuilder.buildPriest(dwarf).name("Dwarf Priest"));
		register(FactionNpcBuilder.buildFemaleCivilian(dwarf).name("Dwarf Matron"));
		register(FactionNpcBuilder.buildSpellcaster(dwarf, 0).name("Dwarf Wizard")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(dwarf, 1).name("Dwarf Emerald Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(dwarf, 2).name("Dwarf Ruby Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(dwarf, 3).name("Dwarf Sapphire Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(dwarf, 4).name("Dwarf Diamond Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildEliteArcher(dwarf).name("Dwarf Sentinel"));
		register(FactionNpcBuilder.buildSiegeEngineer(dwarf).name("Dwarf Artificier"));
		register(FactionNpcBuilder.buildBard(dwarf).name("Dwarf Bard"));
		register(FactionNpcBuilder.buildTrader(dwarf).name("Dwarf Trader"));
		register(FactionNpcBuilder.buildMaleCivilian(dwarf).name("Dwarf Worker"));

		var elf = FactionNpcBuilder.factionBuilder("elf");
		register(FactionNpcBuilder.buildSoldier(elf).name("Elf Warrior"));
		register(FactionNpcBuilder.buildEliteSoldier(elf).name("Elf Hero"));
		register(FactionNpcBuilder.buildArcher(elf).name("Elf Archer"));
		register(FactionNpcBuilder.buildCavalry(elf).name("Elf Lancer"));
		register(FactionNpcBuilder.buildLeader(elf).name("Elf Leader"));
		register(FactionNpcBuilder.buildEliteLeader(elf).name("Elf Noble"));
		register(FactionNpcBuilder.buildPriest(elf).name("Elf Healer"));
		register(FactionNpcBuilder.buildFemaleCivilian(elf).name("Elf Maiden"));
		register(FactionNpcBuilder.buildSpellcaster(elf, 0).name("Elf Mage")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(elf, 1).name("Elf Enchanter")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(elf, 2).name("Elf Spell Binder")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(elf, 3).name("Elf Spell Weaver")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(elf, 4).name("Elf Spell Lord")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildEliteArcher(elf).name("Elf Guardian"));
		register(FactionNpcBuilder.buildMountedArcher(elf).name("Elf Hunter"));
		register(FactionNpcBuilder.buildSiegeEngineer(elf).name("Elf Warcrafter"));
		register(FactionNpcBuilder.buildBard(elf).name("Elf Lore keeper"));
		register(FactionNpcBuilder.buildTrader(elf).name("Elf Merchant"));
		register(FactionNpcBuilder.buildMaleCivilian(elf).name("Elf Wanderer"));

		var empire = FactionNpcBuilder.factionBuilder("empire");
		register(FactionNpcBuilder.buildEliteSoldier(empire).name("Empire Halberdier"));
		register(FactionNpcBuilder.buildSoldier(empire).name("Empire Spearman"));
		register(FactionNpcBuilder.buildCavalry(empire).name("Empire Knight"));
		register(FactionNpcBuilder.buildLeader(empire).name("Empire Captain"));
		register(FactionNpcBuilder.buildFemaleCivilian(empire).name("Empire Goodwife"));
		register(FactionNpcBuilder.buildSpellcaster(empire, 0).name("Empire Mage")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(empire, 1).name("Empire Conjurer")
				.spells(Set.of(Identifier.parse("ebwizardry:thunderbolt"), Identifier.parse("ebwizardry:ignite"), Identifier.parse("ebwizardry:freeze"), Identifier.parse("ebwizardry:ward"), Identifier.parse("ebwizardry:snare"), Identifier.parse("ebwizardry:smoke_bomb"))));
		register(FactionNpcBuilder.buildSpellcaster(empire, 2).name("Empire Enchanter")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"), Identifier.parse("ebwizardry:frost_ray"), Identifier.parse("ebwizardry:flame_ray"), Identifier.parse("ebwizardry:lightning_ray"), Identifier.parse("ebwizardry:iceball"), Identifier.parse("ebwizardry:lightning_arrow"), Identifier.parse("ebwizardry:ward"), Identifier.parse("ebwizardry:oakflesh"))));
		register(FactionNpcBuilder.buildSpellcaster(empire, 3).name("Empire Magician")
				.spells(Set.of(Identifier.parse("ebwizardry:arcane_jammer"), Identifier.parse("ebwizardry:fireball"), Identifier.parse("ebwizardry:lightning_disc"), Identifier.parse("ebwizardry:iceball"), Identifier.parse("ebwizardry:greater_fireball"), Identifier.parse("ebwizardry:ice_charge"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:summon_ice_wraith"), Identifier.parse("ebwizardry:summon_lightning_wraith"), Identifier.parse("ebwizardry:oakflesh"), Identifier.parse("ebwizardry:blink"))));
		register(FactionNpcBuilder.buildSpellcaster(empire, 4).name("Empire Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:ice_statue"), Identifier.parse("ebwizardry:arcane_jammer"), Identifier.parse("ebwizardry:ring_of_fire"), Identifier.parse("ebwizardry:blizzard"), Identifier.parse("ebwizardry:greater_fireball"), Identifier.parse("ebwizardry:ice_charge"), Identifier.parse("ebwizardry:lightning_disc"), Identifier.parse("ebwizardry:summon_storm_elemental"), Identifier.parse("ebwizardry:summon_phoenix"), Identifier.parse("ebwizardry:summon_ice_giant"), Identifier.parse("ebwizardry:greater_ward"), Identifier.parse("ebwizardry:diamondflesh"), Identifier.parse("ebwizardry:blink"), Identifier.parse("ebwizardry:banish"), Identifier.parse("ebwizardry:paralysis"), Identifier.parse("ebwizardry:decoy"))));
		register(FactionNpcBuilder.buildArcher(empire).name("Empire Peasant"));
		register(FactionNpcBuilder.buildEliteArcher(empire).name("Empire Archer"));
		register(FactionNpcBuilder.buildMountedArcher(empire).name("Empire Retainer"));
		register(FactionNpcBuilder.buildEliteLeader(empire).name("Empire Nobleman"));
		register(FactionNpcBuilder.buildSiegeEngineer(empire).name("Empire Artificier"));
		register(FactionNpcBuilder.buildPriest(empire).name("Empire Priest"));
		register(FactionNpcBuilder.buildBard(empire).name("Empire Bard"));
		register(FactionNpcBuilder.buildTrader(empire).name("Empire Merchant"));
		register(FactionNpcBuilder.buildMaleCivilian(empire).name("Empire Serf"));

		var ent = FactionNpcBuilder.factionBuilder("ent");
		register(FactionNpcBuilder.buildSoldier(ent).name("Spriggan"));
		register(FactionNpcBuilder.buildEliteSoldier(ent).name("Entling"));
		register(FactionNpcBuilder.buildLeader(ent).name("Ent Mother"));
		register(FactionNpcBuilder.buildEliteLeader(ent).name("Ent Father"));
		register(FactionNpcBuilder.buildArcher(ent).name("Wosey"));
		register(FactionNpcBuilder.buildPriest(ent).name("Druidess"));
		register(FactionNpcBuilder.buildTrader(ent).name("Druid"));

		var evil = FactionNpcBuilder.factionBuilder("evil");
		register(FactionNpcBuilder.buildSoldier(evil).name("Malice Guard"));
		register(FactionNpcBuilder.buildEliteSoldier(evil).name("Malice Monster"));
		register(FactionNpcBuilder.buildCavalry(evil).name("Malice Knight"));
		register(FactionNpcBuilder.buildMountedArcher(evil).name("Malice Death Rider"));
		register(FactionNpcBuilder.buildLeader(evil).name("Malice Warlord"));
		register(FactionNpcBuilder.buildEliteLeader(evil).name("Malice Master"));
		register(FactionNpcBuilder.buildPriest(evil).name("Malice Cult Hierarch"));
		register(FactionNpcBuilder.buildFemaleCivilian(evil).name("Malice Concubine"));
		register(FactionNpcBuilder.buildSpellcaster(evil, 0).name("Malice Spellcaster")
				.spells(Set.of(Identifier.parse("ebwizardry:banish"))));
		register(FactionNpcBuilder.buildSpellcaster(evil, 1).name("Malice Mage")
				.spells(Set.of(Identifier.parse("ebwizardry:banish"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:smoke_bomb"))));
		register(FactionNpcBuilder.buildSpellcaster(evil, 2).name("Malice Warlock")
				.spells(Set.of(Identifier.parse("ebwizardry:banish"), Identifier.parse("ebwizardry:fireball"), Identifier.parse("ebwizardry:cobwebs"), Identifier.parse("ebwizardry:poison"))));
		register(FactionNpcBuilder.buildSpellcaster(evil, 3).name("Malice Demonist")
				.spells(Set.of(Identifier.parse("ebwizardry:banish"), Identifier.parse("ebwizardry:slime"), Identifier.parse("ebwizardry:greater_fireball"), Identifier.parse("ebwizardry:wither"), Identifier.parse("ebwizardry:summon_skeleton"))));
		register(FactionNpcBuilder.buildSpellcaster(evil, 4).name("Malice Sorceror")
				.spells(Set.of(Identifier.parse("ebwizardry:black_hole"), Identifier.parse("ebwizardry:banish"), Identifier.parse("ebwizardry:darkness_orb"), Identifier.parse("ebwizardry:disintegration"), Identifier.parse("ebwizardry:summon_wither_skeleton"))));
		register(FactionNpcBuilder.buildArcher(evil).name("Malice Cultist"));
		register(FactionNpcBuilder.buildEliteArcher(evil).name("Malice Sentry"));
		register(FactionNpcBuilder.buildSiegeEngineer(evil).name("Malice Artificier"));
		register(FactionNpcBuilder.buildBard(evil).name("Malice Spell Chanter"));
		register(FactionNpcBuilder.buildTrader(evil).name("Malice Bargainer"));
		register(FactionNpcBuilder.buildMaleCivilian(evil).name("Malice Slave"));

		var giant = FactionNpcBuilder.factionBuilder("giant");
		register(FactionNpcBuilder.buildSoldier(giant).name("Hill Giant"));
		register(FactionNpcBuilder.buildEliteSoldier(giant).name("Frost Giant"));
		register(FactionNpcBuilder.buildLeader(giant).name("Fire Giant"));
		register(FactionNpcBuilder.buildEliteLeader(giant).name("Mountain Giant"));

		var gnome = FactionNpcBuilder.factionBuilder("gnome");
		register(FactionNpcBuilder.buildArcher(gnome).name("Gnome Needler"));
		register(FactionNpcBuilder.buildSoldier(gnome).name("Gnome Stickitupem"));
		register(FactionNpcBuilder.buildEliteSoldier(gnome).name("Gnomepoleon"));
		register(FactionNpcBuilder.buildCavalry(gnome).name("Gnome Chicken Cuirassier")
				.simpleMount(EntityTypes.CHICKEN));
		register(FactionNpcBuilder.buildMountedArcher(gnome).name("Gnome Chicken Chassuer")
				.simpleMount(EntityTypes.CHICKEN));
		register(FactionNpcBuilder.buildLeader(gnome).name("Gnome Mole Beast"));
		register(FactionNpcBuilder.buildEliteLeader(gnome).name("Gnome Mole Rat"));
		register(FactionNpcBuilder.buildTrader(gnome).name("Gnome Collector"));
		register(FactionNpcBuilder.buildPriest(gnome).name("Gnome God Botherer"));

		var good = FactionNpcBuilder.factionBuilder("good");
		register(FactionNpcBuilder.buildSoldier(good).name("Guardian Greenwood Ranger"));
		register(FactionNpcBuilder.buildEliteSoldier(good).name("Guardian Druidic Construct"));
		register(FactionNpcBuilder.buildArcher(good).name("Guardian Archer"));
		register(FactionNpcBuilder.buildCavalry(good).name("Guardian Questing Knight"));
		register(FactionNpcBuilder.buildEliteLeader(good).name("Guardian Great Wizard"));
		register(FactionNpcBuilder.buildPriest(good).name("Guardian Druid"));
		register(FactionNpcBuilder.buildFemaleCivilian(good).name("Guardian Good Wife"));
		register(FactionNpcBuilder.buildSpellcaster(good, 0).name("Guardian Conjurer")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(good, 1).name("Guardian Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(good, 2).name("Guardian Enchanter")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(good, 3).name("Guardian Sorcerer")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(good, 4).name("Guardian Archimage")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildEliteArcher(good).name("Guardian Lookout"));
		register(FactionNpcBuilder.buildMountedArcher(good).name("Guardian Hooded Man"));
		register(FactionNpcBuilder.buildLeader(good).name("Guardian Warlord"));
		register(FactionNpcBuilder.buildSiegeEngineer(good).name("Guardian Weaponsmith"));
		register(FactionNpcBuilder.buildBard(good).name("Guardian Fable Teller"));
		register(FactionNpcBuilder.buildTrader(good).name("Guardian Fair Trader"));
		register(FactionNpcBuilder.buildMaleCivilian(good).name("Guardian Good Man"));

		var gremlin = FactionNpcBuilder.factionBuilder("gremlin");
		register(FactionNpcBuilder.buildArcher(gremlin).name("Gremlin Shooter"));
		register(FactionNpcBuilder.buildSoldier(gremlin).name("Gremlin Slicer"));
		register(FactionNpcBuilder.buildCavalry(gremlin).name("Gremlin Spider Rider")
				.simpleMount(EntityTypes.SPIDER));
		register(FactionNpcBuilder.buildMountedArcher(gremlin).name("Gremlin Raider")
				.simpleMount(EntityTypes.SPIDER));
		register(FactionNpcBuilder.buildLeader(gremlin).name("Gremlin Stripey"));
		register(FactionNpcBuilder.buildEliteLeader(gremlin).name("Gremlin Mohawky"));
		register(FactionNpcBuilder.buildPriest(gremlin).name("Gremlin Brains"));
		register(FactionNpcBuilder.buildSpellcaster(gremlin, 0).name("Gremlin Mischiever"));
		register(FactionNpcBuilder.buildSpellcaster(gremlin, 1).name("Gremlin Mischiever")
				.spells(Set.of(Identifier.parse("ebwizardry:dart"), Identifier.parse("ebwizardry:snare"))));
		register(FactionNpcBuilder.buildSpellcaster(gremlin, 2).name("Gremlin Mischiever")
				.spells(Set.of(Identifier.parse("ebwizardry:snare"), Identifier.parse("ebwizardry:poison"), Identifier.parse("ebwizardry:blink"))));

		var guild = FactionNpcBuilder.factionBuilder("guild");
		register(FactionNpcBuilder.buildSoldier(guild).name("Merchant Guild Guard"));
		register(FactionNpcBuilder.buildLeader(guild).name("Merchant Guild Captain"));
		register(FactionNpcBuilder.buildArcher(guild).name("Merchant Guild Archer"));
		register(FactionNpcBuilder.buildEliteArcher(guild).name("Merchant Guild Sentry"));
		register(FactionNpcBuilder.buildTrader(guild).name("Merchant Guild Trader"));

		var hobbit = FactionNpcBuilder.factionBuilder("hobbit");
		register(FactionNpcBuilder.buildArcher(hobbit).name("Hobbit Gamekeeper"));
		register(FactionNpcBuilder.buildSoldier(hobbit).name("Hobbit Militiaman"));
		register(FactionNpcBuilder.buildEliteSoldier(hobbit).name("Hobbit Captain"));
		register(FactionNpcBuilder.buildLeader(hobbit).name("Hobbit Hero"));
		register(FactionNpcBuilder.buildPriest(hobbit).name("Hobbit Vicar"));
		register(FactionNpcBuilder.buildFemaleCivilian(hobbit).name("Hobbit Goodwife"));
		register(FactionNpcBuilder.buildEliteArcher(hobbit).name("Hobbit Sentry"));
		register(FactionNpcBuilder.buildBard(hobbit).name("Hobbit Tavern Singer"));
		register(FactionNpcBuilder.buildTrader(hobbit).name("Hobbit Trader"));
		register(FactionNpcBuilder.buildMaleCivilian(hobbit).name("Hobbit Goodman"));

		var icelord = FactionNpcBuilder.factionBuilder("icelord");
		register(FactionNpcBuilder.buildSoldier(icelord).name("Icelord Draugr"));
		register(FactionNpcBuilder.buildEliteSoldier(icelord).name("Icelord Winter Walker"));
		register(FactionNpcBuilder.buildCavalry(icelord).name("Icelord Revenant")
				.simpleMount(EntityTypes.SKELETON_HORSE));
		register(FactionNpcBuilder.buildLeader(icelord).name("Icelord Beast"));
		register(FactionNpcBuilder.buildEliteLeader(icelord).name("Icelord Winter King"));
		register(FactionNpcBuilder.buildPriest(icelord).name("Icelord Liche"));
		register(FactionNpcBuilder.buildSpellcaster(icelord, 0).name("Icelord Spell Liche"));
		register(FactionNpcBuilder.buildSpellcaster(icelord, 1).name("Icelord Frost Prophet")
				.spells(Set.of(Identifier.parse("ebwizardry:frost_ray"), Identifier.parse("ebwizardry:ice_charge"), Identifier.parse("ebwizardry:iceball"), Identifier.parse("ebwizardry:ice_lance"), Identifier.parse("ebwizardry:ice_shroud"), Identifier.parse("ebwizardry:ironflesh"))));
		register(FactionNpcBuilder.buildSpellcaster(icelord, 2).name("Icelord Coldbringer")
				.spells(Set.of(Identifier.parse("ebwizardry:iceball"), Identifier.parse("ebwizardry:ice_charge"), Identifier.parse("ebwizardry:ice_lance"), Identifier.parse("ebwizardry:ice_shroud"), Identifier.parse("ebwizardry:blizzard"), Identifier.parse("ebwizardry:hailstorm"), Identifier.parse("ebwizardry:diamondflesh"))));
		register(FactionNpcBuilder.buildArcher(icelord).name("Icelord Zombie"));
		register(FactionNpcBuilder.buildEliteArcher(icelord).name("Icelord Sentinel"));

		var ishtari = FactionNpcBuilder.factionBuilder("ishtari");
		register(FactionNpcBuilder.buildSoldier(ishtari).name("Ishtari Mummy"));
		register(FactionNpcBuilder.buildEliteSoldier(ishtari).name("Ishtari Zombie"));
		register(FactionNpcBuilder.buildLeader(ishtari).name("Ishtari Anubite"));
		register(FactionNpcBuilder.buildEliteLeader(ishtari).name("Ishtari Pharoah"));
		register(FactionNpcBuilder.buildArcher(ishtari).name("Ishtari High Priest"));

		var klown = FactionNpcBuilder.factionBuilder("klown");
		register(FactionNpcBuilder.buildSoldier(klown).name("Klown Rag Doll"));
		register(FactionNpcBuilder.buildEliteSoldier(klown).name("Killer Klown"));
		register(FactionNpcBuilder.buildCavalry(klown).name("Klown Harlequin")
				.simpleMount(EntityTypes.ZOMBIE_HORSE));
		register(FactionNpcBuilder.buildMountedArcher(klown).name("Klown Monkey")
				.simpleMount(EntityTypes.PIG));
		register(FactionNpcBuilder.buildLeader(klown).name("Klown Strongman"));
		register(FactionNpcBuilder.buildEliteLeader(klown).name("IT"));
		register(FactionNpcBuilder.buildPriest(klown).name("Klown Ringmaster"));
		register(FactionNpcBuilder.buildSpellcaster(klown, 0).name("IT")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(klown, 1).name("IT")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(klown, 2).name("IT")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(klown, 3).name("IT")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(klown, 4).name("IT")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));

		var kong = FactionNpcBuilder.factionBuilder("kong");
		register(FactionNpcBuilder.buildSoldier(kong).name("Kong Stabber"));
		register(FactionNpcBuilder.buildEliteSoldier(kong).name("Kong Blood Spirit"));
		register(FactionNpcBuilder.buildArcher(kong).name("Kong Sneaker"));
		register(FactionNpcBuilder.buildEliteArcher(kong).name("Kong lookout"));
		register(FactionNpcBuilder.buildLeader(kong).name("Kong Ape"));
		register(FactionNpcBuilder.buildEliteLeader(kong).name("Kong Great Chief"));
		register(FactionNpcBuilder.buildPriest(kong).name("Kong Pot Chief"));
		register(FactionNpcBuilder.buildTrader(kong).name("Kong Swapper"));
		register(FactionNpcBuilder.buildFemaleCivilian(kong).name("Kong Woman"));
		register(FactionNpcBuilder.buildMaleCivilian(kong).name("Kong Slave"));

		var lizardman = FactionNpcBuilder.factionBuilder("lizardman");
		register(FactionNpcBuilder.buildSoldier(lizardman).name("Lizardman Warrior"));
		register(FactionNpcBuilder.buildEliteSoldier(lizardman).name("Lizardman Battlebeast"));
		register(FactionNpcBuilder.buildLeader(lizardman).name("Lizardman Chief"));
		register(FactionNpcBuilder.buildEliteLeader(lizardman).name("Lizardman Brood Mother"));
		register(FactionNpcBuilder.buildPriest(lizardman).name("Lizardman Priest"));
		register(FactionNpcBuilder.buildSpellcaster(lizardman, 0).name("Serpentman Mage"));
		register(FactionNpcBuilder.buildSpellcaster(lizardman, 1).name("Serpentman Deceiver")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"), Identifier.parse("ebwizardry:poison"), Identifier.parse("ebwizardry:snare"))));
		register(FactionNpcBuilder.buildArcher(lizardman).name("Lizardman Archer"));

		var mindflayer = FactionNpcBuilder.factionBuilder("mindflayer");
		register(FactionNpcBuilder.buildSoldier(mindflayer).name("Cavern Lurker"));
		register(FactionNpcBuilder.buildEliteSoldier(mindflayer).name("Wererat"));
		register(FactionNpcBuilder.buildLeader(mindflayer).name("Cavern Growler"));
		register(FactionNpcBuilder.buildEliteLeader(mindflayer).name("Cavern Troll"));
		register(FactionNpcBuilder.buildSpellcaster(mindflayer, 0).name("Mindflayer Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:banish"))));
		register(FactionNpcBuilder.buildSpellcaster(mindflayer, 1).name("Mindflayer Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:banish"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:smoke_bomb"))));
		register(FactionNpcBuilder.buildSpellcaster(mindflayer, 2).name("Mindflayer Water Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:banish"), Identifier.parse("ebwizardry:fireball"), Identifier.parse("ebwizardry:cobwebs"), Identifier.parse("ebwizardry:poison"))));
		register(FactionNpcBuilder.buildSpellcaster(mindflayer, 3).name("Mindflayer Fire Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:banish"), Identifier.parse("ebwizardry:slime"), Identifier.parse("ebwizardry:greater_fireball"), Identifier.parse("ebwizardry:wither"), Identifier.parse("ebwizardry:summon_skeleton"))));
		register(FactionNpcBuilder.buildSpellcaster(mindflayer, 4).name("Mindflayer Archi Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:black_hole"), Identifier.parse("ebwizardry:banish"), Identifier.parse("ebwizardry:darkness_orb"), Identifier.parse("ebwizardry:disintegration"), Identifier.parse("ebwizardry:summon_wither_skeleton"))));

		var minossian = FactionNpcBuilder.factionBuilder("minossian");
		register(FactionNpcBuilder.buildSoldier(minossian).name("Talos"));
		register(FactionNpcBuilder.buildEliteSoldier(minossian).name("Minossian Warrior"));
		register(FactionNpcBuilder.buildLeader(minossian).name("Minossian Bull Golem"));
		register(FactionNpcBuilder.buildEliteLeader(minossian).name("Minossian Chief"));
		register(FactionNpcBuilder.buildSpellcaster(minossian, 0).name("Minossian Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(minossian, 1).name("Minossian Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:smoke_bomb"), Identifier.parse("ebwizardry:dart"), Identifier.parse("ebwizardry:poison_bomb"), Identifier.parse("ebwizardry:snare"))));
		register(FactionNpcBuilder.buildSpellcaster(minossian, 2).name("Minossian Water Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:snare"), Identifier.parse("ebwizardry:fireball"), Identifier.parse("ebwizardry:summon_skeleton"))));
		register(FactionNpcBuilder.buildSpellcaster(minossian, 3).name("Minossian Fire Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:snare"), Identifier.parse("ebwizardry:cobwebs"), Identifier.parse("ebwizardry:poison"), Identifier.parse("ebwizardry:spider_swarm"))));
		register(FactionNpcBuilder.buildSpellcaster(minossian, 4).name("Minossian Archi Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:lightning_web"), Identifier.parse("ebwizardry:entrapment"), Identifier.parse("ebwizardry:greater_ward"), Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:summon_shadow_wraith"), Identifier.parse("ebwizardry:curse_of_undeath"))));
		register(FactionNpcBuilder.buildPriest(minossian).name("Minossian Priest"));

		var monster = FactionNpcBuilder.factionBuilder("monster");
		register(FactionNpcBuilder.buildSoldier(monster).name("Horrible Monster"));
		register(FactionNpcBuilder.buildEliteSoldier(monster).name("Savage Monster"));
		register(FactionNpcBuilder.buildLeader(monster).name("Ravenous Monster"));
		register(FactionNpcBuilder.buildEliteLeader(monster).name("Horrific Monster"));

		var nogg = FactionNpcBuilder.factionBuilder("nogg");
		register(FactionNpcBuilder.buildSoldier(nogg).name("Nogg Militiaman"));
		register(FactionNpcBuilder.buildEliteSoldier(nogg).name("Nogg Adventurer"));
		register(FactionNpcBuilder.buildArcher(nogg).name("Nogg Forester"));
		register(FactionNpcBuilder.buildEliteArcher(nogg).name("Nogg Archer"));
		register(FactionNpcBuilder.buildCavalry(nogg).name("Nogg Knight"));
		register(FactionNpcBuilder.buildSiegeEngineer(nogg).name("Nogg Tinkerer"));
		register(FactionNpcBuilder.buildPriest(nogg).name("Nogg Healer"));
		register(FactionNpcBuilder.buildFemaleCivilian(nogg).name("Nogg Woman"));
		register(FactionNpcBuilder.buildMountedArcher(nogg).name("Nogg Retainer"));
		register(FactionNpcBuilder.buildLeader(nogg).name("Nogg Captain"));
		register(FactionNpcBuilder.buildEliteLeader(nogg).name("Nogg Lord"));
		register(FactionNpcBuilder.buildBard(nogg).name("Nogg Songsmith"));
		register(FactionNpcBuilder.buildTrader(nogg).name("Nogg Fairtrader"));
		register(FactionNpcBuilder.buildMaleCivilian(nogg).name("Nogg Man"));

		var norska = FactionNpcBuilder.factionBuilder("norska");
		register(FactionNpcBuilder.buildSoldier(norska).name("Norska Warrior"));
		register(FactionNpcBuilder.buildEliteSoldier(norska).name("Norska Berserker"));
		register(FactionNpcBuilder.buildCavalry(norska).name("Norska Bear Master")
				.simpleMount(EntityTypes.POLAR_BEAR));
		register(FactionNpcBuilder.buildLeader(norska).name("Norska Jarl"));
		register(FactionNpcBuilder.buildEliteLeader(norska).name("Norska Blood Jarl"));
		register(FactionNpcBuilder.buildFemaleCivilian(norska).name("Norska Matron"));
		register(FactionNpcBuilder.buildSpellcaster(norska, 0).name("Norska Runecaster")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(norska, 1).name("Norska Runecaster")
				.spells(Set.of(Identifier.parse("ebwizardry:fire_sigil"), Identifier.parse("ebwizardry:frost_sigil"), Identifier.parse("ebwizardry:ironflesh"), Identifier.parse("ebwizardry:ring_of_fire"), Identifier.parse("ebwizardry:snare"), Identifier.parse("ebwizardry:font_of_vitality"))));
		register(FactionNpcBuilder.buildSpellcaster(norska, 2).name("Norska Seidhr")
				.spells(Set.of(Identifier.parse("ebwizardry:whirlwind"), Identifier.parse("ebwizardry:tornado"), Identifier.parse("ebwizardry:font_of_vitality"), Identifier.parse("ebwizardry:greater_ward"))));
		register(FactionNpcBuilder.buildSpellcaster(norska, 3).name("Norska Goddi")
				.spells(Set.of(Identifier.parse("ebwizardry:arc"), Identifier.parse("ebwizardry:ironflesh"), Identifier.parse("ebwizardry:thunderstorm"), Identifier.parse("ebwizardry:lightning_bolt"), Identifier.parse("ebwizardry:lightning_hammer"))));
		register(FactionNpcBuilder.buildSpellcaster(norska, 4).name("Norska Varulfur")
				.spells(Set.of(Identifier.parse("ebwizardry:fireskin"))));
		register(FactionNpcBuilder.buildArcher(norska).name("Norska Archer"));
		register(FactionNpcBuilder.buildEliteArcher(norska).name("Norska Swiftshooter"));
		register(FactionNpcBuilder.buildMountedArcher(norska).name("Norska Raider"));
		register(FactionNpcBuilder.buildSiegeEngineer(norska).name("Norska Floki"));
		register(FactionNpcBuilder.buildPriest(norska).name("Norska Rune Priest"));
		register(FactionNpcBuilder.buildBard(norska).name("Norska Saga Teller"));
		register(FactionNpcBuilder.buildTrader(norska).name("Norska Trader"));
		register(FactionNpcBuilder.buildMaleCivilian(norska).name("Norska Farmer"));

		var orc = FactionNpcBuilder.factionBuilder("orc");
		register(FactionNpcBuilder.buildSoldier(orc).name("Orc"));
		register(FactionNpcBuilder.buildEliteSoldier(orc).name("Orc Uruk"));
		register(FactionNpcBuilder.buildArcher(orc).name("Orc Arrow lobber"));
		register(FactionNpcBuilder.buildCavalry(orc).name("Orc Warlord"));
		register(FactionNpcBuilder.buildMountedArcher(orc).name("Orc Ravager"));
		register(FactionNpcBuilder.buildLeader(orc).name("Orc Clan Lord"));
		register(FactionNpcBuilder.buildEliteLeader(orc).name("Orc Warlord"));
		register(FactionNpcBuilder.buildPriest(orc).name("Orc Shaman"));
		register(FactionNpcBuilder.buildTrader(orc).name("Orc Cheater"));
		register(FactionNpcBuilder.buildSpellcaster(orc, 0).name("Orc Corrupter")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(orc, 1).name("Orc Corrupter")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"), Identifier.parse("ebwizardry:snare"), Identifier.parse("ebwizardry:whirlwind"), Identifier.parse("ebwizardry:oakflesh"))));
		register(FactionNpcBuilder.buildSpellcaster(orc, 2).name("Orc Stormcaller")
				.spells(Set.of(Identifier.parse("ebwizardry:lightning_arrow"), Identifier.parse("ebwizardry:chain_lightning"), Identifier.parse("ebwizardry:paralysis"), Identifier.parse("ebwizardry:summon_lightning_wraith"), Identifier.parse("ebwizardry:static_aura"))));
		register(FactionNpcBuilder.buildSpellcaster(orc, 3).name("Orc Soulwalker")
				.spells(Set.of(Identifier.parse("ebwizardry:darkness_orb"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:mind_trick"), Identifier.parse("ebwizardry:summon_skeleton"), Identifier.parse("ebwizardry:intimidate"))));
		register(FactionNpcBuilder.buildEliteArcher(orc).name("Orc Lookout"));
		register(FactionNpcBuilder.buildSiegeEngineer(orc).name("Bugbear Bigshot"));
		register(FactionNpcBuilder.buildBard(orc).name("Orc Braggart"));
		register(FactionNpcBuilder.buildFemaleCivilian(orc).name("Orc Breeder"));
		register(FactionNpcBuilder.buildMaleCivilian(orc).name("Orc Runt"));

		var pirate = FactionNpcBuilder.factionBuilder("pirate");
		register(FactionNpcBuilder.buildSoldier(pirate).name("Pirate"));
		register(FactionNpcBuilder.buildArcher(pirate).name("Pirate Bowman"));
		register(FactionNpcBuilder.buildEliteArcher(pirate).name("Pirate Lookout"));
		register(FactionNpcBuilder.buildCavalry(pirate).name("Smuggler Nightrider"));
		register(FactionNpcBuilder.buildMountedArcher(pirate).name("Smuggler Raider"));
		register(FactionNpcBuilder.buildLeader(pirate).name("Pirate Captain"));
		register(FactionNpcBuilder.buildEliteLeader(pirate).name("Pirate Admiral"));
		register(FactionNpcBuilder.buildFemaleCivilian(pirate).name("Pirate Strumpet"));
		register(FactionNpcBuilder.buildSpellcaster(pirate, 0).name("Voodoo Priest")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(pirate, 1).name("Voodoo Zombie Priest")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(pirate, 2).name("Voodoo Bone Priest")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(pirate, 3).name("Voodoo Death Bringer")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(pirate, 4).name("Baron Samedi")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildEliteSoldier(pirate).name("Pirate Ravager"));
		register(FactionNpcBuilder.buildSiegeEngineer(pirate).name("Pirate Gunner"));
		register(FactionNpcBuilder.buildPriest(pirate).name("Pirate Voodoo Healer"));
		register(FactionNpcBuilder.buildBard(pirate).name("Pirate Shantyman"));
		register(FactionNpcBuilder.buildTrader(pirate).name("Smuggler Dealer"));
		register(FactionNpcBuilder.buildMaleCivilian(pirate).name("Pirate Drunkard"));

		var rakshasa = FactionNpcBuilder.factionBuilder("rakshasa");
		register(FactionNpcBuilder.buildEliteSoldier(rakshasa).name("Rakshasa Tiger Warrior"));
		register(FactionNpcBuilder.buildEliteLeader(rakshasa).name("Rakshasa Lord"));
		register(FactionNpcBuilder.buildSpellcaster(rakshasa, 0).name("Rakshasa Mage")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(rakshasa, 1).name("Rakshasa Mage")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(rakshasa, 2).name("Rakshasa Sorcerer")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(rakshasa, 3).name("Rakshasa Warlock")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(rakshasa, 4).name("Rakshasa Demi-God")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));

		var reiksgard = FactionNpcBuilder.factionBuilder("reiksgard");
		register(FactionNpcBuilder.buildEliteSoldier(reiksgard).name("Reiksgard Doppelsoldner"));
		register(FactionNpcBuilder.buildSoldier(reiksgard).name("Reiksgard Soldner"));
		register(FactionNpcBuilder.buildCavalry(reiksgard).name("Reiksgard Reiter"));
		register(FactionNpcBuilder.buildLeader(reiksgard).name("Reiksgard Kapitan"));
		register(FactionNpcBuilder.buildFemaleCivilian(reiksgard).name("Reiksgard Trossfrau"));
		register(FactionNpcBuilder.buildSpellcaster(reiksgard, 0).name("Reiksgard Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(reiksgard, 1).name("Reiksgard Water Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:thunderbolt"), Identifier.parse("ebwizardry:ignite"), Identifier.parse("ebwizardry:freeze"), Identifier.parse("ebwizardry:ward"), Identifier.parse("ebwizardry:snare"), Identifier.parse("ebwizardry:smoke_bomb"))));
		register(FactionNpcBuilder.buildSpellcaster(reiksgard, 2).name("Reiksgard Earth Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"), Identifier.parse("ebwizardry:frost_ray"), Identifier.parse("ebwizardry:flame_ray"), Identifier.parse("ebwizardry:lightning_ray"), Identifier.parse("ebwizardry:iceball"), Identifier.parse("ebwizardry:lightning_arrow"), Identifier.parse("ebwizardry:ward"), Identifier.parse("ebwizardry:oakflesh"))));
		register(FactionNpcBuilder.buildSpellcaster(reiksgard, 3).name("Reiksgard Air Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:arcane_jammer"), Identifier.parse("ebwizardry:fireball"), Identifier.parse("ebwizardry:lightning_disc"), Identifier.parse("ebwizardry:iceball"), Identifier.parse("ebwizardry:greater_fireball"), Identifier.parse("ebwizardry:ice_charge"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:summon_ice_wraith"), Identifier.parse("ebwizardry:summon_lightning_wraith"), Identifier.parse("ebwizardry:oakflesh"), Identifier.parse("ebwizardry:blink"))));
		register(FactionNpcBuilder.buildSpellcaster(reiksgard, 4).name("Reiksgard Fire Wizard")
				.spells(Set.of(Identifier.parse("ebwizardry:ice_statue"), Identifier.parse("ebwizardry:arcane_jammer"), Identifier.parse("ebwizardry:ring_of_fire"), Identifier.parse("ebwizardry:blizzard"), Identifier.parse("ebwizardry:greater_fireball"), Identifier.parse("ebwizardry:ice_charge"), Identifier.parse("ebwizardry:lightning_disc"), Identifier.parse("ebwizardry:summon_storm_elemental"), Identifier.parse("ebwizardry:summon_phoenix"), Identifier.parse("ebwizardry:summon_ice_giant"), Identifier.parse("ebwizardry:greater_ward"), Identifier.parse("ebwizardry:diamondflesh"), Identifier.parse("ebwizardry:blink"), Identifier.parse("ebwizardry:banish"), Identifier.parse("ebwizardry:paralysis"), Identifier.parse("ebwizardry:decoy"))));
		register(FactionNpcBuilder.buildArcher(reiksgard).name("Reiksgard Archer"));
		register(FactionNpcBuilder.buildEliteArcher(reiksgard).name("Elite Reiksgard Sentry"));
		register(FactionNpcBuilder.buildMountedArcher(reiksgard).name("Reiksgard Borderer"));
		register(FactionNpcBuilder.buildEliteLeader(reiksgard).name("Reiksgard Edelman"));
		register(FactionNpcBuilder.buildSiegeEngineer(reiksgard).name("Reiksgard Cannoneer"));
		register(FactionNpcBuilder.buildPriest(reiksgard).name("Reiksgard Priest"));
		register(FactionNpcBuilder.buildBard(reiksgard).name("Reiksgard Drummer"));
		register(FactionNpcBuilder.buildTrader(reiksgard).name("Reiksgard Trader"));
		register(FactionNpcBuilder.buildMaleCivilian(reiksgard).name("Reiksgard Trossmann"));

		var sarkonid = FactionNpcBuilder.factionBuilder("sarkonid");
		register(FactionNpcBuilder.buildSoldier(sarkonid).name("Sarkonid Warrior"));
		register(FactionNpcBuilder.buildEliteSoldier(sarkonid).name("Sarkonid Palace Guard"));
		register(FactionNpcBuilder.buildCavalry(sarkonid).name("Sarkonid Knight"));
		register(FactionNpcBuilder.buildLeader(sarkonid).name("Sarkonid Warlord"));
		register(FactionNpcBuilder.buildEliteLeader(sarkonid).name("Sarkonid Noble"));
		register(FactionNpcBuilder.buildFemaleCivilian(sarkonid).name("Sarkonid woman"));
		register(FactionNpcBuilder.buildSpellcaster(sarkonid, 0).name("Sarkonid Spellcaster")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(sarkonid, 1).name("Sarkonid Magician")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(sarkonid, 2).name("Sarkonid Conjurer")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(sarkonid, 3).name("Sarkonid Sorcerer")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(sarkonid, 4).name("Sarkonid Archimagi")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildArcher(sarkonid).name("Sarkonid Archer"));
		register(FactionNpcBuilder.buildEliteArcher(sarkonid).name("Sarkonid Guard"));
		register(FactionNpcBuilder.buildMountedArcher(sarkonid).name("Sarkonid Horse Archer"));
		register(FactionNpcBuilder.buildSiegeEngineer(sarkonid).name("Sarkonid Cannoneer"));
		register(FactionNpcBuilder.buildPriest(sarkonid).name("Sarkonid Fire Priest"));
		register(FactionNpcBuilder.buildBard(sarkonid).name("Sarkonid Storyteller"));
		register(FactionNpcBuilder.buildTrader(sarkonid).name("Sarkonid Bazaari"));
		register(FactionNpcBuilder.buildMaleCivilian(sarkonid).name("Sarkonid man"));

		var sealsker = FactionNpcBuilder.factionBuilder("sealsker");
		register(FactionNpcBuilder.buildSoldier(sealsker).name("Sealsker Walrusser"));
		register(FactionNpcBuilder.buildEliteSoldier(sealsker).name("Sealsker Harpooner"));
		register(FactionNpcBuilder.buildEliteArcher(sealsker).name("Sealsker Lookout"));
		register(FactionNpcBuilder.buildLeader(sealsker).name("Sealsker Chieftain"));
		register(FactionNpcBuilder.buildEliteLeader(sealsker).name("Sealsker Snow Fox"));
		register(FactionNpcBuilder.buildPriest(sealsker).name("Sealsker Shaman"));
		register(FactionNpcBuilder.buildFemaleCivilian(sealsker).name("Sealsker Huntress"));
		register(FactionNpcBuilder.buildSpellcaster(sealsker, 0).name("Sealsker Magician")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(sealsker, 1).name("Sealsker Magician")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(sealsker, 2).name("Sealsker Magician")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(sealsker, 3).name("Sealsker Magician")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(sealsker, 4).name("Sealsker Magician")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildArcher(sealsker).name("Sealsker Hunter"));
		register(FactionNpcBuilder.buildTrader(sealsker).name("Sealsker Gatherer"));
		register(FactionNpcBuilder.buildMaleCivilian(sealsker).name("Sealsker Fisher"));

		var shakayana = FactionNpcBuilder.factionBuilder("shakayana");
		register(FactionNpcBuilder.buildSoldier(shakayana).name("Shakayana Warrior"));
		register(FactionNpcBuilder.buildEliteSoldier(shakayana).name("Shakayana Palace Guard"));
		register(FactionNpcBuilder.buildCavalry(shakayana).name("Shakayana Noble"));
		register(FactionNpcBuilder.buildLeader(shakayana).name("Shakayana Warlord"));
		register(FactionNpcBuilder.buildEliteLeader(shakayana).name("Shakayana King"));
		register(FactionNpcBuilder.buildFemaleCivilian(shakayana).name("Shakayana woman"));
		register(FactionNpcBuilder.buildSpellcaster(shakayana, 0).name("Shakayana Magi")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(shakayana, 1).name("Shakayana Air Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(shakayana, 2).name("Shakayana Earth Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(shakayana, 3).name("Shakayana Water Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(shakayana, 4).name("Shakayana Fire Magi")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildArcher(shakayana).name("Shakayana Archer"));
		register(FactionNpcBuilder.buildEliteArcher(shakayana).name("Shakayana Guard"));
		register(FactionNpcBuilder.buildMountedArcher(shakayana).name("Shakayana Swift Rider"));
		register(FactionNpcBuilder.buildSiegeEngineer(shakayana).name("Shakayana Cannoneer"));
		register(FactionNpcBuilder.buildPriest(shakayana).name("Shakayana Brahma"));
		register(FactionNpcBuilder.buildBard(shakayana).name("Shakayana Harpist"));
		register(FactionNpcBuilder.buildTrader(shakayana).name("Shakayana Merchant"));
		register(FactionNpcBuilder.buildMaleCivilian(shakayana).name("Shakayana man"));

		var smingol = FactionNpcBuilder.factionBuilder("smingol");
		register(FactionNpcBuilder.buildEliteSoldier(smingol).name("Smingol Mangudai"));
		register(FactionNpcBuilder.buildSoldier(smingol).name("Smingol Warrior"));
		register(FactionNpcBuilder.buildCavalry(smingol).name("Smingol Noble"));
		register(FactionNpcBuilder.buildLeader(smingol).name("Smingol Warlord"));
		register(FactionNpcBuilder.buildPriest(smingol).name("Smingol Priest"));
		register(FactionNpcBuilder.buildFemaleCivilian(smingol).name("Smingol woman"));
		register(FactionNpcBuilder.buildSpellcaster(smingol, 0).name("Smingol Magus")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(smingol, 1).name("Smingol Magus")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(smingol, 2).name("Smingol Lesser Magus")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(smingol, 3).name("Smingol Spellcaster")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(smingol, 4).name("Smingol Great Spellcaster")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildArcher(smingol).name("Smingol Archer"));
		register(FactionNpcBuilder.buildEliteArcher(smingol).name("Smingol Lookout"));
		register(FactionNpcBuilder.buildMountedArcher(smingol).name("Smingol Raider"));
		register(FactionNpcBuilder.buildEliteLeader(smingol).name("Smingol Khan"));
		register(FactionNpcBuilder.buildSiegeEngineer(smingol).name("Smingol Cannoneer"));
		register(FactionNpcBuilder.buildBard(smingol).name("Smingol Throat Singer"));
		register(FactionNpcBuilder.buildTrader(smingol).name("Smingol Trader"));
		register(FactionNpcBuilder.buildMaleCivilian(smingol).name("Smingol man"));

		var undead = FactionNpcBuilder.factionBuilder("undead");
		register(FactionNpcBuilder.buildSoldier(undead).name("Undead Zombie"));
		register(FactionNpcBuilder.buildEliteSoldier(undead).name("Undead Spectre"));
		register(FactionNpcBuilder.buildArcher(undead).name("Undead Skeleton"));
		register(FactionNpcBuilder.buildEliteArcher(undead).name("Undead Lich"));
		register(FactionNpcBuilder.buildCavalry(undead).name("Undead Wraith Rider")
				.simpleMount(EntityTypes.SKELETON_HORSE));
		register(FactionNpcBuilder.buildMountedArcher(undead).name("Undead Ghost Rider")
				.simpleMount(EntityTypes.SKELETON_HORSE));
		register(FactionNpcBuilder.buildLeader(undead).name("Undead Death Knight"));
		register(FactionNpcBuilder.buildEliteLeader(undead).name("Undead Liche Lord"));
		register(FactionNpcBuilder.buildSiegeEngineer(undead).name("Undead Death Sender"));
		register(FactionNpcBuilder.buildPriest(undead).name("Undead Liche"));
		register(FactionNpcBuilder.buildBard(undead).name("Banshee"));
		register(FactionNpcBuilder.buildTrader(undead).name("Undead Death Bargainer"));
		register(FactionNpcBuilder.buildSpellcaster(undead, 0).name("Undead Skull Lord")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(undead, 1).name("Undead Summoner")
				.spells(Set.of(Identifier.parse("ebwizardry:lightning_arrow"), Identifier.parse("ebwizardry:summon_zombie"), Identifier.parse("ebwizardry:summon_skeleton"))));
		register(FactionNpcBuilder.buildSpellcaster(undead, 2).name("Undead Necromancer")
				.spells(Set.of(Identifier.parse("ebwizardry:wither"), Identifier.parse("ebwizardry:poison"), Identifier.parse("ebwizardry:reversal"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_zombie"), Identifier.parse("ebwizardry:summon_skeleton"))));
		register(FactionNpcBuilder.buildSpellcaster(undead, 3).name("Undead Liche")
				.spells(Set.of(Identifier.parse("ebwizardry:darkness_orb"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:decay"), Identifier.parse("ebwizardry:blink"), Identifier.parse("ebwizardry:summon_wither_skeleton"))));
		register(FactionNpcBuilder.buildSpellcaster(undead, 4).name("Liche Master")
				.spells(Set.of(Identifier.parse("ebwizardry:darkness_orb"), Identifier.parse("ebwizardry:wither_skull"), Identifier.parse("ebwizardry:decay"), Identifier.parse("ebwizardry:summon_skeleton_legion"), Identifier.parse("ebwizardry:summon_shadow_wraith"))));

		var vampire = FactionNpcBuilder.factionBuilder("vampire");
		register(FactionNpcBuilder.buildSoldier(vampire).name("Frankenstein Monster"));
		register(FactionNpcBuilder.buildEliteSoldier(vampire).name("Vampire Bride"));
		register(FactionNpcBuilder.buildArcher(vampire).name("Vampire Szygany Guard"));
		register(FactionNpcBuilder.buildEliteArcher(vampire).name("Vampire Szygany Watcher"));
		register(FactionNpcBuilder.buildCavalry(vampire).name("Vampire Death Dealer"));
		register(FactionNpcBuilder.buildMountedArcher(vampire).name("Vampire Szygany Blood Hunter"));
		register(FactionNpcBuilder.buildLeader(vampire).name("Vampire Nosferatu"));
		register(FactionNpcBuilder.buildEliteLeader(vampire).name("Vampire Drakul"));
		register(FactionNpcBuilder.buildSiegeEngineer(vampire).name("Vampire Szygany Warcrafter"));
		register(FactionNpcBuilder.buildPriest(vampire).name("Vampire Blood Priest"));
		register(FactionNpcBuilder.buildTrader(vampire).name("Vampire Blood Bargainer"));
		register(FactionNpcBuilder.buildFemaleCivilian(vampire).name("Vampire Blood Slave"));
		register(FactionNpcBuilder.buildMaleCivilian(vampire).name("Vampire Thrall"));
		register(FactionNpcBuilder.buildSpellcaster(vampire, 0).name("Vampire Strigoi")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(vampire, 1).name("Vampire Strigoi")
				.spells(Set.of(Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:invisibility"), Identifier.parse("ebwizardry:blink"))));
		register(FactionNpcBuilder.buildSpellcaster(vampire, 2).name("Vampire Mesmerist")
				.spells(Set.of(Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:blink"), Identifier.parse("ebwizardry:decoy"), Identifier.parse("ebwizardry:oakflesh"))));
		register(FactionNpcBuilder.buildSpellcaster(vampire, 3).name("Vampire Blood Mage")
				.spells(Set.of(Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:ironflesh"), Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:font_of_vitality"))));
		register(FactionNpcBuilder.buildSpellcaster(vampire, 4).name("Vampire Ancient")
				.spells(Set.of(Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:diamondflesh"), Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:font_of_vitality"))));

		var vyncan = FactionNpcBuilder.factionBuilder("vyncan");
		register(FactionNpcBuilder.buildSoldier(vyncan).name("Vyncan Warrior"));
		register(FactionNpcBuilder.buildEliteSoldier(vyncan).name("Vyncan Blood Warrior"));
		register(FactionNpcBuilder.buildEliteArcher(vyncan).name("Vyncan Guard"));
		register(FactionNpcBuilder.buildLeader(vyncan).name("Vyncan Summoned Beast"));
		register(FactionNpcBuilder.buildPriest(vyncan).name("Vyncan Priest"));
		register(FactionNpcBuilder.buildFemaleCivilian(vyncan).name("Vyncan Woman"));
		register(FactionNpcBuilder.buildSpellcaster(vyncan, 0).name("Vyncan Spellcaster")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(vyncan, 1).name("Vyncan Spellweaver")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(vyncan, 2).name("Vyncan Spellbinder")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(vyncan, 3).name("Vyncan Spellcharmer")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(vyncan, 4).name("Vyncan Spellmaster")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildArcher(vyncan).name("Vyncan Archer"));
		register(FactionNpcBuilder.buildEliteLeader(vyncan).name("Vyncan Chieftain"));
		register(FactionNpcBuilder.buildTrader(vyncan).name("Vyncan Maiden"));
		register(FactionNpcBuilder.buildMaleCivilian(vyncan).name("Vyncan Slave"));

		var witchbane = FactionNpcBuilder.factionBuilder("witchbane");
		register(FactionNpcBuilder.buildSoldier(witchbane).name("Witchbane Spearman"));
		register(FactionNpcBuilder.buildEliteSoldier(witchbane).name("Witchbane Sergeant"));
		register(FactionNpcBuilder.buildCavalry(witchbane).name("Witchbane Knight"));
		register(FactionNpcBuilder.buildLeader(witchbane).name("Witchbane Master"));
		register(FactionNpcBuilder.buildEliteLeader(witchbane).name("Witchbane Grandmaster"));
		register(FactionNpcBuilder.buildSiegeEngineer(witchbane).name("Witchbane Artificier"));
		register(FactionNpcBuilder.buildPriest(witchbane).name("Witchbane Priest"));
		register(FactionNpcBuilder.buildFemaleCivilian(witchbane).name("Witchbane Nun"));
		register(FactionNpcBuilder.buildArcher(witchbane).name("Witchbane Archer"));
		register(FactionNpcBuilder.buildEliteArcher(witchbane).name("Witchbane Sentry"));
		register(FactionNpcBuilder.buildMountedArcher(witchbane).name("Witchbane Retainer"));
		register(FactionNpcBuilder.buildBard(witchbane).name("Witchbane Hymn Singer"));
		register(FactionNpcBuilder.buildTrader(witchbane).name("Witchbane Trader"));
		register(FactionNpcBuilder.buildMaleCivilian(witchbane).name("Witchbane Monk"));

		var wizardly = FactionNpcBuilder.factionBuilder("wizardly");
		register(FactionNpcBuilder.buildSoldier(wizardly).name("Wizardly Guard"));
		register(FactionNpcBuilder.buildEliteSoldier(wizardly).name("Wizardly Guardian"));
		register(FactionNpcBuilder.buildArcher(wizardly).name("Wizardly Archer"));
		register(FactionNpcBuilder.buildLeader(wizardly).name("Wizardly Teacher"));
		register(FactionNpcBuilder.buildEliteLeader(wizardly).name("Wizardly Groundkeeper"));
		register(FactionNpcBuilder.buildPriest(wizardly).name("Wizardly Healer"));
		register(FactionNpcBuilder.buildFemaleCivilian(wizardly).name("Wizardly Girl Student"));
		register(FactionNpcBuilder.buildMaleCivilian(wizardly).name("Wizardly Boy Student"));
		register(FactionNpcBuilder.buildSpellcaster(wizardly, 0).name("Wizardly Spellcaster")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(wizardly, 1).name("Wizardly Spell Teacher")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(wizardly, 2).name("Wizardly Spell Master")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(wizardly, 3).name("Wizardly Spell Binder")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(wizardly, 4).name("Wizardly Archimage")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildEliteArcher(wizardly).name("Wizardly Sentinel"));
		register(FactionNpcBuilder.buildSiegeEngineer(wizardly).name("Wizardly Artificier"));
		register(FactionNpcBuilder.buildBard(wizardly).name("Wizardly Spellsinger"));
		register(FactionNpcBuilder.buildTrader(wizardly).name("Wizardly Apprentice"));

		var xoltec = FactionNpcBuilder.factionBuilder("xoltec");
		register(FactionNpcBuilder.buildSoldier(xoltec).name("Xoltec Spearman"));
		register(FactionNpcBuilder.buildEliteSoldier(xoltec).name("Xoltec Jaguar Knight"));
		register(FactionNpcBuilder.buildEliteArcher(xoltec).name("Xoltec Eagle Knight"));
		register(FactionNpcBuilder.buildCavalry(xoltec).name("Xoltec Temple Guard")
				.simpleMount(EntityTypes.LLAMA));
		register(FactionNpcBuilder.buildMountedArcher(xoltec).name("Xoltec Falcon Knight")
				.simpleMount(EntityTypes.LLAMA));
		register(FactionNpcBuilder.buildLeader(xoltec).name("Xoltec Warlord"));
		register(FactionNpcBuilder.buildEliteLeader(xoltec).name("Xoltec Noble"));
		register(FactionNpcBuilder.buildPriest(xoltec).name("Xoltec Heart-Reaper"));
		register(FactionNpcBuilder.buildFemaleCivilian(xoltec).name("Xoltec Matron"));
		register(FactionNpcBuilder.buildSpellcaster(xoltec, 0).name("Xoltec Demonist")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(xoltec, 1).name("Heart ripper")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(xoltec, 2).name("Sacrificer")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(xoltec, 3).name("Soul Ripper")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(xoltec, 4).name("Demon Master")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildArcher(xoltec).name("Xoltec Archer"));
		register(FactionNpcBuilder.buildSiegeEngineer(xoltec).name("Xoltec Artificier"));
		register(FactionNpcBuilder.buildBard(xoltec).name("Xoltec Codex Keeper"));
		register(FactionNpcBuilder.buildTrader(xoltec).name("Xoltec Trader"));
		register(FactionNpcBuilder.buildMaleCivilian(xoltec).name("Xoltec Slave"));

		var zamurai = FactionNpcBuilder.factionBuilder("zamurai");
		register(FactionNpcBuilder.buildSoldier(zamurai).name("Zamurai Warrior"));
		register(FactionNpcBuilder.buildEliteSoldier(zamurai).name("Zamurai Gem Warrior"));
		register(FactionNpcBuilder.buildCavalry(zamurai).name("Zamurai Noble"));
		register(FactionNpcBuilder.buildLeader(zamurai).name("Zamurai Warlord"));
		register(FactionNpcBuilder.buildEliteLeader(zamurai).name(" Zamurai Shogun"));
		register(FactionNpcBuilder.buildFemaleCivilian(zamurai).name("Zamurai woman"));
		register(FactionNpcBuilder.buildSpellcaster(zamurai, 0).name("Zamurai Sorceror")
				.spells(Set.of()));
		register(FactionNpcBuilder.buildSpellcaster(zamurai, 1).name("Zamurai Spellcaster")
				.spells(Set.of(Identifier.parse("ebwizardry:fireball"))));
		register(FactionNpcBuilder.buildSpellcaster(zamurai, 2).name("Zamurai Spellbinder")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"))));
		register(FactionNpcBuilder.buildSpellcaster(zamurai, 3).name("Zamurai Spellbreaker")
				.spells(Set.of(Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:life_drain"), Identifier.parse("ebwizardry:summon_blaze"))));
		register(FactionNpcBuilder.buildSpellcaster(zamurai, 4).name("Zamurai Spellmaster")
				.spells(Set.of(Identifier.parse("ebwizardry:curse_of_enfeeblement"), Identifier.parse("ebwizardry:firebolt"), Identifier.parse("ebwizardry:summon_blaze"), Identifier.parse("ebwizardry:fireskin"), Identifier.parse("ebwizardry:ring_of_fire"))));
		register(FactionNpcBuilder.buildArcher(zamurai).name("Zamurai Archer"));
		register(FactionNpcBuilder.buildEliteArcher(zamurai).name("Zamurai Guard"));
		register(FactionNpcBuilder.buildMountedArcher(zamurai).name("Zamurai Retainer"));
		register(FactionNpcBuilder.buildSiegeEngineer(zamurai).name("Zamurai Artificier"));
		register(FactionNpcBuilder.buildPriest(zamurai).name("Zamurai Priest"));
		register(FactionNpcBuilder.buildBard(zamurai).name("Zamurai Bard"));
		register(FactionNpcBuilder.buildTrader(zamurai).name("Zamurai Trader"));
		register(FactionNpcBuilder.buildMaleCivilian(zamurai).name("Zamurai man"));

		var zimba = FactionNpcBuilder.factionBuilder("zimba");
		register(FactionNpcBuilder.buildSoldier(zimba).name("Zimba Warrior"));
		register(FactionNpcBuilder.buildEliteSoldier(zimba).name("Zimba Lionheart"));
		register(FactionNpcBuilder.buildCavalry(zimba).name("Zimba Hero"));
		register(FactionNpcBuilder.buildLeader(zimba).name("Zimba Chief"));
		register(FactionNpcBuilder.buildPriest(zimba).name("Zimba Witchdoctor"));
		register(FactionNpcBuilder.buildTrader(zimba).name("Zimba Haggler"));
		register(FactionNpcBuilder.buildFemaleCivilian(zimba).name("Zimba Woman"));
		register(FactionNpcBuilder.buildArcher(zimba).name("Zimba Bowman"));
		register(FactionNpcBuilder.buildEliteArcher(zimba).name("Zimba Lookout"));
		register(FactionNpcBuilder.buildMountedArcher(zimba).name("Zimba Scout"));
		register(FactionNpcBuilder.buildEliteLeader(zimba).name("Zimba King"));
		register(FactionNpcBuilder.buildSiegeEngineer(zimba).name("Zimba Farshooter"));
		register(FactionNpcBuilder.buildBard(zimba).name("Zimba Chanter"));
		register(FactionNpcBuilder.buildMaleCivilian(zimba).name("Zimba Man"));
	}

	private void register(FactionNpcBuilder builder) {
		builders.add(builder);
	}

	@Override
	public @NonNull Iterator<FactionNpcBuilder> iterator() {
		return builders.iterator();
	}
}
