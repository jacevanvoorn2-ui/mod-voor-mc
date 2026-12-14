package nl.donuthud.client.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import nl.donuthud.client.Colors;
import nl.donuthud.client.Config;
import nl.donuthud.client.Theme;

/** Chat voting: viewers type !1, !2, ... The bars grow live; start (or the lobby timer) closes the poll. */
public final class PollGame extends AbstractGame {
	private final List<String> options = new ArrayList<>(Config.I.pollOptions);
	private final String question = Config.I.pollQuestion;
	private final Map<String, Integer> votes = new HashMap<>();

	@Override
	public String title() {
		return "POLL";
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
		return "!1";
	}

	@Override
	public void onMessage(String user, String message) {
		if (state != State.LOBBY || !message.startsWith("!")) {
			return;
		}
		try {
			int n = Integer.parseInt(message.substring(1).trim());
			if (n >= 1 && n <= options.size()) {
				votes.put(user, n - 1);
				if (entries.stream().noneMatch(e -> e.equalsIgnoreCase(user))) {
					entries.add(user);
				}
			}
		} catch (NumberFormatException ignored) {
			// not a vote
		}
	}

	private int count(int option) {
		int c = 0;
		for (int v : votes.values()) {
			if (v == option) {
				c++;
			}
		}
		return c;
	}

	@Override
	protected void onStart(long now) {
		int best = 0;
		boolean tie = false;
		for (int i = 1; i < options.size(); i++) {
			if (count(i) > count(best)) {
				best = i;
				tie = false;
			} else if (count(i) == count(best)) {
				tie = true;
			}
		}
		finish(now, tie ? "Tie! " + count(best) + " votes each" : "Winner: " + options.get(best) + " (" + count(best) + ")");
	}

	@Override
	public void update(long now) {
		// votes are counted live
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int h, long now) {
		g.text(f, clip(f, question, w - 8), x + 4, y + 2, Theme.WHITE, true);
		int total = Math.max(1, votes.size());
		int rowH = Math.min(20, (h - 16) / Math.max(1, options.size()));
		for (int i = 0; i < options.size(); i++) {
			int ry = y + 16 + i * rowH;
			int c = count(i);
			g.fill(x + 4, ry, x + w - 4, ry + rowH - 3, 0xFF1A1A1A);
			int bar = (int) ((w - 8) * (c / (double) total));
			g.fill(x + 4, ry, x + 4 + bar, ry + rowH - 3, Colors.alpha(Colors.hsv(i * 0.17f + 0.1f, 0.6f, 0.9f), 190));
			String label = "!" + (i + 1) + "  " + options.get(i) + "  -  " + c;
			g.text(f, clip(f, label, w - 14), x + 8, ry + (rowH - 3 - 8) / 2, Theme.WHITE, true);
		}
	}
}
