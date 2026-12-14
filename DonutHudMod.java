package nl.donuthud;

import net.fabricmc.api.ModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DonutHudMod implements ModInitializer {
	public static final String MOD_ID = "donuthud";
	/** Shown in the menu so you can see which jar is running. */
	public static final String BUILD = "2.1.1";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("DonutHUD loaded");
	}
}
