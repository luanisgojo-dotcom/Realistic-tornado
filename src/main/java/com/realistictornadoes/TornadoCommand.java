package com.realistictornadoes;

import java.util.concurrent.ThreadLocalRandom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

/** /tornado spawn [0-5] and /tornado clear. */
final class TornadoCommand {
	private TornadoCommand() {
	}

	static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess registryAccess,
			CommandManager.RegistrationEnvironment environment) {
		dispatcher.register(CommandManager.literal("tornado")
				.then(CommandManager.literal("spawn")
						.executes(ctx -> spawn(ctx, -1))
						.then(CommandManager.argument("ef", IntegerArgumentType.integer(0, 5))
								.executes(ctx -> spawn(ctx, IntegerArgumentType.getInteger(ctx, "ef")))))
				.then(CommandManager.literal("clear")
						.executes(ctx -> clear(ctx))));
	}

	/** efLevel -1 means random, weighted the way natural storms are. */
	private static int spawn(CommandContext<ServerCommandSource> ctx, int efLevel) {
		ServerCommandSource source = ctx.getSource();
		ServerWorld world = source.getWorld();
		Vec3d at = source.getPosition();
		ThreadLocalRandom rnd = ThreadLocalRandom.current();

		EfScale ef = efLevel < 0 ? EfScale.pickWeighted(rnd) : EfScale.values()[efLevel];

		// Start 40 blocks away and head toward the commander.
		double angle = rnd.nextDouble(Math.PI * 2);
		double x = at.x + Math.cos(angle) * 40;
		double z = at.z + Math.sin(angle) * 40;
		double heading = Math.atan2(at.z - z, at.x - x);

		TornadoManager.spawn(world, x, z, heading, ef, RealisticTornadoes.config());
		source.sendFeedback(() -> Text.literal("Spawned a " + ef.name() + " tornado 40 blocks away."), true);
		return 1;
	}

	private static int clear(CommandContext<ServerCommandSource> ctx) {
		int removed = TornadoManager.clear();
		ctx.getSource().sendFeedback(() -> Text.literal("Removed " + removed + " tornado(es)."), true);
		return removed;
	}
}
