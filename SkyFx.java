package nl.donuthud.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Animated sky layers drawn over the top part of the screen, behind the HUD.
 * It is an overlay (the real sun and moon come from the "DonutHUD Skies" resource pack).
 * Every preset is built from a few small layers and takes an intensity k (0..1.5) so two
 * presets can be cross-faded when the sky cycles automatically.
 */
public final class SkyFx {
	private SkyFx() {
	}

	public static final String[] NAMES = {
			"Off", "Sunset", "Nebula", "Toxic Storm", "Ice Crystal", "Blood Moon", "Aurora", "Starfield",
			"Cotton Candy", "Cyber Sunset", "Galaxy", "Golden Fireflies", "Sakura", "Thunderstorm", "Donut Sky", "Theme Glow"
	};

	private static final long FADE_MS = 2500;

	// ------------------------------------------------------------------ entry points

	/** Index of the preset that is currently shown (after cycling). */
	public static int active(long now) {
		Config c = Config.I;
		if (!c.skyCycle) {
			return c.skyPreset;
		}
		long slot = Math.max(10, c.skyCycleSeconds) * 1000L;
		return 1 + (int) ((now / slot) % (NAMES.length - 1));
	}

	public static void render(GuiGraphicsExtractor g, int w, int h, long now) {
		Config c = Config.I;
		float vis = SkyGate.visibility(now);
		float k = c.skyIntensity / 100f * vis;

		if (now < Fx.skyBoostUntil) {
			float t = (Fx.skyBoostUntil - now) / (float) Fx.skyBoostDur;
			gradient(g, w, h, Fx.skyBoostColor, 0xFFFF4DDB, Math.max(0.35f, t) * 1.2f, 0.7f);
			aurora(g, w, h, now, 1f, 0);
			stars(g, w, h, now, 1f, 2);
			return;
		}
		if (vis < 0.02f) {
			return;
		}
		if (!c.skyCycle) {
			draw(g, w, h, now, c.skyPreset, k);
			return;
		}
		long slot = Math.max(10, c.skyCycleSeconds) * 1000L;
		long inSlot = now % slot;
		int cur = active(now);
		if (inSlot > slot - FADE_MS) {
			float t = (inSlot - (slot - FADE_MS)) / (float) FADE_MS;
			int next = 1 + (int) (((now + FADE_MS) / slot) % (NAMES.length - 1));
			draw(g, w, h, now, cur, k * (1f - t));
			draw(g, w, h, now, next, k * t);
		} else if (inSlot < FADE_MS) {
			draw(g, w, h, now, cur, k * Math.min(1f, inSlot / (float) FADE_MS));
		} else {
			draw(g, w, h, now, cur, k);
		}
	}

