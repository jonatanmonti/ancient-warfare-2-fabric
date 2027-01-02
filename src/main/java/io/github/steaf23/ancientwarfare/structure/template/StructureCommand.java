package io.github.steaf23.ancientwarfare.structure.template;

import io.github.steaf23.ancientwarfare.structure.scanner.StructureScannerItem;
import io.github.steaf23.ancientwarfare.structure.scanner.ScannerTracker;
import io.github.steaf23.ancientwarfare.structure.scanner.ScanSettings;
import io.github.steaf23.ancientwarfare.structure.level.StructureBoxes;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.GlobalPos;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.CommandPermissionLevels;
import java.util.Map;
import java.util.Comparator;
import net.minecraft.commands.arguments.IntegerArgument;
import io.github.steaf23.ancientwarfare.structure.town.TownBuilderItem;
import io.github.steaf23.ancientwarfare.structure.town.TownBuilder;
import io.github.steaf23.ancientwarfare.structure.town.TownTemplate;
import io.github.steaf23.ancientwarfare.structure.town.TownLibrary;
import io.github.steaf23.ancientwarfare.structure.town.Town;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.steaf23.ancientwarfare.structure.builder.StructureBuilderItem;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;

/** Builds and removes structures, and tells which one is somewhere: /awstructure build|delete|name|nearest|save|town|scannerTp|scannersReexport|showBoundingBoxes|hideBoundingBoxes. */
public class StructureCommand {
	private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(id -> Component.translatableEscape("command.ancientwarfare.structure.unknown", id));
	private static final DynamicCommandExceptionType NOT_SCANNED = new DynamicCommandExceptionType(id -> Component.translatableEscape("command.ancientwarfare.structure.not_scanned", id));
	private static final SimpleCommandExceptionType NOTHING_HERE = new SimpleCommandExceptionType(Component.translatable("command.ancientwarfare.structure.none"));
	private static final SuggestionProvider<CommandSourceStack> ALL = SuggestionProviders.serverOnly((_, _, builder) -> SuggestionContext.suggestResource(StructureLibrary.all().stream().map(StructureHeader::id), builder));
	private static final SuggestionProvider<CommandSourceStack> SCANNED = SuggestionProviders.serverOnly((_, _, builder) -> SuggestionContext.suggestResource(
			StructureLibrary.all().stream().map(StructureHeader::id).filter(id -> id.getPath().startsWith(StructureLibrary.SCANNED)), builder));

	private static final SuggestionProvider<CommandSourceStack> TOWNS = SuggestionProviders.serverOnly((_, _, builder) -> SuggestionContext.suggestResource(TownLibrary.all().stream().map(Map.Entry::getKey), builder));

	private static final SimpleCommandExceptionType NOT_READY = new SimpleCommandExceptionType(Component.translatable("command.ancientwarfare.structure.not_ready"));
	private static final DynamicCommandExceptionType NO_SCANNER = new DynamicCommandExceptionType(name -> Component.translatableEscape("command.ancientwarfare.structure.no_scanner", name));

