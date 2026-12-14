package nl.donuthud.client;

import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import nl.donuthud.client.game.GameManager;

/** Draws all HUD panels, alerts and particles. Positions come from the layout in the config. */
public final class Hud {
	private Hud() {
	}

	private static double displayProfit = 0;

	public static void renderSky(GuiGraphicsExtractor g, DeltaTracker dt) {
		SkyFx.render(g, g.guiWidth(), g.guiHeight(), System.currentTimeMillis());
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
		Minecraft mc = Minecraft.getInstance();
		Font f = mc.font;
		long now = System.currentTimeMillis();
		int sw = g.guiWidth();
		int sh = g.guiHeight();

		Sound.pump(now);
		Stats.tick(now);
		Config c = Config.I;
		if (c.hudEnabled) {
			profit(g, f, sw, sh, now);
			if (c.showGraph) {
				graph(g, f, sw, sh);
			}
			if (c.showBoard) {
				board(g, f, sw, sh);
			}
		}
		if (c.showFeed) {
			tiktok(g, f, sw, sh, now);
		}
		GameManager.render(g, f, sw, sh, now);
		PayConfirm.render(g, f, sw, sh, now);
		Alerts.render(g, f, sw, now);
		Fx.render(g, sw, sh, now);
	}

	private static int panelBg() {
		return Colors.fade(Theme.bg(), Config.I.hudOpacity / 100f);
	}

