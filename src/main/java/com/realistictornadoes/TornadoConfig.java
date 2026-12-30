package com.realistictornadoes;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * Settings from config/realistic-tornadoes.properties, written with comments on first run.
 * A quality preset sets every performance knob; a few keys can override individual values.
 */
public final class TornadoConfig {
	public enum Quality { PHONE, BALANCED, HIGH }

	private static final String DEFAULT_FILE = """
			# Realistic Tornadoes settings. Delete this file to regenerate it.
			# quality: phone (lightest, default), balanced, or high
			quality=phone
			# Tornadoes can form during thunderstorms in the Overworld.
			natural-spawns=true
			# Chance per in-game minute while it is thundering (0.03 = 3%).
			spawn-chance-per-minute=0.03
			# Wind and debris hurt living things standing in the funnel.
			entity-damage=true
			# Tornadoes strip weak blocks (leaves, grass, dirt) first, then harder ones at higher EF ratings.
			block-damage=true
			# Drop items from blocks a tornado destroys. Off keeps phones calmer.
			drop-debris=false
			# Optional overrides. Leave these commented out to use the quality preset.
			#max-tornadoes=2
			#size-scale=0.6
			""";

	public Quality quality = Quality.PHONE;
	public boolean naturalSpawns = true;
	public double spawnChancePerMinute = 0.03;
	public boolean entityDamage = true;
	public boolean blockDamage = true;
	public boolean dropDebris = false;

	// Filled in from the quality preset, then optionally overridden.
	public int maxTornadoes;
	public int simulationRange;   // blocks from the nearest player inside which a tornado is simulated and drawn
	public int visualInterval;    // particles are spawned every N ticks
	public int entityInterval;    // wind and damage checks run every N ticks
	public int spiralArms;        // spiral arms in the funnel
	public int spiralSteps;       // particles per arm per update
	public int dustPuffs;         // debris puffs at the base per update
	public int blocksPerTick;     // max surface blocks a tornado can strip per tick at full strength
	public double sizeScale;      // 1.0 = realistic full-size funnel

	private TornadoConfig() {
		applyPreset(quality);
	}

	public static TornadoConfig defaults() {
		return new TornadoConfig();
	}

	public static TornadoConfig load(Path file) {
		TornadoConfig c = new TornadoConfig();
		Properties p = new Properties();
		try {
			if (Files.notExists(file)) {
				Files.createDirectories(file.getParent());
				Files.writeString(file, DEFAULT_FILE, StandardCharsets.UTF_8);
			}
			try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				p.load(in);
			}
		} catch (IOException e) {
			RealisticTornadoes.LOGGER.warn("Could not read {}, using defaults.", file, e);
		}

		c.quality = parseQuality(p.getProperty("quality"));
		c.applyPreset(c.quality);

		c.naturalSpawns = parseBool(p, "natural-spawns", c.naturalSpawns);
		c.spawnChancePerMinute = clamp(parseDouble(p, "spawn-chance-per-minute", c.spawnChancePerMinute), 0.0, 1.0);
		c.entityDamage = parseBool(p, "entity-damage", c.entityDamage);
		c.blockDamage = parseBool(p, "block-damage", c.blockDamage);
		c.dropDebris = parseBool(p, "drop-debris", c.dropDebris);
		c.maxTornadoes = Math.max(0, Math.min(10, parseInt(p, "max-tornadoes", c.maxTornadoes)));
		c.sizeScale = clamp(parseDouble(p, "size-scale", c.sizeScale), 0.2, 1.5);
		return c;
	}

	private void applyPreset(Quality q) {
		switch (q) {
			case BALANCED -> {
				maxTornadoes = 3;
				simulationRange = 160;
				visualInterval = 2;
				entityInterval = 2;
				spiralArms = 3;
				spiralSteps = 9;
				dustPuffs = 6;
				blocksPerTick = 8;
				sizeScale = 0.8;
			}
			case HIGH -> {
				maxTornadoes = 4;
				simulationRange = 256;
				visualInterval = 1;
				entityInterval = 1;
				spiralArms = 4;
				spiralSteps = 14;
				dustPuffs = 10;
				blocksPerTick = 16;
				sizeScale = 1.0;
			}
			default -> {
				// PHONE: the numbers that keep a Zalith/Android device comfortable.
				maxTornadoes = 2;
				simulationRange = 96;
				visualInterval = 3;
				entityInterval = 3;
				spiralArms = 2;
				spiralSteps = 6;
				dustPuffs = 3;
				blocksPerTick = 3;
				sizeScale = 0.6;
			}
		}
	}

	private static Quality parseQuality(String value) {
		if (value == null) return Quality.PHONE;
		return switch (value.trim().toLowerCase(Locale.ROOT)) {
			case "balanced" -> Quality.BALANCED;
			case "high" -> Quality.HIGH;
			default -> Quality.PHONE;
		};
	}

	private static boolean parseBool(Properties p, String key, boolean def) {
		String v = p.getProperty(key);
		return v == null || v.isBlank() ? def : Boolean.parseBoolean(v.trim());
	}

	private static int parseInt(Properties p, String key, int def) {
		try {
			return Integer.parseInt(p.getProperty(key, "").trim());
		} catch (NumberFormatException e) {
			return def;
		}
	}

	private static double parseDouble(Properties p, String key, double def) {
		try {
			return Double.parseDouble(p.getProperty(key, "").trim());
		} catch (NumberFormatException e) {
			return def;
		}
	}

	private static double clamp(double v, double lo, double hi) {
		return Math.max(lo, Math.min(hi, v));
	}
}