	private static void draw(GuiGraphicsExtractor g, int w, int h, long now, int preset, float k) {
		if (preset <= 0 || k <= 0.01f) {
			return;
		}
		switch (preset) {
			case 1: // Sunset
				gradient3(g, w, h, 0xFF4B1D8F, 0xFFFF5E62, 0xFFFFB347, k, 0.66f);
				sunOrb(g, (int) (w * 0.22f), (int) (h * 0.30f), 13, 0xFFFFD27A, k);
				clouds(g, w, h, now, 0xFFFFC2A0, k * 0.8f, 4, 11);
				break;
			case 2: // Nebula
				gradient3(g, w, h, 0xFF2A0A5E, 0xFF7B2FF7, 0xFF2B59FF, k, 0.64f);
				cloudBlobs(g, w, h, now, 0xFFC77DFF, k, 5, 3);
				stars(g, w, h, now, k, 3);
				break;
			case 3: // Toxic Storm
				gradient3(g, w, h, 0xFF0B2B0B, 0xFF39D353, 0xFF00A86B, k * (0.85f + 0.15f * (float) Math.sin(now / 700.0)), 0.6f);
				clouds(g, w, h, now, 0xFF2E5E2E, k, 5, 17);
				lightning(g, w, h, now, k, 0xFFB6FF9E);
				break;
			case 4: // Ice Crystal
				gradient3(g, w, h, 0xFF0B2A5E, 0xFF7FE3FF, 0xFFB8F1FF, k, 0.6f);
				stars(g, w, h, now, k, 2);
				snow(g, w, h, now, k, 60, 0xFFFFFFFF);
				break;
			case 5: // Blood Moon
				gradient3(g, w, h, 0xFF150008, 0xFFB00020, 0xFF5A0010, k, 0.62f);
				moon(g, w, h, now, k);
				clouds(g, w, h, now, 0xFF3A0008, k, 4, 23);
				break;
			case 6: // Aurora
				gradient(g, w, h, 0xFF050A2A, 0xFF050A2A, k * 0.85f, 0.55f);
				aurora(g, w, h, now, k, 0);
				aurora(g, w, h, now + 4000, k * 0.6f, 1);
				stars(g, w, h, now, k * 0.8f, 3);
				break;
			case 7: // Starfield
				gradient(g, w, h, 0xFF03030F, 0xFF05051A, k, 0.6f);
				stars(g, w, h, now, k, 3);
				shootingStar(g, w, h, now, k, 0);
				shootingStar(g, w, h, now + 3500, k, 1);
				break;
			case 8: // Cotton Candy
				gradient3(g, w, h, 0xFFFF8FD6, 0xFFB8A1FF, 0xFF7FE3FF, k, 0.64f);
				cloudBlobs(g, w, h, now, 0xFFFFFFFF, k, 6, 5);
				break;
			case 9: // Cyber Sunset
				gradient3(g, w, h, 0xFF14004B, 0xFFFF2E93, 0xFFFFB000, k, 0.62f);
				retroSun(g, (int) (w * 0.5f), (int) (h * 0.30f), 22, k);
				stars(g, w, h, now, k * 0.7f, 1);
				break;
			case 10: // Galaxy
				gradient(g, w, h, 0xFF020214, 0xFF0B1450, k, 0.65f);
				galaxy(g, w, h, now, k);
				stars(g, w, h, now, k, 3);
				break;
			case 11: // Golden Fireflies
				gradient3(g, w, h, 0xFF1B1030, 0xFF7A4A1E, 0xFFFFB347, k * 0.9f, 0.62f);
				fireflies(g, w, h, now, k);
				break;
			case 12: // Sakura
				gradient3(g, w, h, 0xFFFFC2E1, 0xFFFF9EC7, 0xFFFFE0EE, k, 0.6f);
				petals(g, w, h, now, k);
				break;
			case 13: // Thunderstorm
				gradient3(g, w, h, 0xFF0A0F1A, 0xFF3B4A63, 0xFF1F2A3D, k, 0.64f);
				clouds(g, w, h, now, 0xFF1F2733, k, 6, 29);
				rain(g, w, h, now, k);
				lightning(g, w, h, now, k, 0xFFFFFFFF);
				break;
			case 14: // Donut Sky
				gradient3(g, w, h, 0xFFFF8FC8, 0xFFFFC2E1, 0xFFFFF0B3, k, 0.62f);
				donuts(g, w, h, now, k);
				sprinkles(g, w, h, now, k);
				break;
			default: // Theme Glow
				int acc = Theme.accent();
				gradient3(g, w, h, Colors.mix(0xFF000000, acc, 0.45f), acc, Colors.mix(acc, 0xFFFFFFFF, 0.5f), k, 0.6f);
				stars(g, w, h, now, k * 0.8f, 2);
				break;
		}
	}

	// ------------------------------------------------------------------ building blocks

	private static int a(float k, int max) {
		return (int) (max * Math.max(0f, Math.min(1.5f, k)));
	}

	private static void gradient(GuiGraphicsExtractor g, int w, int h, int top, int bottom, float k, float frac) {
		g.fillGradient(0, 0, w, (int) (h * frac), Colors.alpha(top, a(k, 150)), Colors.alpha(bottom, 0));
	}

	/** top -> mid -> fade out. */
	private static void gradient3(GuiGraphicsExtractor g, int w, int h, int top, int mid, int low, float k, float frac) {
		int y1 = (int) (h * frac * 0.45f);
		int y2 = (int) (h * frac);
		g.fillGradient(0, 0, w, y1, Colors.alpha(top, a(k, 175)), Colors.alpha(mid, a(k, 140)));
		g.fillGradient(0, y1, w, y2, Colors.alpha(mid, a(k, 140)), Colors.alpha(low, 0));
	}

	/** Filled circle drawn in 2-pixel rows (half the draw calls of 1-pixel rows). */
	private static void disc(GuiGraphicsExtractor g, int cx, int cy, int r, int color) {
		for (int dy = -r; dy < r; dy += 2) {
			double yy = dy + 1.0;
			int half = (int) Math.sqrt(Math.max(0, r * r - yy * yy));
			g.fill(cx - half, cy + dy, cx + half, cy + dy + 2, color);
		}
	}

