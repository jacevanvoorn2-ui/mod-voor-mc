package nl.donuthud.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The animated banners that slide in when money moves or something happens on TikTok. */
public final class Alerts {
	private Alerts() {
	}

	/** amount is NaN for banners without a counting number. */
	private record Alert(String title, String sub, double amount, boolean positive, int color, Sprite icon, boolean big, long start) {
	}

	private static final List<Alert> ACTIVE = new ArrayList<>();
	private static final int W = 196;
	private static final int H = 34;

	public static void push(Kind kind, double amount, String who) {
		if (!Config.I.alertsEnabled) {
			return;
		}
		long now = System.currentTimeMillis();
		boolean big = kind.positive && amount >= Config.I.bigPayment;
		String title = kind.title + (who != null ? "  -  " + who : "");
		Sprite icon = big ? Sprite.SWORD : kind.positive ? Sprite.COIN : Sprite.COIN_RED;
		add(new Alert(title, "", amount, kind.positive, kind.positive ? Theme.GREEN : Theme.RED, icon, big, now));
		Fx.requestBurst(kind.positive);
		if (big) {
			Fx.swordRain(now, 5000);
			Fx.skyBoost(now, 6000, 0xFFFFC83D);
			Fx.requestFireworks(3);
			Sound.fanfare();
			Sound.boom();
		} else if (kind.positive) {
			Sound.coin();
		} else {
			Sound.loss();
		}
	}

	/** A banner without money (TikTok follow, gift, viewer command, milestone...). */
	public static void pushCustom(String title, String sub, int color, Sprite icon, boolean big) {
		if (!Config.I.alertsEnabled) {
			return;
		}
		add(new Alert(title, sub, Double.NaN, true, color, icon, big, System.currentTimeMillis()));
		Sound.click(big ? 1.9f : 1.5f);
	}

	private static void add(Alert a) {
		ACTIVE.add(a);
		while (ACTIVE.size() > 8) {
			ACTIVE.remove(0);
		}
	}

	private static String clip(Font f, String s, int maxW) {
		String out = s;
		while (f.width(out) > maxW && out.length() > 1) {
			out = out.substring(0, out.length() - 1);
		}
		return out;
	}

	private static float easeOutBack(float x) {
		float s = 1.70158f;
		float u = x - 1;
		return 1 + (s + 1) * u * u * u + s * u * u;
	}

	public static void render(GuiGraphicsExtractor g, Font f, int sw, long now) {
		long duration = Config.I.alertSeconds * 1000L;
		ACTIVE.removeIf(a -> now - a.start() > duration);
		int idx = 0;
		for (int i = ACTIVE.size() - 1; i >= 0 && idx < 3; i--, idx++) {
			Alert a = ACTIVE.get(i);
			float t = now - a.start();
			float enter = easeOutBack(Math.min(1f, t / 450f));
			float exit = t > duration - 350 ? (t - (duration - 350)) / 350f : 0f;
			float alpha = 1f - exit;
			int x = (sw - W) / 2;
			int y = 6 + idx * 40 - (int) ((1f - enter) * (H + 14)) - (int) (exit * (H + 12));

			int acc = a.color();
			if (a.big()) {
				acc = Colors.hsv((now % 2000) / 2000f, 0.55f, 1f);
			}
			g.fill(x, y, x + W, y + H, Colors.fade(Theme.bg(), 0.94f * alpha));
			g.outline(x, y, W, H, Colors.fade(acc, 0.8f * alpha));
			g.fill(x, y, x + 3, y + H, Colors.fade(acc, alpha));
			a.icon().draw(g, x + 9, y + (H - a.icon().height() * 2) / 2, 2, alpha);

			g.text(f, clip(f, a.title(), W - 36), x + 30, y + 6, Colors.fade(Theme.WHITE, alpha), true);
			String line;
			if (Double.isNaN(a.amount())) {
				line = a.sub();
			} else {
				float p = Math.min(1f, t / 900f);
				float eased = 1f - (1f - p) * (1f - p) * (1f - p);
				line = (a.positive() ? "+$" : "-$") + Money.format(a.amount() * eased);
			}
			g.text(f, clip(f, line, W - 36), x + 30, y + 18, Colors.fade(acc, alpha), true);

			float remain = 1f - t / duration;
			g.fill(x + 3, y + H - 2, x + 3 + (int) ((W - 3) * Math.max(0f, remain)), y + H, Colors.fade(acc, 0.8f * alpha));
		}
	}
}
