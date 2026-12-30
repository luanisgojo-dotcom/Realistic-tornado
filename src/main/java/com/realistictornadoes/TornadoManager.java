package com.realistictornadoes;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/** Owns every live tornado on the server and decides when a thunderstorm spawns one. */
public final class TornadoManager {
	private static final List<Tornado> ACTIVE = new ArrayList<>();
	private static int ticks;

	private TornadoManager() {
	}

	static void tick(MinecraftServer server) {
		TornadoConfig cfg = RealisticTornadoes.config();
		ticks++;
		if (cfg.naturalSpawns && ticks % 1200 == 0) {   // once per in-game minute
			for (ServerWorld world : server.getWorlds()) {
				maybeFormNaturally(world, cfg);
			}
		}

		Iterator<Tornado> it = ACTIVE.iterator();
		while (it.hasNext()) {
			Tornado t = it.next();
			t.tick(cfg);
			if (t.isDone()) {
				it.remove();
			}
		}
	}

	static Tornado spawn(ServerWorld world, double x, double z, double heading, EfScale ef, TornadoConfig cfg) {
		Tornado t = new Tornado(world, ef, x, z, heading, cfg.sizeScale);
		ACTIVE.add(t);
		TornadoEffects.rumble(world, x, t.groundY, z);
		warnNearby(world, x, z, 400, "TORNADO WARNING - " + ef.name() + " tornado spotted nearby. Take shelter now!");
		return t;
	}

	/** Removes every tornado and returns how many there were. */
	static int clear() {
		int count = ACTIVE.size();
		ACTIVE.clear();
		return count;
	}

	/** Shows an action-bar warning to players within range (horizontal distance, in blocks). */
	static void warnNearby(ServerWorld world, double x, double z, double range, String message) {
		double r2 = range * range;
		Text text = Text.literal(message).formatted(Formatting.RED, Formatting.BOLD);
		for (var player : world.getPlayers()) {
			double dx = player.getX() - x;
			double dz = player.getZ() - z;
			if (dx * dx + dz * dz <= r2) {
				player.sendMessage(text, true);
			}
		}
	}

	private static void maybeFormNaturally(ServerWorld world, TornadoConfig cfg) {
		if (!world.isThundering() || !World.OVERWORLD.equals(world.getRegistryKey())) return;
		if (ACTIVE.size() >= cfg.maxTornadoes) return;

		var players = world.getPlayers();
		if (players.isEmpty()) return;

		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		if (rnd.nextDouble() >= cfg.spawnChancePerMinute) return;

		// Form 160 to 260 blocks from a random player, outside the simulation range, so the
		// warning arrives before the funnel is visible. Most storms track toward people.
		PlayerEntity target = players.get(rnd.nextInt(players.size()));
		double distance = 160 + rnd.nextDouble(100);
		double angle = rnd.nextDouble(Math.PI * 2);
		double x = target.getX() + Math.cos(angle) * distance;
		double z = target.getZ() + Math.sin(angle) * distance;
		double heading = rnd.nextDouble() < 0.6
				? Math.atan2(target.getZ() - z, target.getX() - x) + (rnd.nextDouble() - 0.5) * 0.6
				: rnd.nextDouble(Math.PI * 2);

		spawn(world, x, z, heading, EfScale.pickWeighted(rnd), cfg);
	}
}