	private static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, long now) {
		int acc = Theme.accent();
		g.fill(x, y, x + w, y + h, panelBg());
		g.fill(x, y, x + w, y + 2, acc);
		g.outline(x, y, w, h, Colors.fade(acc, 0.6f));
	}

	private static void line(GuiGraphicsExtractor g, Font f, int x, int y, int w, String label, String value, int color) {
		g.text(f, label, x + 6, y, Theme.GRAY, false);
		g.text(f, value, x + w - 6 - f.width(value), y, color, false);
	}

	private static String clip(Font f, String s, int maxW) {
		String out = s;
		while (f.width(out) > maxW && out.length() > 1) {
			out = out.substring(0, out.length() - 1);
		}
		return out;
	}

	// ---------------------------------------------------------------- sizes (also used by the layout editor)

	public static int profitHeight() {
		Config c = Config.I;
		int recent = c.showRecent ? Math.min(3, ProfitTracker.recent(3).size()) : 0;
		int lines = c.compactHud ? (c.showRate ? 2 : 1) : 3 + (c.showRate ? 1 : 0);
		return 6 + 12 + 14 + lines * 10 + (c.goal > 0 ? 16 : 0) + (recent > 0 ? recent * 10 + 4 : 0) + 4;
	}

	public static int boardHeight() {
		return 14 + Math.max(1, Math.min(5, Stats.topPayers(5).size())) * 10 + 4;
	}

	// ---------------------------------------------------------------- panels

	private static void profit(GuiGraphicsExtractor g, Font f, int sw, int sh, long now) {
		Config c = Config.I;
		double target = ProfitTracker.profit();
		displayProfit += (target - displayProfit) * 0.12;
		if (Math.abs(target - displayProfit) < 0.5) {
			displayProfit = target;
		}
		int acc = Theme.accent();
		int w = Layout.PROFIT_W;
		int h = profitHeight();
		int x = Layout.x(c.profitX, w, sw);
		int y = Layout.y(c.profitY, h, sh);
		frame(g, x, y, w, h, now);

		int cy = y + 6;
		Sprite.COIN.draw(g, x + 5, cy, 1, 1f);
		g.text(f, "TheSpearMace's Donutmod", x + 15, cy, acc, true);
		cy += 12;

		int col = displayProfit >= 0 ? Theme.GREEN : Theme.RED;
		g.text(f, Money.signed(displayProfit), x + 6, cy + 1, col, true);
		g.text(f, "net profit", x + w - 6 - f.width("net profit"), cy + 1, Theme.GRAY, false);
		cy += 14;

		if (c.compactHud) {
			String both = "+$" + Money.format(ProfitTracker.earned()) + "  -$" + Money.format(ProfitTracker.spent());
			g.text(f, both, x + 6, cy, Theme.WHITE, false);
			cy += 10;
			if (c.showRate) {
				line(g, f, x, cy, w, "Per hour", Money.signed(ProfitTracker.perHour()), Theme.WHITE);
				cy += 10;
			}
		} else {
			line(g, f, x, cy, w, "Income", "+$" + Money.format(ProfitTracker.earned()), Theme.GREEN);
			cy += 10;
			line(g, f, x, cy, w, "Expenses", "-$" + Money.format(ProfitTracker.spent()), Theme.RED);
			cy += 10;
			if (c.showRate) {
				line(g, f, x, cy, w, "Per hour", Money.signed(ProfitTracker.perHour()), Theme.WHITE);
				cy += 10;
			}
			line(g, f, x, cy, w, "Session", Money.duration(now - ProfitTracker.startMs), Theme.WHITE);
			cy += 10;
		}

		if (c.goal > 0) {
			double frac = Math.max(0, Math.min(1, ProfitTracker.profit() / c.goal));
			g.text(f, "Goal $" + Money.format(c.goal) + "  " + (int) (frac * 100) + "%", x + 6, cy + 1, Theme.GRAY, false);
			g.fill(x + 6, cy + 11, x + w - 6, cy + 14, 0xFF202030);
			g.fill(x + 6, cy + 11, x + 6 + (int) ((w - 12) * frac), cy + 14, frac >= 1 ? Theme.GREEN : acc);
			cy += 16;
		}

		List<ProfitTracker.Entry> recent = c.showRecent ? ProfitTracker.recent(3) : List.of();
		if (!recent.isEmpty()) {
			cy += 4;
			for (ProfitTracker.Entry e : recent) {
				String s = (e.kind().positive ? "+$" : "-$") + Money.format(e.amount()) + (e.who() != null ? " " + e.who() : "");
				g.text(f, clip(f, s, w - 12), x + 6, cy, e.kind().positive ? Theme.GREEN : Theme.RED, false);
				cy += 10;
			}
		}
	}

	private static void graph(GuiGraphicsExtractor g, Font f, int sw, int sh) {
		Config c = Config.I;
		int w = Layout.GRAPH_W;
		int h = Layout.GRAPH_H;
		int x = Layout.x(c.graphX, w, sw);
		int y = Layout.y(c.graphY, h, sh);
		frame(g, x, y, w, h, 0);
		g.text(f, "Profit graph", x + 5, y + 4, Theme.accent(), true);

		List<Double> data = new java.util.ArrayList<>(Stats.SAMPLES);
		data.add(ProfitTracker.profit());
		int bars = Math.min(data.size(), (w - 10) / 2);
		List<Double> shown = data.subList(data.size() - bars, data.size());
		double max = 1;
		double min = 0;
		for (double v : shown) {
			max = Math.max(max, v);
			min = Math.min(min, v);
		}
		int top = y + 16;
		int bottom = y + h - 4;
		int plotH = bottom - top;
		double range = max - min;
		int zero = top + (int) (plotH * (max / range));
		g.fill(x + 5, zero, x + w - 5, zero + 1, 0x60FFFFFF);
		int bx = x + 5;
		for (double v : shown) {
			int len = (int) (Math.abs(v) / range * plotH);
			len = Math.max(v == 0 ? 0 : 1, len);
			if (v >= 0) {
				g.fill(bx, zero - len, bx + 1, zero, Theme.GREEN);
			} else {
				g.fill(bx, zero + 1, bx + 1, zero + 1 + len, Theme.RED);
			}
			bx += 2;
		}
	}

	private static void board(GuiGraphicsExtractor g, Font f, int sw, int sh) {
		Config c = Config.I;
		int w = Layout.BOARD_W;
		int h = boardHeight();
		int x = Layout.x(c.boardX, w, sw);
		int y = Layout.y(c.boardY, h, sh);
		frame(g, x, y, w, h, 0);
		g.text(f, "Top payers", x + 5, y + 4, Theme.accent(), true);
		int cy = y + 15;
		List<java.util.Map.Entry<String, Double>> top = Stats.topPayers(5);
		if (top.isEmpty()) {
			g.text(f, "nobody yet", x + 5, cy, Theme.GRAY, false);
			return;
		}
		int rank = 1;
		for (java.util.Map.Entry<String, Double> e : top) {
			String val = "$" + Money.format(e.getValue());
			String name = clip(f, rank + ". " + e.getKey(), w - 14 - f.width(val));
			g.text(f, name, x + 5, cy, Theme.WHITE, false);
			g.text(f, val, x + w - 5 - f.width(val), cy, Theme.GREEN, false);
			cy += 10;
			rank++;
		}
	}

	private static void tiktok(GuiGraphicsExtractor g, Font f, int sw, int sh, long now) {
		Config c = Config.I;
		TikTokManager.State st = TikTokManager.state();
		List<TikTokFeed.Msg> msgs = TikTokFeed.recent(5, now);
		if (st == TikTokManager.State.DISCONNECTED && msgs.isEmpty()) {
			return;
		}
		int w = Layout.FEED_W;
		boolean goal = c.followGoal > 0 && st == TikTokManager.State.CONNECTED;
		int h = 14 + 10 + msgs.size() * 10 + (goal ? 14 : 0) + 4;
		int x = Layout.x(c.feedX, w, sw);
		int y = Layout.y(c.feedY, h, sh);
		int acc = Theme.accent();
		frame(g, x, y, w, h, now);

		int dot = st == TikTokManager.State.CONNECTED ? Theme.GREEN
				: st == TikTokManager.State.ERROR ? Theme.RED : 0xFFFFC83D;
		g.fill(x + 5, y + 6, x + 10, y + 11, dot);
		g.text(f, "TikTok LIVE", x + 13, y + 4, acc, true);
		if (st == TikTokManager.State.CONNECTED) {
			String info = TikTokEvents.viewers + " viewers  " + Money.duration(now - TikTokManager.connectedSince());
			g.text(f, clip(f, info, w - 80), x + w - 5 - f.width(clip(f, info, w - 80)), y + 4, Theme.GRAY, false);
		}
		int cy = y + 15;
		g.text(f, clip(f, TikTokManager.message(), w - 10), x + 5, cy, Theme.GRAY, false);
		cy += 10;
		for (TikTokFeed.Msg m : msgs) {
			float age = (now - m.time()) / 30000f;
			int ucol = Colors.fade(Colors.hsv((m.user().hashCode() & 0xFFFF) / 65536f, 0.45f, 1f), 1f - age * 0.6f);
			String u = m.user() + ": ";
			g.text(f, u, x + 5, cy, ucol, false);
			g.text(f, clip(f, m.text(), w - 10 - f.width(u)), x + 5 + f.width(u), cy, Colors.fade(Theme.WHITE, 1f - age * 0.6f), false);
			cy += 10;
		}
		if (goal) {
			double frac = Math.max(0, Math.min(1, TikTokEvents.followers / c.followGoal));
			g.fill(x + 5, cy + 2, x + w - 5, cy + 7, 0xFF202030);
			g.fill(x + 5, cy + 2, x + 5 + (int) ((w - 10) * frac), cy + 7, acc);
			String t = "followers " + TikTokEvents.followers + "/" + (int) c.followGoal;
			g.text(f, t, x + 5, cy + 1, Theme.WHITE, false);
		}
	}
}
