package nl.donuthud.client.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import nl.donuthud.client.Colors;
import nl.donuthud.client.Config;
import nl.donuthud.client.Sound;
import nl.donuthud.client.Theme;

/**
 * Spin the wheel. The slices are either the prizes from the config (a random viewer from the
 * lobby gets the prize) or the viewers themselves.
 */
public final class WheelGame extends AbstractGame {
	private static final Random RNG = new Random();
	private static final double TWO_PI = Math.PI * 2;

	private List<String> slices = new ArrayList<>();
	private double theta;
	private double theta0;
	private double total;
	private double dur = 7000;
	private int lastIdx = -1;

	@Override
	public String title() {
		return "WHEEL OF FORTUNE";
	}

	@Override
	public int maxEntries() {
		return Config.I.wheelUsesViewers ? 12 : 200;
	}

	@Override
	public int minEntries() {
		return Config.I.wheelUsesViewers ? 2 : 1;
	}

	@Override
	public String keyword() {
		return Config.I.wheelKeyword;
	}

	private List<String> labels() {
		if (state != State.LOBBY) {
			return slices;
		}
		if (!Config.I.wheelUsesViewers) {
			return Config.I.wheelPrizes;
		}
		return entries.size() >= 2 ? entries : List.of("?", "?", "?", "?");
	}

	@Override
	protected void onStart(long now) {
		slices = new ArrayList<>(Config.I.wheelUsesViewers ? entries : Config.I.wheelPrizes);
		theta0 = theta;
		total = TWO_PI * (5 + RNG.nextDouble() * 3) + RNG.nextDouble() * TWO_PI;
		dur = 6500 + RNG.nextInt(1500);
		lastIdx = -1;
	}

	private static double mod(double a) {
		double r = a % TWO_PI;
		return r < 0 ? r + TWO_PI : r;
	}

	private static int pointerSlice(double th, int n) {
		double a = mod(-Math.PI / 2 - th);
		return Math.min(n - 1, (int) (a / (TWO_PI / n)));
	}

	@Override
	public void update(long now) {
		if (state == State.LOBBY) {
			theta = now * 0.0004;
			return;
		}
		if (state == State.DONE) {
			return;
		}
		double p = Math.min(1.0, (now - startMs) / dur);
		double ease = 1 - Math.pow(1 - p, 3);
		theta = theta0 + total * ease;
		int idx = pointerSlice(theta, slices.size());
		if (idx != lastIdx) {
			lastIdx = idx;
			Sound.click(1.1f);
		}
		if (p >= 1.0) {
			String label = slices.get(idx);
			if (Config.I.wheelUsesViewers) {
				finish(now, "Winner: " + label);
			} else {
				String viewer = entries.isEmpty() ? "nobody" : entries.get(RNG.nextInt(entries.size()));
				finish(now, "Prize: " + label + "  ->  " + viewer);
			}
		}
	}

	private static int sliceColor(int i) {
		return Colors.hsv(i * 0.618f, 0.62f, (i % 2 == 0) ? 1f : 0.86f);
	}

	private void disc(GuiGraphicsExtractor g, int cx, int cy, int r, int color) {
		for (int dy = -r; dy < r; dy++) {
			double yy = dy + 0.5;
			int half = (int) Math.sqrt(r * r - yy * yy);
			g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, color);
		}
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int h, long now) {
		List<String> labels = labels();
		int n = labels.size();
		int r = Math.min(h / 2 - 10, w / 2 - 10);
		int cx = x + w / 2;
		int cy = y + h / 2 + 4;
		double s = TWO_PI / n;

		disc(g, cx, cy, r + 2, Theme.accent());
		for (int dy = -r; dy < r; dy += 2) {
			double yy = dy + 1.0;
			int hx = (int) Math.sqrt(r * r - yy * yy);
			int runStart = -hx;
			int runIdx = (int) (mod(Math.atan2(yy, -hx + 0.5) - theta) / s) % n;
			for (int dx = -hx + 1; dx < hx; dx++) {
				int idx = (int) (mod(Math.atan2(yy, dx + 0.5) - theta) / s) % n;
				if (idx != runIdx) {
					g.fill(cx + runStart, cy + dy, cx + dx, cy + dy + 2, sliceColor(runIdx));
					runStart = dx;
					runIdx = idx;
				}
			}
			g.fill(cx + runStart, cy + dy, cx + hx, cy + dy + 2, sliceColor(runIdx));
		}

		int maxChars = n > 8 ? 4 : 7;
		for (int i = 0; i < n; i++) {
			double mid = theta + (i + 0.5) * s;
			String label = labels.get(i);
			if (label.length() > maxChars) {
				label = label.substring(0, maxChars);
			}
			int lx = cx + (int) (Math.cos(mid) * r * 0.64);
			int ly = cy + (int) (Math.sin(mid) * r * 0.64);
			g.text(f, label, lx - f.width(label) / 2, ly - 4, 0xFF101018, false);
		}

		disc(g, cx, cy, 7, Theme.bg());
		disc(g, cx, cy, 4, Theme.accent());
		for (int i = 0; i < 8; i++) {
			g.fill(cx - (7 - i), cy - r - 9 + i, cx + (7 - i) + 1, cy - r - 8 + i, 0xFFFFFFFF);
		}
	}
}
