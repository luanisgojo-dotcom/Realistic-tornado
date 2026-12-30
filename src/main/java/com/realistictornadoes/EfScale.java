package com.realistictornadoes;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Enhanced Fujita scale mapped onto the simulation. Wind is the category's typical speed in mph.
 * Radius and height are for a size-1.0 funnel, in blocks (roughly one metre each).
 * Weights are compressed so you meet strong storms in play; real tornadoes skew far more toward EF0 and EF1.
 */
public enum EfScale {
	//          wind  radius  height  speed  breakHardness  hit   life (s)   weight
	EF0(75,     7,    26,     0.12,  0.05,          0.0f, 20,  40,  40),
	EF1(98,     13,   40,     0.15,  0.25,          0.5f, 40,  80,  32),
	EF2(123,    22,   55,     0.20,  0.70,          1.0f, 80,  150, 17),
	EF3(150,    34,   70,     0.25,  2.5,           2.0f, 150, 240, 8),
	EF4(183,    50,   82,     0.30,  6.0,           3.0f, 240, 360, 2.5),
	EF5(230,    68,   95,     0.35,  60.0,          4.0f, 300, 480, 0.5);

	public final int windMph;
	public final double radius;          // funnel radius at the cloud base (size 1.0)
	public final double height;          // cloud base above ground (size 1.0)
	public final double speed;           // blocks per tick of travel
	public final double breakHardness;   // blocks at or below this hardness get stripped; harder ones survive
	public final float hitDamage;        // health per hit for living things inside the core (hits about every half second)
	public final int minLifeSeconds;
	public final int maxLifeSeconds;
	public final double weight;          // relative chance when a storm spawns one at random

	EfScale(int windMph, double radius, double height, double speed, double breakHardness,
			float hitDamage, int minLifeSeconds, int maxLifeSeconds, double weight) {
		this.windMph = windMph;
		this.radius = radius;
		this.height = height;
		this.speed = speed;
		this.breakHardness = breakHardness;
		this.hitDamage = hitDamage;
		this.minLifeSeconds = minLifeSeconds;
		this.maxLifeSeconds = maxLifeSeconds;
		this.weight = weight;
	}

	/** Wind strength relative to EF2 (1.0 at about 120 mph). Scales pull, lift and swirl. */
	public double windFactor() {
		return windMph / 120.0;
	}

	public static EfScale pickWeighted(ThreadLocalRandom rnd) {
		double total = 0;
		for (EfScale e : values()) {
			total += e.weight;
		}
		double roll = rnd.nextDouble(total);
		for (EfScale e : values()) {
			roll -= e.weight;
			if (roll < 0) return e;
		}
		return EF0;
	}
}
