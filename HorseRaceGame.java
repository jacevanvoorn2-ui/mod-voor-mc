package nl.donuthud.client.game;

import java.util.Random;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import nl.donuthud.client.Colors;
import nl.donuthud.client.Config;
import nl.donuthud.client.Theme;

/** Every viewer who types the keyword gets a horse. Speeds change randomly during the race. */
public final class HorseRaceGame extends AbstractGame {
	private static final Random RNG = new Random();
	private static final int HORSE_W = 16;
	private static final int HORSE_H = 9;

	private double[] pos = new double[0];
	private double[] spd = new double[0];
	private long[] nextChange = new long[0];
	private long lastUpdate;

	@Override
	public String title() {
		return "HORSE RACE";
	}

	@Override
	public int maxEntries() {
		return 8;
	}

	@Override
	public String keyword() {
		return Config.I.raceKeyword;
	}

	@Override
	protected void onStart(long now) {
		int n = entries.size();
		pos = new double[n];
		spd = new double[n];
		nextChange = new long[n];
		lastUpdate = now;
	}

	@Override
	public void update(long now) {
		if (state != State.RUNNING) {
			return;
		}
		double dt = Math.min(0.1, (now - lastUpdate) / 1000.0);
		lastUpdate = now;
		int winner = -1;
		for (int i = 0; i < pos.length; i++) {
			if (now >= nextChange[i]) {
				spd[i] = 0.06 + RNG.nextDouble() * 0.10;
				nextChange[i] = now + 400 + RNG.nextInt(700);
			}
			pos[i] = Math.min(1.0, pos[i] + spd[i] * dt);
			if (pos[i] >= 1.0 && winner < 0) {
				winner = i;
			}
		}
		if (winner >= 0) {
			finish(now, "Winner: " + entries.get(winner));
		}
	}

	private static int horseColor(int i) {
		return Colors.hsv(i * 0.125f + 0.02f, 0.55f, 0.95f);
	}

	private void horse(GuiGraphicsExtractor g, int x, int y, int body, int frame) {
		int dark = Colors.mix(body, 0xFF000000, 0.45f);
		int a = frame == 0 ? 0 : 1;
		g.fill(x + 2, y + 2, x + 12, y + 6, body);
		g.fill(x + 10, y, x + 13, y + 4, body);
		g.fill(x + 12, y, x + 16, y + 3, body);
		g.fill(x + 14, y, x + 15, y + 1, 0xFF000000);
		g.fill(x + 9, y, x + 10, y + 3, dark);
		g.fill(x, y + 2, x + 2, y + 5, dark);
		g.fill(x + 3, y + 6, x + 4, y + 9 - a, dark);
		g.fill(x + 5, y + 6, x + 6, y + 8 + a, dark);
		g.fill(x + 9, y + 6, x + 10, y + 8 + a, dark);
		g.fill(x + 11, y + 6, x + 12, y + 9 - a, dark);
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int h, long now) {
		int n = entries.size();
		if (n == 0) {
			g.text(f, "Waiting for riders...", x + (w - f.width("Waiting for riders...")) / 2, y + h / 2 - 4, Theme.GRAY, false);
			return;
		}
		int laneH = Math.min(14, h / n);
		int labelW = 58;
		int trackX = x + labelW + 4;
		int trackW = w - labelW - 12;
		int frame = (int) ((now / 90) % 2);
		for (int i = 0; i < n; i++) {
			int ly = y + i * laneH;
			g.fill(x, ly, x + w, ly + laneH - 1, (i % 2 == 0) ? 0x30FFFFFF : 0x18FFFFFF);
			g.text(f, clip(f, entries.get(i), labelW), x + 3, ly + (laneH - 8) / 2, horseColor(i), false);
			double p = (state == State.LOBBY) ? 0 : pos[i];
			int hx = trackX + (int) (p * (trackW - HORSE_W));
			int hy = ly + (laneH - 1 - HORSE_H) / 2;
			horse(g, hx, hy, horseColor(i), state == State.RUNNING ? frame : 0);
		}
		for (int i = 0; i < n * laneH; i += 3) {
			g.fill(trackX + trackW, y + i, trackX + trackW + 3, y + Math.min(i + 3, n * laneH), ((i / 3) % 2 == 0) ? 0xFFFFFFFF : 0xFF000000);
		}
	}
}