	private static void ellipse(GuiGraphicsExtractor g, int cx, int cy, int rx, int ry, int color) {
		for (int dy = -ry; dy < ry; dy += 2) {
			double yy = (dy + 1.0) / ry;
			int half = (int) (rx * Math.sqrt(Math.max(0, 1 - yy * yy)));
			g.fill(cx - half, cy + dy, cx + half, cy + dy + 2, color);
		}
	}

	private static void sunOrb(GuiGraphicsExtractor g, int cx, int cy, int r, int color, float k) {
		for (int i = 4; i >= 1; i--) {
			disc(g, cx, cy, r + i * 7, Colors.alpha(color, a(k, 22)));
		}
		disc(g, cx, cy, r, Colors.alpha(color, a(k, 235)));
		disc(g, cx, cy, r - 4, Colors.alpha(0xFFFFFFFF, a(k, 160)));
	}

	private static void clouds(GuiGraphicsExtractor g, int w, int h, long now, int color, float k, int count, int seed) {
		for (int i = 0; i < count; i++) {
			float speed = 0.004f + (i % 3) * 0.003f;
			int span = w + 120;
			int x = (int) (((i * 977L + seed * 131L) % span + now * speed) % span) - 60;
			int y = (int) (h * (0.06f + ((i * 37 + seed) % 40) / 100f * 0.55f));
			int c = Colors.alpha(color, a(k, 85));
			ellipse(g, x, y, 34 + (i % 3) * 8, 5, c);
			ellipse(g, x - 14, y - 3, 18, 4, c);
			ellipse(g, x + 16, y - 2, 20, 4, c);
		}
	}

	private static void cloudBlobs(GuiGraphicsExtractor g, int w, int h, long now, int color, float k, int count, int seed) {
		for (int i = 0; i < count; i++) {
			float speed = 0.002f + (i % 3) * 0.0015f;
			int span = w + 200;
			int x = (int) (((i * 1237L + seed * 313L) % span + now * speed) % span) - 100;
			int y = (int) (h * (0.05f + ((i * 53 + seed * 7) % 50) / 100f * 0.5f));
			for (int j = 3; j >= 1; j--) {
				ellipse(g, x, y, 22 + j * 16, 6 + j * 4, Colors.alpha(color, a(k, 26)));
			}
		}
	}

	private static void stars(GuiGraphicsExtractor g, int w, int h, long now, float k, int layers) {
		int maxY = Math.max(1, (int) (h * 0.5f));
		for (int layer = 0; layer < layers; layer++) {
			float speed = 0.0015f * (layer + 1);
			for (int i = 0; i < 26; i++) {
				int id = i + layer * 41;
				int x = (int) (((id * 7919L) % Math.max(1, w) - now * speed) % Math.max(1, w));
				if (x < 0) {
					x += w;
				}
				int y = (int) ((id * 104729L) % maxY);
				float tw = 0.35f + 0.65f * (float) Math.abs(Math.sin(now / 450.0 + id * 1.7));
				int c = Colors.argb((int) (255 * tw * Math.min(1f, k + 0.3f)), 255, 255, 255);
				int s = (layer == layers - 1 && i % 5 == 0) ? 2 : 1;
				g.fill(x, y, x + s, y + s, c);
			}
		}
	}

	private static void aurora(GuiGraphicsExtractor g, int w, int h, long now, float k, int variant) {
		for (int x = 0; x < w; x += 4) {
			double ph = variant * 1.7;
			float wave = (float) (Math.sin(x * 0.02 + now * 0.0006 + ph) + Math.sin(x * 0.013 - now * 0.0009 + ph));
			int y0 = (int) (h * (0.06f + variant * 0.07f) + wave * h * 0.03f);
			int hh = (int) (h * 0.22f + Math.sin(x * 0.03 + now * 0.001 + ph) * h * 0.05f);
			float hue = 0.33f + 0.27f * (0.5f + 0.5f * (float) Math.sin(x * 0.01 + now * 0.0004 + ph)) + variant * 0.15f;
			int c = Colors.hsv(hue, 0.7f, 1f);
			int al = a(k, 105);
			g.fillGradient(x, y0, x + 4, y0 + hh / 2, Colors.alpha(c, 0), Colors.alpha(c, al));
			g.fillGradient(x, y0 + hh / 2, x + 4, y0 + hh, Colors.alpha(c, al), Colors.alpha(c, 0));
		}
	}

