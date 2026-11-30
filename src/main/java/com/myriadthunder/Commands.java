package com.myriadthunder;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.myriadthunder.core.Cultivator;
import com.myriadthunder.core.Data;
import com.myriadthunder.core.Data.Ingredient;
import com.myriadthunder.core.Rules;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.hasPermission;
import static net.minecraft.commands.Commands.literal;
import static net.minecraft.commands.Commands.LEVEL_GAMEMASTERS;

/** /myriad: a status line for everyone, and a few tools for server operators. */
public final class Commands {
	private Commands() {}

	public static void register(CommandDispatcher<CommandSourceStack> d) {
		d.register(literal("myriad")
			.then(literal("status").executes(Commands::status))
			.then(literal("give").requires(hasPermission(LEVEL_GAMEMASTERS))
				.then(argument("recipe", StringArgumentType.word()).suggests((ctx, b) -> { Data.RECIPES.keySet().forEach(b::suggest); return b.buildFuture(); })
					.executes(ctx -> give(ctx, 1))
					.then(argument("grade", IntegerArgumentType.integer(0, 3)).executes(ctx -> give(ctx, IntegerArgumentType.getInteger(ctx, "grade"))))))
			.then(literal("herbs").requires(hasPermission(LEVEL_GAMEMASTERS))
				.then(argument("tier", IntegerArgumentType.integer(1, 10)).executes(Commands::herbs)))
			.then(literal("away").requires(hasPermission(LEVEL_GAMEMASTERS))
				.then(argument("hours", DoubleArgumentType.doubleArg(0, 12)).executes(Commands::away)))
			.then(literal("locate").requires(hasPermission(LEVEL_GAMEMASTERS)).executes(Commands::locate))
			// 2.4.55: never trapped. Anyone may ask to be shown out; an operator may open every door and array at once
			.then(literal("unstuck").executes(Commands::unstuck))
			.then(literal("doors").requires(hasPermission(LEVEL_GAMEMASTERS))
				.then(literal("open").executes(ctx -> doors(ctx, true)))
				.then(literal("shut").executes(ctx -> doors(ctx, false))))
			// 2.4.57: begin a sect event now where you stand (to try one, or to test)
			.then(literal("event").requires(hasPermission(LEVEL_GAMEMASTERS))
				.then(literal("tide").executes(ctx -> event(ctx, com.myriadthunder.core.SectEvents.Kind.TIDE)))
				.then(literal("spy").executes(ctx -> event(ctx, com.myriadthunder.core.SectEvents.Kind.SPY)))
				.then(literal("visitor").executes(ctx -> event(ctx, com.myriadthunder.core.SectEvents.Kind.VISITOR))))
			.then(literal("sectcheck").requires(hasPermission(LEVEL_GAMEMASTERS)).executes(ctx -> sectcheck(ctx, null))
				.then(argument("site", StringArgumentType.word()).suggests((ctx, b) -> {
					com.myriadthunder.world.WorldData wd = com.myriadthunder.world.WorldData.peek();
					if (wd != null) for (com.myriadthunder.world.WorldData.Site s : wd.sites) if (s.parent == null) b.suggest(s.id);
					return b.buildFuture();
				}).executes(ctx -> sectcheck(ctx, StringArgumentType.getString(ctx, "site")))))
			.then(literal("reset").requires(hasPermission(LEVEL_GAMEMASTERS)).executes(Commands::reset))
			.then(literal("method").requires(hasPermission(LEVEL_GAMEMASTERS))
				.then(argument("id", StringArgumentType.word()).suggests((ctx, b) -> { com.myriadthunder.core.Methods.all().forEach(m -> b.suggest(m.id())); return b.buildFuture(); })
					.executes(Commands::method)))
			.then(literal("ability").requires(hasPermission(LEVEL_GAMEMASTERS))
				.then(argument("id", StringArgumentType.word()).suggests((ctx, b) -> { com.myriadthunder.core.Abilities.ALL.keySet().forEach(b::suggest); return b.buildFuture(); })
					.executes(Commands::ability))));
	}

