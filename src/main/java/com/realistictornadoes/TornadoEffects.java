package com.realistictornadoes;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;

/**
 * Everything a tornado looks and sounds like. Particles only: no custom models or shaders,
 * which keeps the mod light on phone GPUs and avoids render code that is hard to get right
 * through Zalith's OpenGL translation layer.
 */
final class TornadoEffects {
	private static final double TAU = Math.PI * 2;
	private static final BlockStateParticleEffect DIRT =
			new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.DIRT.getDefaultState());

	private TornadoEffects() {
	}

	/** Spiral arms climbing to the cloud base, a wall cloud ring, and a dusty debris base. */
	static void drawFunnel(Tornado t, TornadoConfig cfg) {
		ServerWorld world = t.world;
		ThreadLocalRandom rnd = ThreadLocalRandom.current();
		double power = t.intensity();
		double h = t.heightBlocks();
		double swirl = 0.3 * t.ef.windFactor() * power;   // visual drift speed, blocks per tick
		double wobbleClock = t.age * 0.07;

		// Condensation funnel: arms wind from the ground up to the cloud.
		for (int arm = 0; arm < cfg.spiralArms; arm++) {
			for (int step = 0; step < cfg.spiralSteps; step++) {
				double f = (step + rnd.nextDouble()) / cfg.spiralSteps;   // 0 at ground, 1 at cloud base
				double angle = t.spin + arm * (TAU / cfg.spiralArms) + f * 3.0;
				double r = t.radiusAt(f) * (1.0 + 0.08 * Math.sin(3 * angle + wobbleClock));
				double px = t.x + Math.cos(angle) * r;
				double pz = t.z + Math.sin(angle) * r;
				double py = t.groundY + f * h;
				double vx = -Math.sin(angle) * swirl;
				double vz = Math.cos(angle) * swirl;
				if (f > 0.55) {
					world.spawnParticles(ParticleTypes.CLOUD, px, py, pz, 0, vx, 0.04, vz, 1.0);
				} else if (f > 0.15) {
					world.spawnParticles(ParticleTypes.SMOKE, px, py, pz, 0, vx, 0.08, vz, 1.0);
				} else {
					world.spawnParticles(DIRT, px, py, pz, 0, vx, 0.12, vz, 1.0);
				}
			}
		}

		// Wall cloud: a ring of condensation hanging just under the cloud base.
		int ring = cfg.spiralArms * 2;
		double ringRadius = t.radiusAt(1.0) * 1.25;
		for (int i = 0; i < ring; i++) {
			double angle = t.spin * 0.5 + i * (TAU / ring);
			double cx = Math.cos(angle);
			double cz = Math.sin(angle);
			world.spawnParticles(ParticleTypes.CLOUD,
					t.x + cx * ringRadius, t.groundY + h * 0.98, t.z + cz * ringRadius,
					0, cx * 0.06, 0.0, cz * 0.06, 1.0);
		}

		// Debris cloud at the base: dirt and dust kicked up and spun around the core.
		for (int i = 0; i < cfg.dustPuffs; i++) {
			double angle = rnd.nextDouble(TAU);
			double r = t.radiusAt(0.0) * (1.0 + 0.8 * rnd.nextDouble());
			double px = t.x + Math.cos(angle) * r;
			double pz = t.z + Math.sin(angle) * r;
			double py = t.groundY + 0.3 + 1.5 * rnd.nextDouble();
			double vx = -Math.sin(angle) * swirl * 1.3;
			double vz = Math.cos(angle) * swirl * 1.3;
			ParticleEffect dust = (i & 1) == 0 ? DIRT : ParticleTypes.SMOKE;
			world.spawnParticles(dust, px, py, pz, 0, vx, 0.1, vz, 1.0);
		}
	}

	/** Small burst where a block is torn away, showing its own texture. */
	static void debris(ServerWorld world, BlockPos pos, BlockState state) {
		world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, state),
				pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.4, 0.3, 0.4, 0.12);
	}

	/** Low wind roar, repeated while the funnel is active. Volume follows the tornado's strength. */
	static void roar(ServerWorld world, double x, double y, double z, float power) {
		if (power <= 0.05f) return;
		world.playSound((PlayerEntity) null, x, y, z, SoundEvents.ITEM_ELYTRA_FLYING,
				SoundCategory.WEATHER, 2.5f * power, 0.5f);
	}

	/** Thunder-like rumble when a tornado forms. */
	static void rumble(ServerWorld world, double x, double y, double z) {
		world.playSound((PlayerEntity) null, x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER,
				SoundCategory.WEATHER, 4.0f, 0.5f);
	}
}
