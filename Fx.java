package nl.donuthud.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Particles (coins, sparks, confetti, fireworks), sprite rain and the temporary "sky boost". */
public final class Fx {
	private Fx() {
	}

	private static final Random RNG = new Random();
	private static final int MAX_PARTICLES = 450;

	private static final class P {
		float x;
		float y;
		float vx;
		float vy;
		float g;
		float life;
		long birth;
		int color;
		int size;
		Sprite sprite; // null = coloured square
		int px = 1;
		boolean fade = true;
	}

	private static final class Rain {
		final Sprite sprite;
		final int px;
		long until;

		Rain(Sprite sprite, int px, long until) {
			this.sprite = sprite;
			this.px = px;
			this.until = until;
		}
	}

	private static final List<P> PARTS = new ArrayList<>();
	private static final List<Rain> RAINS = new ArrayList<>();
	private static final List<Boolean> PENDING_BURSTS = new ArrayList<>();
	private static boolean pendingConfetti = false;
	private static int pendingFireworks = 0;

	public static long skyBoostUntil = 0;
	public static long skyBoostDur = 1;
	public static int skyBoostColor = 0xFFFFC83D;

	private static void add(P p) {
		PARTS.add(p);
		while (PARTS.size() > MAX_PARTICLES) {
			PARTS.remove(0);
		}
	}

	/** Coin/spark burst below the alert banner; positioned when the next frame is drawn. */
	public static void requestBurst(boolean positive) {
		PENDING_BURSTS.add(positive);
	}

	public static void requestConfetti() {
		pendingConfetti = true;
	}

	public static void requestFireworks(int count) {
		pendingFireworks += count;
	}

	public static void swordRain(long now, long durationMs) {
		rain(Sprite.SWORD, 2, now, durationMs);
	}

	/** Makes a sprite fall from the top of the screen for a while. */
	public static void rain(Sprite sprite, int px, long now, long durationMs) {
		for (Rain r : RAINS) {
			if (r.sprite == sprite) {
				r.until = Math.max(r.until, now + durationMs);
				return;
			}
		}
		RAINS.add(new Rain(sprite, px, now + durationMs));
	}

	public static void skyBoost(long now, long durationMs, int color) {
		skyBoostUntil = now + durationMs;
		skyBoostDur = durationMs;
		skyBoostColor = color;
	}

	private static void burst(int cx, int cy, boolean positive, long now) {
		for (int i = 0; i < 28; i++) {
			P p = new P();
			p.x = cx + RNG.nextInt(40) - 20;
			p.y = cy;
			p.vx = RNG.nextFloat() * 240 - 120;
			p.vy = -(60 + RNG.nextFloat() * 180);
			p.g = 520;
			p.life = 1100 + RNG.nextInt(800);
			p.birth = now;
			p.sprite = positive ? Sprite.COIN : Sprite.COIN_RED;
			add(p);
		}
	}

	public static void confetti(int cx, int cy, long now) {
		for (int i = 0; i < 70; i++) {
			P p = new P();
			p.x = cx;
			p.y = cy;
			p.vx = RNG.nextFloat() * 400 - 200;
			p.vy = -(80 + RNG.nextFloat() * 260);
			p.g = 420;
			p.life = 1800 + RNG.nextInt(1000);
			p.birth = now;
			p.size = 2 + RNG.nextInt(2);
			p.color = Colors.hsv(RNG.nextFloat(), 0.8f, 1f);
			add(p);
		}
	}

	private static void firework(int cx, int cy, long now) {
		int base = Colors.hsv(RNG.nextFloat(), 0.7f, 1f);
		for (int i = 0; i < 36; i++) {
			double a = i / 36.0 * Math.PI * 2;
			float sp = 60 + RNG.nextFloat() * 60;
			P p = new P();
			p.x = cx;
			p.y = cy;
			p.vx = (float) (Math.cos(a) * sp);
			p.vy = (float) (Math.sin(a) * sp);
			p.g = 90;
			p.life = 900 + RNG.nextInt(500);
			p.birth = now;
			p.size = 2;
			p.color = i % 3 == 0 ? 0xFFFFFFFF : base;
			add(p);
		}
	}

	private static void spawnRain(Rain r, int w, long now) {
		P p = new P();
		p.x = RNG.nextInt(Math.max(1, w));
		p.y = -18;
		p.vx = RNG.nextFloat() * 60 - 30;
		p.vy = 150 + RNG.nextFloat() * 160;
		p.g = 0;
		p.life = 6500;
		p.birth = now;
		p.sprite = r.sprite;
		p.px = r.px;
		p.fade = false;
		add(p);
	}

	public static void render(GuiGraphicsExtractor g, int w, int h, long now) {
		for (boolean positive : PENDING_BURSTS) {
			burst(w / 2, 28, positive, now);
		}
		PENDING_BURSTS.clear();
		if (pendingConfetti) {
			pendingConfetti = false;
			confetti(w / 2, h / 3, now);
		}
		while (pendingFireworks > 0) {
			pendingFireworks--;
			firework(w / 5 + RNG.nextInt(Math.max(1, w * 3 / 5)), h / 6 + RNG.nextInt(Math.max(1, h / 4)), now);
		}

		for (Iterator<Rain> ri = RAINS.iterator(); ri.hasNext();) {
			Rain r = ri.next();
			if (now > r.until) {
				ri.remove();
			} else if (RNG.nextFloat() < 0.3f) {
				spawnRain(r, w, now);
			}
		}

		Iterator<P> it = PARTS.iterator();
		while (it.hasNext()) {
			P p = it.next();
			float ms = now - p.birth;
			float t = ms / 1000f;
			if (ms > p.life) {
				it.remove();
				continue;
			}
			float x = p.x + p.vx * t;
			float y = p.y + p.vy * t + 0.5f * p.g * t * t;
			if (y > h + 24 || x < -24 || x > w + 24) {
				it.remove();
				continue;
			}
			float alpha = p.fade ? 1f - (ms / p.life) * (ms / p.life) : 1f;
			if (p.sprite != null) {
				p.sprite.draw(g, (int) x, (int) y, p.px, alpha);
			} else {
				g.fill((int) x, (int) y, (int) x + p.size, (int) y + p.size, Colors.fade(p.color, alpha));
			}
		}
	}
}
