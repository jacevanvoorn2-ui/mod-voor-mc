package nl.donuthud.client.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import nl.donuthud.client.Colors;
import nl.donuthud.client.Config;
import nl.donuthud.client.History;
import nl.donuthud.client.Sound;
import nl.donuthud.client.Theme;

/**
 * Viewers enter with the keyword, then a name reel slows down on the winner.
 * In giveaway mode the join command is the configurable !join, several winners can be drawn and
 * the result is saved in the giveaway history.
 */
public class RaffleGame extends AbstractGame {
	private static final Random RNG = new Random();
	private static final double DUR = 5500;

	private final boolean giveaway;
	private List<String> winners = new ArrayList<>();
	private int totalSteps;
	private int shownIdx;
	private int lastIdx = -1;

	public RaffleGame(boolean giveaway) {
		this.giveaway = giveaway;
	}

	@Override
	public String title() {
		return giveaway ? "GIVEAWAY" : "RAFFLE";
	}

	@Override
	public int maxEntries() {
		return 5000;
	}

	@Override
	public String keyword() {
		return giveaway ? Config.I.joinKeyword : Config.I.raffleKeyword;
	}

	@Override
	protected void onStart(long now) {
		int n = entries.size();
		List<String> pool = new ArrayList<>(entries);
		Collections.shuffle(pool, RNG);
		int count = giveaway ? Math.min(Config.I.giveawayWinners, n) : 1;
		winners = new ArrayList<>(pool.subList(0, count));
		int winnerIdx = entries.indexOf(winners.get(0));
		totalSteps = n * (6 + RNG.nextInt(3)) + winnerIdx;
		lastIdx = -1;
	}

	@Override
	public void update(long now) {
		if (state != State.RUNNING) {
			return;
		}
		double p = Math.min(1.0, (now - startMs) / DUR);
		double ease = 1 - Math.pow(1 - p, 3);
		shownIdx = (int) (ease * totalSteps);
		if (shownIdx != lastIdx) {
			lastIdx = shownIdx;
			Sound.click(1.4f);
		}
		if (p >= 1.0) {
			shownIdx = totalSteps;
			finish(now, (winners.size() > 1 ? "Winners: " : "Winner: ") + String.join(", ", winners));
			if (giveaway) {
				History.saveGiveaway(winners, entries.size());
			}
		}
	}

	private String nameAt(int i) {
		int n = entries.size();
		return entries.get(((i % n) + n) % n);
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int h, long now) {
		int n = entries.size();
		int cx = x + w / 2;
		int cy = y + h / 2;
		if (state == State.LOBBY) {
			String big = n + (n == 1 ? " entry" : " entries");
			g.text(f, big, cx - f.width(big) / 2, y + 10, Theme.accent(), true);
			for (int i = 0; i < Math.min(6, n); i++) {
				String name = entries.get(n - 1 - i);
				g.text(f, name, cx - f.width(name) / 2, y + 28 + i * 12, Colors.fade(Theme.WHITE, 1f - i * 0.14f), false);
			}
			return;
		}
		g.fill(x + 10, cy - 7, x + w - 10, cy + 7, Colors.alpha(Theme.accent(), 70));
		g.outline(x + 10, cy - 8, w - 20, 16, Theme.accent());
		for (int off = -2; off <= 2; off++) {
			String name = nameAt(shownIdx + off);
			boolean center = off == 0;
			int col = center ? Theme.WHITE : Colors.fade(Theme.GRAY, 0.7f - Math.abs(off) * 0.2f);
			String shown = clip(f, name, w - 30);
			g.text(f, shown, cx - f.width(shown) / 2, cy - 4 + off * 18, col, center);
		}
	}
}
