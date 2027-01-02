package io.github.steaf23.ancientwarfare.npc.faction;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.arguments.IntegerArgument;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.context.CommandContext;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.NameAndId;

import java.util.Comparator;

/**
 * Shows and changes the reputation of players: /awfaction get &lt;player&gt; and /awfaction set &lt;player&gt; &lt;faction&gt; &lt;reputation&gt;,
 * or /awfaction setall &lt;player&gt; &lt;reputation&gt; for every faction.
 */
public class FactionCommand {

	private static final DynamicCommandExceptionType UNKNOWN_FACTION = new DynamicCommandExceptionType(id -> Component.translatableEscape("command.ancientwarfare.faction.unknown", id));

	private static final DynamicCommandExceptionType FIXED_REPUTATION = new DynamicCommandExceptionType(faction -> Component.translatableEscape("command.ancientwarfare.faction.fixed", faction));

	public static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> dispatcher.register(Commands.literal("awfaction")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("get").then(Commands.argument("player", GameProfileArgument.gameProfile()).executes(FactionCommand::show)))
				.then(Commands.literal("set").then(Commands.argument("player", GameProfileArgument.gameProfile())
						.then(Commands.argument("faction", IdentifierArgument.id()).suggests(SuggestionProviders.serverOnly((_, _, builder) -> SuggestionContext.suggestResource(AWResources.factionIds(), builder)))
								.then(Commands.argument("reputation", IntegerArgument.integer()).executes(FactionCommand::change)))))
				.then(Commands.literal("setall").then(Commands.argument("player", GameProfileArgument.gameProfile())
						.then(Commands.argument("reputation", IntegerArgument.integer()).executes(FactionCommand::changeAll))))));
	}

	private static int show(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		FactionReputation data = FactionReputation.get(context.getSource().getServer());
		for (NameAndId player : GameProfileArgument.getGameProfiles(context, "player")) {
			context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.faction.player", player.name()), false);
			AWResources.factions().stream().sorted(Comparator.comparing(Faction::id)).forEach(faction -> context.getSource().sendSuccess(() ->
					Component.translatable("command.ancientwarfare.faction.value", Component.translatable(faction.getDescription()), data.get(player.id(), faction)), false));
		}
		return 1;
	}

	/** Leaves out the factions that never change their mind. */
	private static int changeAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		int reputation = IntegerArgument.getInteger(context, "reputation");
		for (NameAndId player : GameProfileArgument.getGameProfiles(context, "player")) {
			AWResources.factions().forEach(faction -> FactionReputation.get(context.getSource().getServer()).set(player.id(), faction, reputation));
			context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.faction.changed_all", player.name(), reputation), true);
		}
		return 1;
	}

	private static int change(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		var id = IdentifierArgument.getId(context, "faction");
		Faction faction = AWResources.faction(id);
		if (faction == null) {
			throw UNKNOWN_FACTION.create(id);
		}
		int reputation = IntegerArgument.getInteger(context, "reputation");
		for (NameAndId player : GameProfileArgument.getGameProfiles(context, "player")) {
			if (!FactionReputation.get(context.getSource().getServer()).set(player.id(), faction, reputation)) {
				throw FIXED_REPUTATION.create(Component.translatable(faction.getDescription()));
			}
			context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.faction.changed", player.name(), Component.translatable(faction.getDescription()), reputation), true);
		}
		return 1;
	}
}
