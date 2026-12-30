package com.realistictornadoes;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RealisticTornadoes implements ModInitializer {
	public static final String MOD_ID = "realistic-tornadoes";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static TornadoConfig config = TornadoConfig.defaults();

	public static TornadoConfig config() {
		return config;
	}

	@Override
	public void onInitialize() {
		config = TornadoConfig.load(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".properties"));

		ServerTickEvents.END_SERVER_TICK.register(TornadoManager::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> TornadoManager.clear());
		CommandRegistrationCallback.EVENT.register(TornadoCommand::register);

		LOGGER.info("Realistic Tornadoes loaded (quality: {}).", config.quality.name().toLowerCase());
	}
}
