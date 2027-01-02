package io.github.steaf23.ancientwarfare.client.datagen;

import io.github.steaf23.ancientwarfare.automation.warehouse.StockLinkerBlock;
import io.github.steaf23.ancientwarfare.worksite.core.ActiveWorksiteBlock;
import io.github.steaf23.ancientwarfare.client.automation.render.MachineItemRenderer;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import java.util.Map;
import com.google.gson.JsonObject;
import com.mojang.math.Quadrant;
import io.github.steaf23.ancientwarfare.client.datagen.faction.FactionTintSource;
import io.github.steaf23.ancientwarfare.client.structure.gui.render.block.factionbanner.FactionBannerSpecialRenderer;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationBlock;
import io.github.steaf23.ancientwarfare.core.util.CoinMetal;
import io.github.steaf23.ancientwarfare.structure.block.CoinStackBlock;
import io.github.steaf23.ancientwarfare.structure.item.CoinItem;
import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.color.item.Constant;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TexturedModel;
//?if >1.21.11
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class AWModelProvider extends FabricModelProvider {

	public AWModelProvider(FabricPackOutput output) {
		super(output);

		ModelDatagenHelper.initialize();
	}

	@Override
	public void generateBlockStateModels(BlockModelGenerators blockStateModelGenerator) {
		AncientWarfareBlockModelGenerators blockModels = new AncientWarfareBlockModelGenerators(blockStateModelGenerator);
		blockModels.createAirLikeBlock(AWBlocks.INVALID_CONVERSION, new Material(AncientWarfare.id("block/invalid_conversion")));
		blockModels.registerSimpleFlatItemModel(AWBlocks.INVALID_CONVERSION);
		blockModels.createTrivialBlock(AWBlocks.ADVANCED_SPAWNER, TexturedModel.CUBE_INNER_FACES);
		blockModels.createTrivialBlock(AWBlocks.TOWN_HALL, TexturedModel.CUBE_BOTTOM_TOP);
		// What it hides is drawn instead of it.
		blockModels.createAirLikeBlock(AWBlocks.WARDED_BLOCK, new Material(Identifier.withDefaultNamespace("block/oak_planks")));
		blockModels.createCoinStack();
		for (Block worksite : List.of(AWBlocks.ANIMAL_FARM, AWBlocks.CROP_FARM, AWBlocks.TREE_FARM, AWBlocks.FRUIT_FARM, AWBlocks.FISH_FARM, AWBlocks.QUARRY)) {
			blockModels.createRotatableWorksite(worksite);
		}
		blockModels.createAutoCrafting();
		blockModels.createMachines("torque_shaft", AWBlocks.TORQUE_SHAFTS);
		blockModels.createMachines("torque_junction", AWBlocks.TORQUE_JUNCTIONS);
		blockModels.createMachines("torque_distributor", AWBlocks.TORQUE_DISTRIBUTORS);
		blockModels.createMachines("flywheel_controller", AWBlocks.FLYWHEEL_CONTROLLERS);
		blockModels.createMachines("flywheel_storage", AWBlocks.FLYWHEEL_STORAGES);
		blockModels.createMachine("hand_cranked_generator", TorqueTier.LIGHT, AWBlocks.HAND_CRANKED_GENERATOR);
		blockModels.createMachine("stirling_generator", TorqueTier.MEDIUM, AWBlocks.STIRLING_GENERATOR);
		blockModels.createMachine("waterwheel_generator", TorqueTier.LIGHT, AWBlocks.WATERWHEEL_GENERATOR);
		blockModels.createMachine("windmill_generator", TorqueTier.LIGHT, AWBlocks.WINDMILL_GENERATOR);
		blockModels.createMachine("windmill_blade", TorqueTier.LIGHT, AWBlocks.WINDMILL_BLADE);
		blockModels.createRotatableCube(AWBlocks.WAREHOUSE_CONTROL);
		for (Block storage : AWBlocks.WAREHOUSE_STORAGES.values()) {
			blockModels.createTrivialBlock(storage, TexturedModel.CUBE_BOTTOM_TOP);
		}
		blockModels.createTrivialBlock(AWBlocks.WAREHOUSE_INTERFACE, TexturedModel.CUBE_BOTTOM_TOP);
		blockModels.createSideFrontAlternatingCube(AWBlocks.WAREHOUSE_CRAFTING);
		blockModels.createStockSigns();
		blockModels.createRotatableCube(AWBlocks.MAILBOX);
		blockModels.createTrivialBlock(AWBlocks.CHUNK_LOADER_SIMPLE, TexturedModel.CUBE_BOTTOM_TOP);
		blockModels.createTrivialBlock(AWBlocks.CHUNK_LOADER_DELUXE, TexturedModel.CUBE_BOTTOM_TOP);
		blockModels.createFactionBanner();
		blockModels.createTrivialBlock(AWBlocks.STRUCTURE_BUILDER, TexturedModel.CUBE_BOTTOM_TOP);
		blockModels.createAirLikeBlock(AWBlocks.GATE_PROXY, new Material(Identifier.withDefaultNamespace("block/oak_planks")));
		blockModels.createSideFrontAlternatingCube(AWBlocks.WORKSITE_MARKER);
		blockModels.createSurveyStake(AWBlocks.SURVEY_STAKE);
		blockModels.createResearchStation();
		blockModels.createEngineeringStation();
	}

	@Override
	public void generateItemModels(ItemModelGenerators itemModelGenerator) {
		AncientWarfareItemModelGenerators itemModels = new AncientWarfareItemModelGenerators(itemModelGenerator);
		itemModels.generateFlatItem(AWItems.RESEARCH_BOOK, ModelTemplates.FLAT_ITEM);
		itemModels.generateFlatItem(AWItems.MANUAL, ModelTemplates.FLAT_ITEM);
		itemModels.generateFlatItem(AWItems.STEEL_INGOT, ModelTemplates.FLAT_ITEM);
		itemModels.generateFlatItem(AWItems.TOWN_HALL_KEY_DUMMY, ModelTemplates.FLAT_HANDHELD_ITEM);
		itemModels.generateFlatItem(AWItems.WARD_SEAL, ModelTemplates.FLAT_ITEM);
		itemModels.generateCoinMetalItem(AWItems.COINS);
		itemModels.generateFlatItem(AWItems.SURVEY_KIT, ModelTemplates.FLAT_ITEM);

		for (Item item : List.of(AWItems.RESEARCH_NOTE,
				AWItems.WOODEN_GEAR, AWItems.IRON_GEAR, AWItems.STEEL_GEAR,
				AWItems.WOODEN_BEARINGS, AWItems.IRON_BEARINGS, AWItems.STEEL_BEARINGS,
				AWItems.WOODEN_SHAFT, AWItems.IRON_SHAFT, AWItems.STEEL_SHAFT,
				AWItems.WORK_ORDER, AWItems.COMBAT_ORDER, AWItems.UPKEEP_ORDER, AWItems.ROUTING_ORDER, AWItems.TRADE_ORDER, AWItems.FOOD_BUNDLE)) {
			itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
		}
		for (Item item : List.of(AWItems.WOODEN_HAMMER, AWItems.STONE_HAMMER, AWItems.IRON_HAMMER, AWItems.GOLD_HAMMER, AWItems.DIAMOND_HAMMER,
				AWItems.WOODEN_QUILL, AWItems.STONE_QUILL, AWItems.IRON_QUILL, AWItems.GOLD_QUILL, AWItems.DIAMOND_QUILL,
				AWItems.WOODEN_COMMAND_BATON, AWItems.STONE_COMMAND_BATON, AWItems.IRON_COMMAND_BATON, AWItems.GOLD_COMMAND_BATON, AWItems.DIAMOND_COMMAND_BATON)) {
			itemModels.generateFlatItem(item, ModelTemplates.FLAT_HANDHELD_ITEM);
		}

		for (Item item : AWItems.GATES.values()) {
			itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
		}
		itemModels.generateFlatItem(AWItems.STRUCTURE_BUILDER, ModelTemplates.FLAT_ITEM);
		itemModels.generateFlatItem(AWItems.TOWN_BUILDER, ModelTemplates.FLAT_ITEM);
		itemModels.generateFlatItem(AWItems.STRUCTURE_SCANNER, ModelTemplates.FLAT_ITEM);
		itemModels.generateFlatItem(AWItems.CONSTRUCTION_TOOL, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
		itemModels.generateFlatItem(AWItems.CONSTRUCTION_TOOL_LAKES, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
		itemModels.generateFlatItem(AWItems.SPAWNER_PLACER, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
		itemModels.generateFlatItem(AWItems.LOOT_PLACER, ModelTemplates.FLAT_HANDHELD_ROD_ITEM);
		for (Item item : AWItems.WORKSITE_UPGRADES.values()) {
			itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
		}
		for (Item item : Stream.concat(AWItems.BACKPACKS.stream(), AWItems.INSTRUMENTS.stream()).toList()) {
			itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
		}
		// The models of these were made by hand.
		for (Item item : AWItems.WEAPONS) {
			itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(npcItemModel(item)));
		}
		for (Item item : AWItems.SHIELDS) {
			itemModels.itemModelOutput.accept(item, ItemModelUtils.conditional(ItemModelUtils.isUsingItem(),
					ItemModelUtils.plainModel(npcItemModel(item).withSuffix("_blocking")), ItemModelUtils.plainModel(npcItemModel(item))));
		}

		VehicleItems.all().forEach(item -> itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM));

		itemModels.generatePlayerNpcSpawner();
		itemModels.generateFactionNpcSpawner();
	}

	private static Identifier npcItemModel(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).withPrefix("item/npc/");
	}

	private static class AncientWarfareBlockModelGenerators extends BlockModelGenerators {

		private static TextureMapping workSiteTextureMapping(Block workSite, boolean active) {
			return new TextureMapping()
					.put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(workSite, "_front"))
					.put(TextureSlot.UP, TextureMapping.getBlockTexture(workSite, "_top"))
					.put(TextureSlot.DOWN, TextureMapping.getBlockTexture(workSite, "_bottom"))
					.put(TextureSlot.NORTH, TextureMapping.getBlockTexture(workSite, "_front"))
					.put(TextureSlot.SOUTH, TextureMapping.getBlockTexture(workSite, active ? "_rear" : "_rear_inactive"))
					.put(TextureSlot.WEST, TextureMapping.getBlockTexture(workSite, "_left"))
					.put(TextureSlot.EAST, TextureMapping.getBlockTexture(workSite, "_right"));
		}

		public AncientWarfareBlockModelGenerators(BlockModelGenerators generators) {
			super(generators.blockStateOutput, generators.itemModelOutput, generators.modelOutput);
		}

		public void createRotatableWorksite(Block workSite) {
			Identifier model = ModelTemplates.CUBE.create(workSite, workSiteTextureMapping(workSite, true), modelOutput);
			Identifier inactive = ModelTemplates.CUBE.createWithSuffix(workSite, "_inactive", workSiteTextureMapping(workSite, false), modelOutput);
			blockStateOutput.accept(MultiVariantGenerator.dispatch(workSite)
					.with(createBooleanModelDispatch(ActiveWorksiteBlock.ACTIVE, plainVariant(model), plainVariant(inactive)))
					.with(ROTATION_HORIZONTAL_FACING));
			registerSimpleItemModel(workSite, model);
		}

		public void createRotatableCube(Block block) {
			TextureMapping mapping = workSiteTextureMapping(block, true);
			Identifier model = ModelTemplates.CUBE.create(block, mapping, modelOutput);
			blockStateOutput.accept(MultiVariantGenerator.dispatch(block, plainVariant(model)).with(ROTATION_HORIZONTAL_FACING));
			registerSimpleItemModel(block, model);
		}

		public void createStockSigns() {
			Identifier viewer = AncientWarfare.id("block/warehouse_stock_viewer");
			blockStateOutput.accept(MultiVariantGenerator.dispatch(AWBlocks.WAREHOUSE_STOCK_VIEWER, plainVariant(viewer)).with(ROTATION_HORIZONTAL_FACING));
			registerSimpleItemModel(AWBlocks.WAREHOUSE_STOCK_VIEWER, viewer);
			Identifier linker = AncientWarfare.id("block/warehouse_stock_linker");
			blockStateOutput.accept(MultiVariantGenerator.dispatch(AWBlocks.WAREHOUSE_STOCK_LINKER)
					.with(createBooleanModelDispatch(StockLinkerBlock.LIT, plainVariant(linker.withSuffix("_lit")), plainVariant(linker)))
					.with(ROTATION_HORIZONTAL_FACING));
			registerSimpleItemModel(AWBlocks.WAREHOUSE_STOCK_LINKER, linker);
		}

		public void createSideFrontAlternatingCube(Block block) {
			TextureMapping mapping = new TextureMapping()
					.put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(block, "_front"))
					.put(TextureSlot.UP, TextureMapping.getBlockTexture(block, "_top"))
					.put(TextureSlot.DOWN, TextureMapping.getBlockTexture(block, "_bottom"))
					.put(TextureSlot.NORTH, TextureMapping.getBlockTexture(block, "_front"))
					.put(TextureSlot.SOUTH, TextureMapping.getBlockTexture(block, "_front"))
					.put(TextureSlot.WEST, TextureMapping.getBlockTexture(block, "_side"))
					.put(TextureSlot.EAST, TextureMapping.getBlockTexture(block, "_side"));
			this.blockStateOutput
					.accept(createSimpleBlock(block, plainVariant(ModelTemplates.CUBE.create(block, mapping, this.modelOutput))));
		}

		public void createCoinStack() {
			this.blockStateOutput.accept(MultiVariantGenerator.dispatch(AWBlocks.COIN_STACK)
					.with(PropertyDispatch.initial(CoinStackBlock.METAL, CoinStackBlock.STACK_SIZE)
							.generate((metal, size) -> {
								Identifier id = generateCoinStack(metal, size);

								return variants(
										plainModel(id),
										plainModel(id).withYRot(Quadrant.R90),
										plainModel(id).withYRot(Quadrant.R180),
										plainModel(id).withYRot(Quadrant.R270)
										);
							})));
		}

		public void createSurveyStake(Block block) {
			this.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, plainVariant(AncientWarfare.id("block/survey_stake"))));
		}

		public void createResearchStation() {
			Identifier model = AncientWarfare.id("block/research_station");
			this.blockStateOutput.accept(MultiVariantGenerator.dispatch(AWBlocks.RESEARCH_STATION)
					.with(createBooleanModelDispatch(ResearchStationBlock.HAS_BOOK, plainVariant(model.withSuffix("_has_book")), plainVariant(model)))
					.with(ROTATION_HORIZONTAL_FACING_ALT));
			registerSimpleItemModel(AWBlocks.RESEARCH_STATION, model);
		}

		public void createEngineeringStation() {
			Identifier model = AncientWarfare.id("block/engineering_station");
			this.blockStateOutput.accept(MultiVariantGenerator.dispatch(AWBlocks.ENGINEERING_STATION, plainVariant(model)).with(ROTATION_HORIZONTAL_FACING_ALT));
			registerSimpleItemModel(AWBlocks.ENGINEERING_STATION, model);
		}

		public void createAutoCrafting() {
			Identifier model = AncientWarfare.id("block/auto_crafting");
			blockStateOutput.accept(MultiVariantGenerator.dispatch(AWBlocks.AUTO_CRAFTING, plainVariant(model)).with(ROTATION_HORIZONTAL_FACING_ALT));
			registerSimpleItemModel(AWBlocks.AUTO_CRAFTING, model);
		}

		public void createMachines(String name, Map<TorqueTier, Block> blocks) {
			blocks.forEach((tier, block) -> createMachine(name, tier, block));
		}

		/** For machines with parts that move. The block itself only has particles. */
		public void createMachine(String name, TorqueTier tier, Block block) {
			String particle = tier == TorqueTier.LIGHT ? "minecraft:block/oak_planks" : "minecraft:block/iron_block";
			Identifier model = ModelLocationUtils.getModelLocation(block);
			modelOutput.accept(model, () -> {
				JsonObject textures = new JsonObject();
				textures.addProperty("particle", particle);
				JsonObject json = new JsonObject();
				json.addProperty("parent", "minecraft:block/block");
				json.add("textures", textures);
				return json;
			});
			blockStateOutput.accept(createSimpleBlock(block, plainVariant(model)));
			itemModelOutput.accept(block.asItem(), ItemModelUtils.specialModel(model, new MachineItemRenderer.Unbaked(name, tier)));
		}

		public Identifier generateCoinStack(CoinMetal metal, CoinStackBlock.StackSize size) {
			Identifier modelId = AncientWarfare.id(
					"block/coin_stack/" +
							metal.getSerializedName() + "_" +
							size.getSerializedName());
			Identifier parent = AncientWarfare.id(
					"block/coin_stack_" + size.getSerializedName()
			);

			JsonObject json = new JsonObject();

			json.addProperty("parent", parent.toString());

			JsonObject textures = new JsonObject();
			textures.addProperty("top", "ancientwarfare:block/" + metal.getSerializedName() + "_coin_stack_top");
			textures.addProperty("side", "ancientwarfare:block/" + metal.getSerializedName() + "_coin_stack_side");
			textures.addProperty("side_offset", "ancientwarfare:block/" + metal.getSerializedName() + "_coin_stack_side_offset");
			textures.addProperty("bottom", "ancientwarfare:block/" + metal.getSerializedName() + "_coin_stack_bottom");

			json.add("textures", textures);

			modelOutput.accept(modelId, () -> json);
			return modelId;
		}

		public void createFactionBanner() {
			MultiVariant model = plainVariant(ModelLocationUtils.decorateBlockModelLocation("banner"));
			blockStateOutput.accept(createSimpleBlock(AWBlocks.FACTION_BANNER, model));
			blockStateOutput.accept(createSimpleBlock(AWBlocks.FACTION_WALL_BANNER, model));
			blockStateOutput.accept(createSimpleBlock(AWBlocks.PROTECTION_FLAG, model));
			itemModelOutput.accept(AWItems.PROTECTION_FLAG, ItemModelUtils.specialModel(
					ModelLocationUtils.decorateItemModelLocation("template_banner"),
					BannerRenderer.TRANSFORMATIONS.freeTransformations(0),
					new FactionBannerSpecialRenderer.Unbaked(BannerBlock.AttachmentType.GROUND)));
			itemModelOutput.accept(AWItems.FACTION_BANNER, ItemModelUtils.specialModel(
					ModelLocationUtils.decorateItemModelLocation("template_banner"),
					BannerRenderer.TRANSFORMATIONS.freeTransformations(0),
					new FactionBannerSpecialRenderer.Unbaked(BannerBlock.AttachmentType.GROUND)));
		}
	}

	private static class AncientWarfareItemModelGenerators extends ItemModelGenerators {

		private static final TextureSlot LAYER3 = TextureSlot.create("layer3");
		private static final ModelTemplate FOUR_LAYERED_ITEMS = createTemplate("generated", TextureSlot.LAYER0, TextureSlot.LAYER1, TextureSlot.LAYER2, LAYER3);

		private static ModelTemplate createTemplate(String name, TextureSlot... textureSlots) {
			return new ModelTemplate(Optional.of(Identifier.withDefaultNamespace((String)("item/" + name))), Optional.empty(), textureSlots);
		}

		public AncientWarfareItemModelGenerators(ItemModelGenerators generators) {
			super(generators.itemModelOutput, generators.modelOutput);
		}

		public void generatePlayerNpcSpawner() {
			generateSpawner(AWItems.NPC_SPAWNER, 0xffffffff, "miner", "farmer", "lumberjack", "researcher", "craftsman", "soldier", "commander", "archer", "medic", "engineer",
					"courier", "trader", "priest", "bard", "siege_engineer");
		}

		public void generateFactionNpcSpawner() {
			generateSpawner(AWItems.FACTION_NPC_SPAWNER, 0xffef5757, "soldier", "archer", "commander", "priest", "trader", "civilian_male", "civilian_female", "bard", "siege_engineer", "spellcaster");
		}

		private void generateSpawner(Item item, int topColor, String... icons) {
			List<SelectItemModel.SwitchCase<String>> cases = new ArrayList<>();
			for (String icon : icons) {
				cases.add(new SelectItemModel.SwitchCase<>(List.of(icon), createSpawnerModel(item, "_" + icon, icon, topColor)));
			}
			this.itemModelOutput.accept(item, ItemModelUtils.select(new NpcIconSelectProperty(), cases.getFirst().model(), cases));
		}

		private ItemModel.Unbaked createSpawnerModel(Item item, String suffix, String icon, int topColor) {
			Identifier model = FOUR_LAYERED_ITEMS.create(ModelLocationUtils.getModelLocation(item, suffix),
					new TextureMapping()
							.put(TextureSlot.LAYER0, npcTexture("base"))
							.put(TextureSlot.LAYER1, npcTexture("overlay_bottom"))
							.put(TextureSlot.LAYER2, npcTexture("overlay_top"))
							.put(LAYER3, npcTexture(icon)),
					this.modelOutput);
			return ItemModelUtils.tintedModel(model, new Constant(0xffffffff), new FactionTintSource(), new Constant(topColor));
		}

		//~ if <= 1.21.11 'Material' -> 'Identifier'
		private static Material npcTexture(String name) {
			Identifier id = AncientWarfare.id("item/npc/spawner_" + name);
			//? if <= 1.21.11 {
			/*return id;
			*///?} else
			return new Material(id);
		}

		public void generateTintedItem(Item item, ItemTintSource source) {
			//~ if <= 1.21.11 'Material' -> 'Identifier'
			Material layer = TextureMapping.getItemTexture(item);
			Identifier model = ModelLocationUtils.getModelLocation(item);
			ModelTemplates.FLAT_ITEM.create(model, TextureMapping.layer0(layer), this.modelOutput);
			this.itemModelOutput.accept(item, ItemModelUtils.tintedModel(model, source));
		}

		public void generateCoinMetalItem(CoinItem item) {
			List<SelectItemModel.SwitchCase<CoinMetal>> cases = new ArrayList<>();
			for (CoinMetal metal : CoinMetal.ALL) {
				ItemModel.Unbaked model = ItemModelUtils.plainModel(this.createFlatItemModel(item, "_" + metal.getSerializedName(), ModelTemplates.FLAT_ITEM));
				cases.add(new SelectItemModel.SwitchCase<>(List.of(metal), model));
			}
			this.itemModelOutput.accept(item, ItemModelUtils.select(new CoinMetalSelectProperty(), cases.getFirst().model(), cases));
		}
	}
}
