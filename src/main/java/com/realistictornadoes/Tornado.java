package com.realistictornadoes;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

/**
 * One tornado: a funnel that drifts, forms, peaks, thins into a rope and dissipates.
 * Everything is cheap math until a player is within the simulation range, and only then
 * does it scan entities, strip blocks and draw particles.
 */
final class Tornado {
	final ServerWorld world;
	final EfScale ef;
	final double size;
	double x;
	double z;
	int groundY = 64;
	int age;
	final int life;
	double spin;
	private double heading;
	private final double speed;
	private boolean warnedClose;
	private boolean done;

	Tornado(ServerWorld world, EfScale ef, double x, double z, double heading, double size) {
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		this.world = world;
		this.ef = ef;
		this.x = x;
		this.z = z;
		this.heading = heading;
		this.size = size;
		this.speed = ef.speed * (0.7 + 0.6 * rnd.nextDouble());
		this.life = (int) ((ef.minLifeSeconds + rnd.nextDouble() * (ef.maxLifeSeconds - ef.minLifeSeconds)) * 20);
		this.spin = rnd.nextDouble(Math.PI * 2);
		refreshGround();
	}

	boolean isDone() {
		return done;
	}

	/** 0 to 1. The funnel builds over the first 12% of its life, holds its peak, then thins out. */
	double intensity() {
		double f = (double) age / life;
		if (f < 0.12) {
			double s = f / 0.12;
			return s * s * (3 - 2 * s);
		}
		if (f < 0.65) return 1.0;
		double d = Math.min(1.0, (f - 0.65) / 0.35);
		return 1.0 - d * d * (3 - 2 * d);
	}

	/** Funnel radius at fraction t of its height: 0 is the ground, 1 is the cloud base. Narrow low, wide high. */
	double radiusAt(double t) {
		double base = Math.max(4.0, ef.radius * size);
		double shape = 0.45 + 0.55 * Math.pow(t, 1.5);
		return base * shape * (0.6 + 0.4 * intensity());
	}

	double heightBlocks() {
		return ef.height * (0.5 + 0.5 * size) * (0.45 + 0.55 * intensity());
	}

	void tick(TornadoConfig cfg) {
		age++;
		if (age >= life) {
			done = true;
			return;
		}

		// Storm-cell drift: the heading wanders slowly while the funnel keeps moving.
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		heading += (rnd.nextDouble() - 0.5) * 0.02;
		x += Math.cos(heading) * speed;
		z += Math.sin(heading) * speed;
		spin += 0.35 + 0.06 * ef.ordinal();
		if (age % 20 == 1) {
			refreshGround();
		}

		// Far from every player: keep drifting and aging, but spend nothing on effects.
		double nearest = nearestPlayerDistanceSq();
		double range = cfg.simulationRange;
		if (nearest > range * range) return;

		if (!warnedClose && nearest < 90 * 90) {
			warnedClose = true;
			TornadoManager.warnNearby(world, x, z, 120, "TORNADO NEARBY - get indoors or underground!");
		}

		if (age % cfg.visualInterval == 0) {
			TornadoEffects.drawFunnel(this, cfg);
		}
		if (age % 120 == 0) {
			TornadoEffects.roar(world, x, groundY, z, (float) intensity());
		}
		if (age % cfg.entityInterval == 0) {
			pushEntities(cfg);
		}
		if (cfg.blockDamage && intensity() > 0.3) {
			stripSurface(cfg);
		}
	}

	private double nearestPlayerDistanceSq() {
		double best = Double.MAX_VALUE;
		for (var player : world.getPlayers()) {
			if (player.isSpectator()) continue;
			double dx = player.getX() - x;
			double dz = player.getZ() - z;
			best = Math.min(best, dx * dx + dz * dz);
		}
		return best;
	}

	private void refreshGround() {
		int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
		// An unloaded chunk reports the world bottom, so keep the last good value in that case.
		if (top > world.getBottomY() + 1) {
			groundY = top;
		}
	}

	/** Wind: lifts, swirls and pulls living things and items toward the core, and hurts living things in it. */
	private void pushEntities(TornadoConfig cfg) {
		double h = heightBlocks();
		double reachMax = radiusAt(1.0) * 1.8 + 3.0;
		Box box = new Box(x - reachMax, groundY - 2, z - reachMax, x + reachMax, groundY + h + 2, z + reachMax);
		List<Entity> found = world.getEntitiesByClass(Entity.class, box,
				e -> e instanceof LivingEntity || e instanceof ItemEntity);

		double k = ef.windFactor();
		double power = intensity();
		for (Entity e : found) {
			if (e instanceof PlayerEntity p && (p.isCreative() || p.isSpectator())) continue;

			double dx = e.getX() - x;
			double dz = e.getZ() - z;
			double dist = Math.sqrt(dx * dx + dz * dz);
			double rel = e.getY() - groundY;
			if (rel < -2 || rel > h + 2) continue;

			double t = Math.max(0.0, Math.min(1.0, rel / h));
			double radius = radiusAt(t);
			double reach = radius * 1.8 + 3.0;
			if (dist > reach) continue;

			double strength = (1.0 - dist / reach) * power;
			double ux = dist > 1e-3 ? dx / dist : 1.0;
			double uz = dist > 1e-3 ? dz / dist : 0.0;
			double swirl = 0.55 * strength * k;   // blocks per tick, around the core
			double pull = 0.12 * strength * k;    // blocks per tick, toward the core
			double lift = rel < h * 0.6 ? 0.5 * strength * k : -0.12 * strength;   // gentle release near the top

			Vec3d target = new Vec3d(-uz * swirl - ux * pull, lift, ux * swirl - uz * pull);
			Vec3d v = e.getVelocity().multiply(0.5).add(target.multiply(0.5));
			double hor = Math.sqrt(v.x * v.x + v.z * v.z);
			double cap = hor > 1.4 ? 1.4 / hor : 1.0;
			e.setVelocity(v.x * cap, Math.min(v.y, 0.9), v.z * cap);
			e.velocityModified = true;
			// Being thrown around the funnel is not a fall. Clear fall distance while inside its reach.
			e.fallDistance = 0;

			if (cfg.entityDamage && ef.hitDamage > 0 && power > 0.35
					&& e instanceof LivingEntity living
					&& dist < radius * 0.85 && rel < h * 0.9
					&& world.isSkyVisible(living.getBlockPos())) {
				// Walls and roofs shelter you. Vanilla invulnerability frames limit this to a hit about every half second.
				living.damage(world, world.getDamageSources().generic(), (float) (ef.hitDamage * power));
			}
		}
	}

	/** Strips the top surface under the core, but only blocks weak enough for this EF rating. */
	private void stripSurface(TornadoConfig cfg) {
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		int samples = Math.max(1, (int) Math.round(cfg.blocksPerTick * intensity()));
		double coreRadius = radiusAt(0.0) * 0.9;
		for (int i = 0; i < samples; i++) {
			double angle = rnd.nextDouble(Math.PI * 2);
			double r = coreRadius * Math.sqrt(rnd.nextDouble());
			int bx = (int) Math.floor(x + Math.cos(angle) * r);
			int bz = (int) Math.floor(z + Math.sin(angle) * r);
			int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz);
			BlockPos pos = new BlockPos(bx, top - 1, bz);
			BlockState state = world.getBlockState(pos);
			if (state.isAir()) continue;

			float hardness = state.getHardness(world, pos);
			if (hardness < 0 || hardness > ef.breakHardness) continue;   // bedrock and too-strong blocks survive

			TornadoEffects.debris(world, pos, state);
			world.breakBlock(pos, cfg.dropDebris);
		}
	}
}
