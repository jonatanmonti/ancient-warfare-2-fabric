package io.github.steaf23.ancientwarfare.client.core.registry;

import io.github.steaf23.ancientwarfare.client.structure.editor.StakeRenderer;
import io.github.steaf23.ancientwarfare.client.structure.editor.StatueRenderer;
import io.github.steaf23.ancientwarfare.client.structure.scanner.ScannerRenderer;
import io.github.steaf23.ancientwarfare.client.structure.gui.render.block.factionbanner.ProtectionFlagRenderer;
import io.github.steaf23.ancientwarfare.client.structure.builder.StructureBuilderRenderer;
import io.github.steaf23.ancientwarfare.client.structure.render.CoffinRenderer;
import io.github.steaf23.ancientwarfare.client.structure.render.SoundBlockRenderer;
import io.github.steaf23.ancientwarfare.structure.block.decor.AWDecorBlocks;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import java.util.List;
import java.util.Map;
import io.github.steaf23.ancientwarfare.client.automation.warehouse.StockSignRenderer;
import io.github.steaf23.ancientwarfare.client.automation.render.MachineModels;
import io.github.steaf23.ancientwarfare.client.automation.render.MachineRenderer;
import io.github.steaf23.ancientwarfare.client.worksite.core.WorksiteBlockEntityRenderer;
import io.github.steaf23.ancientwarfare.client.npc.render.block.TownHallBlockEntityRenderer;
import io.github.steaf23.ancientwarfare.client.structure.gui.render.block.AdvancedSpawnerBlockEntityRenderer;
import io.github.steaf23.ancientwarfare.client.structure.gui.render.block.factionbanner.FactionBannerRenderer;
import io.github.steaf23.ancientwarfare.client.structure.gui.render.block.InvalidConversionBlockRenderer;
import io.github.steaf23.ancientwarfare.client.structure.gui.render.block.WardedBlockEntityRenderer;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class AWBlockEntityRenderers {

	public static void initialize() {
		BlockEntityRenderers.register(AWBlockEntities.INVALID_CONVERSION, InvalidConversionBlockRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.TOWN_HALL, TownHallBlockEntityRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.ANIMAL_FARM, WorksiteBlockEntityRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.CROP_FARM, WorksiteBlockEntityRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.TREE_FARM, WorksiteBlockEntityRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.FRUIT_FARM, WorksiteBlockEntityRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.FISH_FARM, WorksiteBlockEntityRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.QUARRY, WorksiteBlockEntityRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.TORQUE_SHAFT, MachineRenderer.of(MachineModels.SHAFT, false));
		BlockEntityRenderers.register(AWBlockEntities.TORQUE_JUNCTION, MachineRenderer.of(MachineModels.JUNCTION, false));
		BlockEntityRenderers.register(AWBlockEntities.TORQUE_DISTRIBUTOR, MachineRenderer.of(MachineModels.DISTRIBUTOR, false));
		BlockEntityRenderers.register(AWBlockEntities.FLYWHEEL_CONTROLLER, MachineRenderer.of(MachineModels.FLYWHEEL_CONTROLLER, false));
		BlockEntityRenderers.register(AWBlockEntities.FLYWHEEL_STORAGE, MachineRenderer.of(MachineModels.FLYWHEEL_STORAGE, true));
		BlockEntityRenderers.register(AWBlockEntities.HAND_CRANKED_GENERATOR, MachineRenderer.of(MachineModels.HAND_CRANKED_GENERATOR, false));
		BlockEntityRenderers.register(AWBlockEntities.STIRLING_GENERATOR, MachineRenderer.of(MachineModels.STIRLING_GENERATOR, false));
		BlockEntityRenderers.register(AWBlockEntities.WATERWHEEL_GENERATOR, MachineRenderer.of(MachineModels.WATERWHEEL_GENERATOR, true));
		BlockEntityRenderers.register(AWBlockEntities.WINDMILL_GENERATOR, MachineRenderer.of(MachineModels.WINDMILL_GENERATOR, false));
		BlockEntityRenderers.register(AWBlockEntities.WINDMILL_BLADE, MachineRenderer.of(MachineModels.WINDMILL_BLADE, true));
		BlockEntityRenderers.register(AWBlockEntities.WAREHOUSE_CONTROL, WorksiteBlockEntityRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.WAREHOUSE_STOCK_VIEWER, StockSignRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.WAREHOUSE_STOCK_LINKER, StockSignRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.WARDED_BLOCK, WardedBlockEntityRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.ADVANCED_SPAWNER, AdvancedSpawnerBlockEntityRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.SOUND_BLOCK, SoundBlockRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.COFFIN, _ -> new CoffinRenderer());
		BlockEntityRenderers.register(AWBlockEntities.FACTION_BANNER, FactionBannerRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.PROTECTION_FLAG, ProtectionFlagRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.STAKE, StakeRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.STATUE, StatueRenderer::new);
		BlockEntityRenderers.register(AWBlockEntities.SCANNER, _ -> new ScannerRenderer());
		BlockEntityRenderers.register(AWBlockEntities.STRUCTURE_BUILDER, _ -> new StructureBuilderRenderer());
		registerColors();
	}

	/** The cloths and candles of the altars. */
	private static void registerColors() {
		for (Map<DyeColor, Block> blocks : List.of(AWDecorBlocks.ALTAR_CANDLES, AWDecorBlocks.ALTAR_LONG_CLOTHS, AWDecorBlocks.ALTAR_SHORT_CLOTHS)) {
			blocks.forEach((color, block) -> BlockColorRegistry.register(List.of(_ -> 0xff000000 | color.getTextureDiffuseColor()), block));
		}
	}
}
