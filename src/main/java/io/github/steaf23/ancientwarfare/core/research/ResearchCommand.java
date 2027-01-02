package io.github.steaf23.ancientwarfare.core.research;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.players.NameAndId;

/** Changes what players know: /awresearch add|remove &lt;player&gt; &lt;goal&gt; and /awresearch fill|clear &lt;player&gt;. */
public class ResearchCommand {
	private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(id -> Component.translatableEscape("command.ancientwarfare.research.unknown", id));

	private interface Change {
		PlayerResearch apply(PlayerResearch research, Identifier goal, Registry<ResearchGoal> goals);
	}

	public static void initialize() {
		CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> dispatcher.register(Commands.literal("awresearch")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("add").then(player().then(goal((research, goal, _) -> research.learn(goal), "added"))))
				.then(Commands.literal("remove").then(player().then(goal(PlayerResearch::forget, "removed"))))
				.then(Commands.literal("fill").then(player().executes(context -> {
					Registry<ResearchGoal> goals = goals(context);
					for (NameAndId player : GameProfileArgument.getGameProfiles(context, "player")) {
						ResearchData.get(context.getSource().getServer()).update(player.id(), research -> {
							PlayerResearch result = research;
							for (Identifier goal : goals.keySet().stream().sorted().toList()) {
								result = result.learn(goal);
							}
							return result;
						});
						context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.research.filled", player.name()), true);
					}
					return 1;
				})))
				.then(Commands.literal("clear").then(player().executes(context -> {
					for (NameAndId player : GameProfileArgument.getGameProfiles(context, "player")) {
						ResearchData.get(context.getSource().getServer()).update(player.id(), _ -> PlayerResearch.EMPTY);
						context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.research.cleared", player.name()), true);
					}
					return 1;
				})))));
	}

	private static RequiredArgumentBuilder<CommandSourceStack, GameProfileArgument.Result> player() {
		return Commands.argument("player", GameProfileArgument.gameProfile());
	}

	private static Registry<ResearchGoal> goals(CommandContext<CommandSourceStack> context) {
		return ResearchGoal.registry(context.getSource().getServer().registryAccess());
	}

	private static RequiredArgumentBuilder<CommandSourceStack, Identifier> goal(Change change, String message) {
		return Commands.argument("goal", IdentifierArgument.id())
				.suggests(SuggestionProviders.serverOnly((server, _, builder) -> SuggestionContext.suggestResource(ResearchGoal.registry(server.registryAccess()).keySet(), builder)))
				.executes(context -> change(context, change, message));
	}

	private static int change(CommandContext<CommandSourceStack> context, Change change, String message) throws CommandSyntaxException {
		Identifier id = IdentifierArgument.getId(context, "goal");
		Registry<ResearchGoal> goals = goals(context);
		if (!goals.containsKey(id)) {
			throw UNKNOWN.create(id);
		}
		for (NameAndId player : GameProfileArgument.getGameProfiles(context, "player")) {
			ResearchData.get(context.getSource().getServer()).update(player.id(), research -> change.apply(research, id, goals));
			context.getSource().sendSuccess(() -> Component.translatable("command.ancientwarfare.research." + message, player.name(), ResearchGoal.name(id)), true);
		}
		return 1;
	}
}
