package nl.donuthud.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;

import nl.donuthud.DonutHudMod;

public final class DonutHudClient implements ClientModInitializer {
	public static KeyMapping menuKey;
	private static KeyMapping confirmKey;
	private static KeyMapping cancelKey;
	private static KeyMapping skyKey;
	private static KeyMapping hudKey;
	private static KeyMapping startKey;
	private static int openCountdown = -1;

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(DonutHudMod.MOD_ID, path);
	}

	/** Opens the menu two ticks from now (a command is run while the chat screen is still closing). */
	public static void openMenuLater() {
		openCountdown = 2;
	}

	private static KeyMapping key(String name, int code, KeyMapping.Category category) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.donuthud." + name, InputConstants.Type.KEYBOARD, code, category));
	}

	@Override
	public void onInitializeClient() {
		Config.load();
		ChatParser.compile();
		Config.backup();

		KeyMapping.Category category = KeyMapping.Category.register(id("main"));
		// default: backslash. Change it in Options > Controls > Key Binds > TheSpearMace's Donutmod
		menuKey = key("menu", InputConstants.KEY_BACKSLASH, category);
		confirmKey = key("pay_confirm", InputConstants.KEY_Y, category);
		cancelKey = key("pay_cancel", InputConstants.KEY_N, category);
		skyKey = key("next_sky", InputConstants.KEY_PAGEUP, category);
		hudKey = key("toggle_hud", InputConstants.KEY_PAGEDOWN, category);
		startKey = key("start_game", InputConstants.KEY_U, category);

		// real sun / moon textures: optional built-in resource pack
		FabricLoader.getInstance().getModContainer(DonutHudMod.MOD_ID)
				.map(container -> ResourceLoader.registerBuiltinPack(id("skies"), container,
						Component.literal("DonutHUD Skies (donut sun, neon moons)"), PackActivationType.DEFAULT_ENABLED))
				.filter(ok -> !ok)
				.ifPresent(ok -> DonutHudMod.LOGGER.warn("Could not register the sky resource pack"));

		HudElementRegistry.addFirst(id("sky"), Hud::renderSky);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("main"), Hud::render);

		ClientReceiveMessageEvents.GAME.register(ChatParser::onGameMessage);
		ClientSendMessageEvents.ALLOW_COMMAND.register(PayConfirm::allowCommand);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (menuKey.consumeClick()) {
				client.gui.setScreen(new MenuScreen());
			}
			while (confirmKey.consumeClick()) {
				PayConfirm.confirm();
			}
			while (cancelKey.consumeClick()) {
				PayConfirm.cancel();
			}
			while (skyKey.consumeClick()) {
				Config.I.skyPreset = 1 + (Config.I.skyPreset % (SkyFx.NAMES.length - 1));
				Alerts.pushCustom("Sky", SkyFx.NAMES[Config.I.skyPreset], Theme.accent(), Sprite.STAR, false);
			}
			while (hudKey.consumeClick()) {
				Config.I.hudEnabled = !Config.I.hudEnabled;
			}
			while (startKey.consumeClick()) {
				nl.donuthud.client.game.GameManager.start();
			}
			if (openCountdown > 0 && --openCountdown == 0) {
				openCountdown = -1;
				client.gui.setScreen(new MenuScreen());
			}
		});

		// Accent colour over every vanilla menu (our own menu draws its own background).
		ScreenEvents.BEFORE_INIT.register((client, screen, w, h) -> {
			if (screen instanceof MenuScreen || screen instanceof LayoutScreen) {
				return;
			}
			ScreenEvents.afterBackground(screen).register((s, g, mouseX, mouseY, tickProgress) -> {
				if (Config.I.tintMenus) {
					int acc = Theme.accent();
					g.fillGradient(0, 0, s.width, s.height, Colors.alpha(acc, 60), Colors.alpha(acc, 10));
				}
			});
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> Commands.register(dispatcher));

		TikTokBridge.start();
		if (Config.I.tiktokAutoConnect && TikTokManager.isValidName(Config.I.tiktokUser)) {
			TikTokManager.connect(Config.I.tiktokUser);
		}
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			TikTokManager.shutdown();
			History.saveCurrent();
			Config.save();
		}, "Donutmod-Save"));
		DonutHudMod.LOGGER.info("TheSpearMace's Donutmod 2.0 ready. Press \\ (backslash) or type /dhud.");
	}
}