	public static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> {
			var place = Commands.argument("pos", BlockPosArgument.blockPos()).executes(context -> build(context, Direction.NORTH));
			for (Direction direction : Direction.Plane.HORIZONTAL) {
				place.then(Commands.literal(direction.getSerializedName()).executes(context -> build(context, direction)));
			}
			dispatcher.register(Commands.literal("awstructure")
					.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
					.then(Commands.literal("build").then(Commands.argument("structure", IdentifierArgument.id()).suggests(ALL).then(place)))
					.then(Commands.literal("delete").then(Commands.argument("structure", IdentifierArgument.id()).suggests(SCANNED).executes(StructureCommand::delete)))
					.then(Commands.literal("name").executes(StructureCommand::name))
					.then(Commands.literal("nearest").executes(StructureCommand::nearest))
					.then(Commands.literal("save").executes(context -> save(context, ""))
							.then(Commands.argument("template", StringArgument.greedyString()).executes(context -> save(context, StringArgument.getString(context, "template")))))
					.then(Commands.literal("scannerTp").then(Commands.argument("scanner", StringArgument.greedyString())
							.suggests(SuggestionProviders.serverOnly((_, _, builder) -> SuggestionContext.suggest(ScannerTracker.names(), builder))).executes(StructureCommand::goToScanner)))
					.then(Commands.literal("scannersReexport").executes(context -> exportAll(context, false))
							.then(Commands.argument("reload", BooleanArgument.bool()).executes(context -> exportAll(context, BooleanArgument.getBool(context, "reload")))))
					.then(Commands.literal("showBoundingBoxes").executes(context -> showBoxes(context, true)))
					.then(Commands.literal("hideBoundingBoxes").executes(context -> showBoxes(context, false)))
					.then(Commands.literal("town")
							.then(Commands.literal("nearest").executes(StructureCommand::nearestTown))
							.then(Commands.literal("build").then(Commands.argument("town", IdentifierArgument.id()).suggests(TOWNS)
									.then(Commands.argument("ground", BlockPosArgument.blockPos()).executes(context -> buildTown(context, 0))
											.then(Commands.argument("size", IntegerArgument.integer(3, 24)).executes(context -> buildTown(context, IntegerArgument.getInteger(context, "size")))))))));
		});
	}

	/** With the scanner in the hand, and the name that it has unless there is another one in the command. */
	private static int save(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		ItemStack stack = StructureScannerItem.held(player);
		ScanSettings settings = stack.getOrDefault(AWComponents.SCAN_SETTINGS, ScanSettings.DEFAULT);
		if (!name.isBlank()) {
			settings = new ScanSettings(name, settings.rules());
		}
		if (!StructureScannerItem.save(player, stack, settings)) {
			throw NOT_READY.create();
		}
		return 1;
	}

	private static int goToScanner(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		String name = StringArgument.getString(context, "scanner");
		GlobalPos pos = ScannerTracker.find(name);
		ServerLevel level = pos == null ? null : context.getSource().getServer().getLevel(pos.dimension());
		if (level == null) {
			throw NO_SCANNER.create(name);
		}
		ServerPlayer player = context.getSource().getPlayerOrException();
		player.teleportTo(level, pos.pos().getX() + 0.5, pos.pos().getY() + 1, pos.pos().getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
		return 1;
	}

	private static int exportAll(CommandContext<CommandSourceStack> context, boolean reload) throws CommandSyntaxException {
		int scanners = ScannerTracker.exportAll(context.getSource().getPlayerOrException(), reload);
		context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.structure.scanners", scanners), true);
		return scanners;
	}

	private static int showBoxes(CommandContext<CommandSourceStack> context, boolean show) throws CommandSyntaxException {
		StructureBoxes.show(context.getSource().getPlayerOrException(), show);
		return 1;
	}

	private static int build(CommandContext<CommandSourceStack> context, Direction facing) throws CommandSyntaxException {
		Identifier id = IdentifierArgument.getId(context, "structure");
		BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
		StructureHeader header = StructureLibrary.header(id);
		if (header == null || !StructureBuilderItem.build(context.getSource().getLevel(), StructurePlan.of(header), new StructurePlan.Place(pos, facing))) {
			throw UNKNOWN.create(id);
		}
		context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.structure.built", header.name(), pos.toShortString()), true);
		return 1;
	}

	/** @param size chunks, 0 for the biggest that it can be */
	private static int buildTown(CommandContext<CommandSourceStack> context, int size) throws CommandSyntaxException {
		Identifier id = IdentifierArgument.getId(context, "town");
		BlockPos ground = BlockPosArgument.getBlockPos(context, "ground");
		TownTemplate template = TownLibrary.get(id);
		if (template == null || !TownBuilder.start(context.getSource().getLevel(), TownBuilderItem.area(id, ground, Direction.SOUTH, size == 0 ? template.selection().maxSize() : size))) {
			throw UNKNOWN.create(id);
		}
		context.getSource().sendSuccess(() -> Component.translatable("message.ancientwarfare.town.started", template.name()), true);
		return 1;
	}

	/** Only knows the land that was explored. */
	private static int nearestTown(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		BlockPos from = BlockPos.containing(context.getSource().getPosition());
		Town nearest = StructureMap.get(context.getSource().getLevel()).towns().stream().filter(town -> !town.built())
				.min(Comparator.comparingDouble(town -> town.center().distSqr(from))).orElseThrow(NOTHING_HERE::create);
		context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.structure.nearest", nearest.id().toString(), nearest.center().toShortString()), false);
		return 1;
	}

	private static int delete(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Identifier id = IdentifierArgument.getId(context, "structure");
		try {
			if (!StructureLibrary.remove(id)) {
				throw NOT_SCANNED.create(id);
			}
		} catch (IOException e) {
			throw NOT_SCANNED.create(id);
		}
		context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.structure.deleted", id.toString()), true);
		return 1;
	}

	private static int name(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		StructureMap.Placed structure = StructureMap.get(context.getSource().getLevel()).structureAt(BlockPos.containing(context.getSource().getPosition()));
		if (structure == null) {
			throw NOTHING_HERE.create();
		}
		context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.structure.here", structure.id().toString()), false);
		return 1;
	}

	/** Only knows the land that was explored. */
	private static int nearest(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		BlockPos from = BlockPos.containing(context.getSource().getPosition());
		StructureMap.Placed nearest = null;
		for (StructureMap.Placed structure : StructureMap.get(context.getSource().getLevel()).all()) {
			if (!structure.built() && (nearest == null || structure.origin().distSqr(from) < nearest.origin().distSqr(from))) {
				nearest = structure;
			}
		}
		if (nearest == null) {
			throw NOTHING_HERE.create();
		}
		StructureMap.Placed found = nearest;
		context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.structure.nearest", found.id().toString(), found.origin().toShortString()), false);
		return 1;
	}
}
