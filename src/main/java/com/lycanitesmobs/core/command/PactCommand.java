package com.lycanitesmobs.core.command;

import com.lycanitesmobs.core.pact.PactClass;
import com.lycanitesmobs.core.pact.PactData;
import com.lycanitesmobs.core.pact.Pacts;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/**
 * /lm pact info (anyone): your class, level and experience.
 * /lm pact set <class> [level], /lm pact clear (admin, for testing).
 */
public class PactCommand {
	public static ArgumentBuilder<CommandSourceStack, ?> register() {
		return Commands.literal("pact")
				.then(Commands.literal("info").executes(PactCommand::info))
				.then(Commands.literal("set").requires(source -> source.hasPermission(2))
						.then(Commands.argument("class", StringArgumentType.word())
								.suggests((context, builder) -> SharedSuggestionProvider.suggest(Arrays.stream(PactClass.values()).map(PactClass::id), builder))
								.executes(context -> set(context, 1))
								.then(Commands.argument("level", IntegerArgumentType.integer(1, 3))
										.executes(context -> set(context, IntegerArgumentType.getInteger(context, "level"))))))
				.then(Commands.literal("clear").requires(source -> source.hasPermission(2)).executes(PactCommand::clear));
	}

	private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		PactData data = PactData.get(player);
		PactClass pactClass = data.getPactClass();
		if (pactClass == null) {
			context.getSource().sendSuccess(() -> Component.translatable("pact.lycanitesmobs.message.no_class"), false);
			return 0;
		}
		int level = data.getLevel();
		String next = level >= 3 ? "max" : data.getExperience() + "/" + (level == 1 ? Pacts.level2Experience() : Pacts.level3Experience());
		context.getSource().sendSuccess(() -> Component.translatable(pactClass.nameKey()).append(" - level " + level + " (" + next + ")").withColor(pactClass.color()), false);
		return 1;
	}

	private static int set(CommandContext<CommandSourceStack> context, int level) throws CommandSyntaxException {
		ServerPlayer player = context.getSource().getPlayerOrException();
		PactClass pactClass = PactClass.byId(StringArgumentType.getString(context, "class"));
		if (pactClass == null) {
			context.getSource().sendFailure(Component.literal("Unknown class."));
			return 0;
		}
		PactData data = PactData.get(player);
		data.setPactClass(pactClass);
		data.setExperience(level >= 3 ? Pacts.level3Experience() : level == 2 ? Pacts.level2Experience() : 0);
		context.getSource().sendSuccess(() -> Component.literal("Pact set: " + pactClass.id() + " level " + level), false);
		return 1;
	}

	private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		PactData.get(context.getSource().getPlayerOrException()).setPactClass(null);
		context.getSource().sendSuccess(() -> Component.literal("Pact cleared."), false);
		return 1;
	}
}