	private static void moon(GuiGraphicsExtractor g, int w, int h, long now, float k) {
		int cx = (int) (w * 0.78f);
		int cy = (int) (h * 0.14f);
		for (int i = 4; i >= 1; i--) {
			disc(g, cx, cy, 15 + i * 8, Colors.alpha(0xFFFF2030, a(k, 20)));
		}
		float pulse = 0.88f + 0.12f * (float) Math.sin(now / 900.0);
		disc(g, cx, cy, 15, Colors.argb((int) (235 * pulse * Math.min(1f, k + 0.2f)), 255, 60, 70));
		disc(g, cx - 5, cy - 4, 3, Colors.argb(a(k, 70), 150, 0, 20));
		disc(g, cx + 5, cy + 4, 2, Colors.argb(a(k, 70), 150, 0, 20));
	}

	private static void retroSun(GuiGraphicsExtractor g, int cx, int cy, int r, float k) {
		for (int dy = -r; dy < r; dy++) {
			if (dy > 2 && ((dy - 2) % 6) >= 4) {
				continue; // horizontal cut-outs
			}
			double yy = dy + 0.5;
			int half = (int) Math.sqrt(r * r - yy * yy);
			float t = (dy + r) / (2f * r);
			int c = Colors.mix(0xFFFFE14D, 0xFFFF2E93, t);
			g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, Colors.alpha(c, a(k, 235)));
		}
	}

	private static void shootingStar(GuiGraphicsExtractor g, int w, int h, long now, float k, int variant) {
		long cycle = now % (7000 + variant * 1700);
		if (cycle > 900) {
			return;
		}
		float t = cycle / 900f;
		int x = (int) (w * (0.9f - variant * 0.35f) - t * w * 0.5f);
		int y = (int) (h * (0.05f + variant * 0.1f) + t * h * 0.25f);
		for (int i = 0; i < 12; i++) {
			g.fill(x + i * 2, y - i, x + i * 2 + 2, y - i + 1, Colors.argb((int) (255 * (1 - i / 12f) * (1 - t) * Math.min(1f, k)), 255, 255, 255));
		}
	}

	private static void galaxy(GuiGraphicsExtractor g, int w, int h, long now, float k) {
		int cx = w / 2;
		int cy = (int) (h * 0.2f);
		double rot = now * 0.00007;
		for (int arm = 0; arm < 3; arm++) {
			for (int t = 0; t < 55; t++) {
				double r = 4 + t * 1.5;
				double ang = arm * (Math.PI * 2 / 3) + t * 0.11 + rot;
				int x = cx + (int) (Math.cos(ang) * r * 1.6);
				int y = cy + (int) (Math.sin(ang) * r * 0.45);
				int c = Colors.hsv(0.62f + t * 0.004f + arm * 0.05f, 0.45f, 1f);
				int s = t % 9 == 0 ? 2 : 1;
				g.fill(x, y, x + s, y + s, Colors.alpha(c, a(k, 215 - t * 2)));
			}
		}
		disc(g, cx, cy, 9, Colors.alpha(0xFFFFE9B0, a(k, 60)));
		disc(g, cx, cy, 4, Colors.alpha(0xFFFFFFFF, a(k, 200)));
	}

	private static void fireflies(GuiGraphicsExtractor g, int w, int h, long now, float k) {
		for (int i = 0; i < 24; i++) {
			double tx = now / 9000.0 * (0.5 + i * 0.07) + i;
			double ty = now / 7000.0 * (0.4 + i * 0.05) + i * 2;
			int x = (int) (w * (0.5 + 0.46 * Math.sin(tx)));
			int y = (int) (h * (0.08 + 0.42 * (0.5 + 0.5 * Math.sin(ty))));
			float glow = 0.4f + 0.6f * (float) Math.abs(Math.sin(now / 600.0 + i));
			g.fill(x - 2, y - 2, x + 3, y + 3, Colors.alpha(0xFFFFE680, a(k * glow, 45)));
			g.fill(x, y, x + 2, y + 2, Colors.alpha(0xFFFFF6C2, a(k * glow, 240)));
		}
	}

	private static void petals(GuiGraphicsExtractor g, int w, int h, long now, float k) {
		int fall = Math.max(1, (int) (h * 0.62f));
		for (int i = 0; i < 40; i++) {
			float speed = 0.012f + (i % 5) * 0.004f;
			int y = (int) ((now * speed + i * 211L) % fall);
			int x = (int) (((i * 7919L) % Math.max(1, w)) + Math.sin(now / 900.0 + i) * 14);
			int c = (i % 3 == 0) ? 0xFFFFFFFF : 0xFFFF7EB6;
			g.fill(x, y, x + 3, y + 2, Colors.alpha(c, a(k, 230)));
		}
	}

	private static void snow(GuiGraphicsExtractor g, int w, int h, long now, float k, int count, int color) {
		int fall = Math.max(1, (int) (h * 0.6f));
		for (int i = 0; i < count; i++) {
			float speed = 0.01f + (i % 4) * 0.004f;
			int y = (int) ((now * speed + i * 173L) % fall);
			int x = (int) (((i * 6007L) % Math.max(1, w)) + Math.sin(now / 1300.0 + i) * 8);
			int s = i % 4 == 0 ? 2 : 1;
			g.fill(x, y, x + s, y + s, Colors.alpha(color, a(k, 230)));
		}
	}

	private static void rain(GuiGraphicsExtractor g, int w, int h, long now, float k) {
		int fall = Math.max(1, (int) (h * 0.7f));
		for (int i = 0; i < 70; i++) {
			int y = (int) ((now * (0.35f + (i % 4) * 0.08f) + i * 97L) % fall);
			int x = (int) (((i * 4999L) % Math.max(1, w)) - y / 6);
			g.fill(x, y, x + 1, y + 6, Colors.alpha(0xFFB8D4FF, a(k, 120)));
		}
	}

	private static void sprinkles(GuiGraphicsExtractor g, int w, int h, long now, float k) {
		int fall = Math.max(1, (int) (h * 0.62f));
		int[] cols = {0xFFFFFFFF, 0xFF6BE3FF, 0xFFFFE680, 0xFFB38CFF, 0xFFFF5E8A};
		for (int i = 0; i < 36; i++) {
			int y = (int) ((now * (0.015f + (i % 4) * 0.005f) + i * 149L) % fall);
			int x = (int) (((i * 5521L) % Math.max(1, w)) + Math.sin(now / 1100.0 + i) * 6);
			g.fill(x, y, x + 1, y + 3, Colors.alpha(cols[i % cols.length], a(k, 230)));
		}
	}

	private static void donuts(GuiGraphicsExtractor g, int w, int h, long now, float k) {
		for (int i = 0; i < 5; i++) {
			int span = w + 80;
			float speed = 0.006f + i * 0.002f;
			int x = (int) (((i * 1913L) % span + now * speed) % span) - 40;
			int y = (int) (h * (0.07f + i * 0.055f) + Math.sin(now / 1200.0 + i * 2) * 5);
			Sprite.DONUT.draw(g, x, y, 2, Math.min(1f, k));
		}
	}

	private static void lightning(GuiGraphicsExtractor g, int w, int h, long now, float k, int color) {
		long period = 5200;
		long bucket = now / period;
		long inCycle = now % period;
		long startAt = 600 + (bucket * 7919L) % 3200;
		long dt = inCycle - startAt;
		if (dt < 0 || dt > 420) {
			return;
		}
		float fade = 1f - dt / 420f;
		boolean flicker = (dt / 70) % 2 == 0;
		g.fill(0, 0, w, (int) (h * 0.55f), Colors.alpha(color, a(k * fade * (flicker ? 1f : 0.5f), 70)));
		int x = (int) (w * (0.15f + ((bucket * 131L) % 70) / 100f));
		int y = 0;
		int target = (int) (h * 0.5f);
		long seed = bucket * 31L;
		while (y < target) {
			int step = 5 + (int) ((seed >> 3) % 5);
			seed = seed * 6364136223846793005L + 1442695040888963407L;
			int dx = (int) ((seed >>> 33) % 9) - 4;
			g.fill(x, y, x + 2, y + step, Colors.alpha(0xFFFFFFFF, a(k * fade, 240)));
			g.fill(x - 1, y, x + 3, y + step, Colors.alpha(color, a(k * fade, 60)));
			x += dx;
			y += step;
		}
	}
}
