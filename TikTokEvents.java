package nl.donuthud.client;

import java.util.Locale;

import nl.donuthud.client.game.GameManager;

/** Everything that arrives from the TikTok bridge: chat, gifts, follows, shares, likes, viewers. */
public final class TikTokEvents {
	private TikTokEvents() {
	}

	public static int viewers = 0;
	public static int followers = 0;
	public static int shares = 0;
	public static long likes = 0;
	public static int gifts = 0;

	private static long lastCommand = 0;

	public static void resetSession() {
		followers = 0;
		shares = 0;
		likes = 0;
		gifts = 0;
	}

	public static void chat(String user, String message) {
		GameManager.onViewerChat(user, message);
		viewerCommand(user, message.trim().toLowerCase(Locale.ROOT));
	}

	private static void viewerCommand(String user, String m) {
		if (!Config.I.viewerCommands || !m.startsWith("!")) {
			return;
		}
		long now = System.currentTimeMillis();
		if (now - lastCommand < Config.I.viewerCooldown * 1000L) {
			return;
		}
		switch (m) {
			case "!sky":
				int next = 1 + (int) (Math.random() * (SkyFx.NAMES.length - 1));
				Config.I.skyPreset = next;
				Alerts.pushCustom(user, "changed the sky: " + SkyFx.NAMES[next], Theme.accent(), Sprite.STAR, false);
				break;
			case "!swords":
				Fx.swordRain(now, 4000);
				Alerts.pushCustom(user, "summoned sword rain", Theme.accent(), Sprite.SWORD, false);
				break;
			case "!donuts":
				Fx.rain(Sprite.DONUT, 2, now, 4000);
				Alerts.pushCustom(user, "summoned donut rain", Theme.accent(), Sprite.DONUT_SMALL, false);
				break;
			case "!hearts":
				Fx.rain(Sprite.HEART, 2, now, 4000);
				break;
			case "!confetti":
				Fx.requestConfetti();
				break;
			case "!fireworks":
				Fx.requestFireworks(4);
				break;
			default:
				return;
		}
		lastCommand = now;
	}

	public static void gift(String user, String gift, int count) {
		gifts += Math.max(1, count);
		Stats.onGift(user, count);
		if (!Config.I.tiktokAlerts) {
			return;
		}
		long now = System.currentTimeMillis();
		Alerts.pushCustom(user, "sent " + Math.max(1, count) + "x " + gift, 0xFFFF4D6D, Sprite.GIFT, count >= 5);
		if (Config.I.giftRain) {
			Fx.rain(Sprite.HEART, 2, now, 2500);
			if (count >= 5) {
				Fx.swordRain(now, 3000);
				Fx.requestFireworks(2);
			}
		}
	}

	public static void follow(String user) {
		followers++;
		if (Config.I.tiktokAlerts) {
			Alerts.pushCustom(user, "followed you!", 0xFFFF4D6D, Sprite.HEART, false);
			Fx.rain(Sprite.HEART, 2, System.currentTimeMillis(), 1500);
		}
	}

	public static void share(String user) {
		shares++;
		if (Config.I.tiktokAlerts) {
			Alerts.pushCustom(user, "shared the live", Theme.accent(), Sprite.STAR, false);
		}
	}

	public static void like(int count) {
		likes += Math.max(0, count);
	}

	public static void viewers(int count) {
		viewers = Math.max(0, count);
	}
}
