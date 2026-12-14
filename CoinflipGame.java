package nl.donuthud.client.game;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import nl.donuthud.client.Colors;
import nl.donuthud.client.Config;
import nl.donuthud.client.Sound;
import nl.donuthud.client.Theme;

/** Viewers vote heads or tails in chat, then the coin flips. A random voter of the winning side is named. */
public final class CoinflipGame extends AbstractGame {
	private static final Random RNG = new Random();
	private static final double DUR = 3200;

	private final Map<String, Integer> votes = new HashMap<>();
	private boolean heads;
	private int lastHalf = -1;

	@Override
	public String title() {
		return "COINFLIP";
	}

	@Override
	public int maxEntries() {
		return 5000;
	}

	@Override
	public int minEntries() {
		return 1;
	}

	@Override
	public String keyword() {
		return Config.I.headsKeyword;
	}

	@Override
	public void onMessage(String user, String message) {
		if (state != State.LOBBY) {
			return;
		}
		int side = message.equalsIgnoreCase(Config.I.headsKeyword) ? 0 : message.equalsIgnoreCase(Config.I.tailsKeyword) ? 1 : -1;
		if (side < 0) {
			return;
		}
		votes.put(user, side);
		if (entries.stream().noneMatch(e -> e.equalsIgnoreCase(user))) {
			entries.add(user);
		}
	}

	private int count(int side) {
		int c = 0;
		for (int v : votes.values()) {
			if (v == side) {
				c++;
			}
		}
		return c;
	}

	@Override
	protected void onStart(long now) {
		heads = RNG.nextBoolean();
		lastHalf = -1;
	}

	@Override
	public void update(long now) {
		if (state != State.RUNNING) {
			return;
		}
		double p = Math.min(1.0, (now - startMs) / DUR);
		int half = (int) (angle(p) / Math.PI);
		if (half != lastHalf) {
			lastHalf = half;
			Sound.click(1.6f);
		}
		if (p >= 1.0) {
			int side = heads ? 0 : 1;
			java.util.List<String> pool = new java.util.ArrayList<>();
			for (Map.Entry<String, Integer> e : votes.entrySet()) {
				if (e.getValue() == side) {
					pool.add(e.getKey());
				}
			}
			String who = pool.isEmpty() ? "nobody voted for it" : pool.get(RNG.nextInt(pool.size()));
			finish(now, (heads ? "HEADS" : "TAILS") + "!  " + (pool.isEmpty() ? who : "Winner: " + who));
		}
	}

	/** Total rotation in radians; slows down towards the end and ends on a half turn that matches the result. */
	private double angle(double p) {
		double ease = 1 - Math.pow(1 - p, 3);
		int turns = 6 + (heads ? 0 : 1);
		return ease * turns * Math.PI;
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int h, long now) {
		int cx = x + w / 2;
		int cy = y + h / 2 - 8;
		int r = 26;
		double p = state == State.LOBBY ? 0 : Math.min(1.0, (now - startMs) / DUR);
		double ang = state == State.LOBBY ? now * 0.0015 : angle(p);
		double squash = Math.abs(Math.cos(ang));
		boolean showHeads = Math.cos(ang) >= 0;
		int face = showHeads ? 0xFFFFC83D : 0xFFC98A00;
		for (int dy = -r; dy < r; dy++) {
			double yy = (dy + 0.5) / r;
			int half = (int) (r * squash * Math.sqrt(Math.max(0, 1 - yy * yy)));
			g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, face);
		}
		String label = showHeads ? "H" : "T";
		if (squash > 0.5) {
			g.text(f, label, cx - f.width(label) / 2, cy - 4, 0xFF5A3A00, false);
		}
		int bar = 10;
		int total = Math.max(1, votes.size());
		int hv = count(0);
		int tv = count(1);
		int by = y + h - 24;
		g.fill(x + 10, by, x + w - 10, by + bar, 0xFF202020);
		g.fill(x + 10, by, x + 10 + (int) ((w - 20) * (hv / (double) total)), by + bar, 0xFFFFC83D);
		g.text(f, Config.I.headsKeyword + ": " + hv, x + 10, by + 13, Colors.fade(Theme.WHITE, 0.9f), false);
		String t = Config.I.tailsKeyword + ": " + tv;
		g.text(f, t, x + w - 10 - f.width(t), by + 13, Colors.fade(Theme.WHITE, 0.9f), false);
	}
}