	/**
	 * The sect audit for one site (2.4.8, O1): how far it is built in this world, and its plan checked for wall
	 * gaps, roof gaps, empty or dark rooms, blocked doors and the rest (see SectAudit). No site named: the one you
	 * stand in.
	 */
	static int sectcheck(CommandContext<CommandSourceStack> ctx, String id) {
		com.myriadthunder.world.WorldData d = com.myriadthunder.world.WorldData.peek();
		CommandSourceStack src = ctx.getSource();
		if (d == null || !d.placed) { src.sendFailure(Component.literal("Nothing has been sited yet.")); return 0; }
		ServerPlayer p = src.getPlayer();
		com.myriadthunder.world.WorldData.Site s = id != null ? d.site(id) : p != null ? d.siteAt(p.getBlockX(), p.getBlockZ()) : null;
		if (s == null) { src.sendFailure(Component.literal(id != null ? "No site " + id + "." : "You are not standing in a site; name one.")); return 0; }
		for (String line : com.myriadthunder.world.Sites.report(src.getLevel().getServer().overworld(), s, p)) src.sendSuccess(() -> Component.literal(line), false);
		src.sendSuccess(() -> Component.literal("Auditing the plan..."), false);
		com.myriadthunder.world.Sites.audit(src.getServer(), s, r -> {
			if (r == null) { src.sendFailure(Component.literal("The plan could not be audited; see the log.")); return; }
			src.sendSuccess(() -> Component.literal(r.summary()), false);
			for (int i = 0; i < Math.min(12, r.lines.size()); i++) { String l = r.lines.get(i); src.sendSuccess(() -> Component.literal("  " + l), false); }
			if (r.lines.size() > 12) src.sendSuccess(() -> Component.literal("  ... " + (r.lines.size() - 12) + " more lines in the log"), false);
			com.myriadthunder.world.SectAudit.log(r);
		});
		return 1;
	}

		/** Where everything the mod has sited in this world stands. */
	static int unstuck(CommandContext<CommandSourceStack> ctx) {
		ServerPlayer p = ctx.getSource().getPlayer();
		if (p == null) return 0;
		String why = com.myriadthunder.world.Access.unstuck(p);
		if (why != null) ctx.getSource().sendSuccess(() -> Component.literal(why), false);
		return 1;
	}

	static int event(CommandContext<CommandSourceStack> ctx, com.myriadthunder.core.SectEvents.Kind k) {
		ServerPlayer p = ctx.getSource().getPlayer();
		if (p == null) return 0;
		String why = com.myriadthunder.world.SectEventRun.force(p, k);
		if (why != null) { ctx.getSource().sendFailure(Component.literal(why)); return 0; }
		return 1;
	}

	static int doors(CommandContext<CommandSourceStack> ctx, boolean open) {
		com.myriadthunder.world.Access.ALL_OPEN = open;
		String key = com.myriadthunder.core.Lang.NS + "access.doors." + (open ? "open" : "shut");
		ctx.getSource().sendSuccess(() -> Component.literal(com.myriadthunder.core.Lang.plain(com.myriadthunder.core.Lang.k(key))), true);
		return 1;
	}

	static int locate(CommandContext<CommandSourceStack> ctx) {
		com.myriadthunder.world.WorldData d = com.myriadthunder.world.WorldData.peek();
		if (d == null || !d.placed) { ctx.getSource().sendFailure(Component.literal("Nothing has been sited yet.")); return 0; }
		for (com.myriadthunder.world.WorldData.Site s : d.sites) {
			if (s.parent != null) continue;
			String line = s.name + " (" + s.kind + "): " + s.x + " " + s.y + " " + s.z;
			ctx.getSource().sendSuccess(() -> Component.literal(line), false);
		}
		return 1;
	}

	static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer p = ctx.getSource().getPlayerOrException();
		Cultivator c = ServerLogic.get(p);
		if (!c.created) { ctx.getSource().sendSuccess(() -> Component.literal("You have not begun. Press K."), false); return 1; }
		Rules.D d = Rules.derive(c);
		String line = String.format("%s path. %s%s. Power %.0f. Played %s, age %.0f of %s.", c.path().label,
			c.path().qi() ? Data.REALMS[Math.min(11, c.r)].name() : "",
			c.path().martial() ? (c.path().qi() ? ", " : "") + Rules.martialName(c.ms) : "",
			d.power, Rules.hours(c), c.age, Double.isInfinite(d.lifespan) ? "eternity" : String.valueOf(Math.round(d.lifespan)));
		ctx.getSource().sendSuccess(() -> Component.literal(line), false);
		return 1;
	}

	static int give(CommandContext<CommandSourceStack> ctx, int grade) throws CommandSyntaxException {
		ServerPlayer p = ctx.getSource().getPlayerOrException();
		Data.Recipe r = Data.RECIPES.get(StringArgumentType.getString(ctx, "recipe"));
		if (r == null) { ctx.getSource().sendFailure(Component.literal("No such recipe.")); return 0; }
		ServerLogic.give(p, ModContent.pill(r, grade));
		return 1;
	}

	static int herbs(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer p = ctx.getSource().getPlayerOrException();
		int t = IntegerArgumentType.getInteger(ctx, "tier");
		ServerLogic.give(p, ModContent.ingredient(Ingredient.HERB_COMMON, t, 32));
		ServerLogic.give(p, ModContent.ingredient(Ingredient.HERB_RARE, t, 16));
		ServerLogic.give(p, ModContent.ingredient(Ingredient.BEAST_CORE, t, 16));
		ServerLogic.give(p, ModContent.ingredient(Ingredient.MASTER_CORE, t, 2));
		return 1;
	}

	/** Pretend the player was away, to try out the offline catch-up. */
	static int away(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer p = ctx.getSource().getPlayerOrException();
		Cultivator c = ServerLogic.get(p);
		double used = Rules.offline(c, DoubleArgumentType.getDouble(ctx, "hours") * 3600, ServerLogic.env(p));
		ctx.getSource().sendSuccess(() -> Component.literal("Counted " + ServerLogic.dur(used) + " away."), false);
		ServerLogic.sendView(p, true);
		return 1;
	}

	/** Operators: learn a method and practise it as the main method (requirements of root, sect and path still apply). */
	static int method(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer p = ctx.getSource().getPlayerOrException();
		Cultivator c = ServerLogic.get(p);
		String id = StringArgumentType.getString(ctx, "id");
		com.myriadthunder.core.Methods.Method m = com.myriadthunder.core.Methods.get(id);
		String P = com.myriadthunder.core.Lang.NS;
		if (m == null || !c.created) { ctx.getSource().sendFailure(V6Logic.tx(P + "cmd.unknown", id)); return 0; }
		com.myriadthunder.core.Methods.learn(c, id);
		String why = com.myriadthunder.core.Methods.setMain(c, id);
		if (why != null) { ctx.getSource().sendFailure(V6Logic.of(why)); return 0; }
		ctx.getSource().sendSuccess(() -> V6Logic.tx(P + "cmd.method", Component.translatableWithFallback(m.key(), m.name())), false);
		ServerLogic.applyStats(p, c);
		ServerLogic.sendView(p, true);
		return 1;
	}

	/** Operators: learn an ability (it goes into the first free slot). */
	static int ability(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer p = ctx.getSource().getPlayerOrException();
		Cultivator c = ServerLogic.get(p);
		String id = StringArgumentType.getString(ctx, "id");
		com.myriadthunder.core.Abilities.Ability a = com.myriadthunder.core.Abilities.get(id);
		String P = com.myriadthunder.core.Lang.NS;
		if (a == null || !c.created) { ctx.getSource().sendFailure(V6Logic.tx(P + "cmd.unknown", id)); return 0; }
		String why = Rules.whyNotAbility(c, a);
		if (why != null) { ctx.getSource().sendFailure(V6Logic.of(why)); return 0; }
		Rules.learnAbility(c, id, null);
		ctx.getSource().sendSuccess(() -> V6Logic.tx(P + "cmd.ability", Component.translatableWithFallback(a.key(), a.name())), false);
		ServerLogic.sendView(p, true);
		return 1;
	}

	static int reset(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
		ServerPlayer p = ctx.getSource().getPlayerOrException();
		Gates.abort(p);
		p.setAttached(ServerLogic.CULTIVATOR, new Cultivator());
		ServerLogic.get(p);
		ctx.getSource().sendSuccess(() -> Component.literal("Your cultivation starts over."), false);
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new Net.Event("open", 0, 0, 0));
		return 1;
	}
}
