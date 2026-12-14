package nl.donuthud.client.game;

import java.util.Random;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import nl.donuthud.client.Colors;
import nl.donuthud.client.Theme;

/** A random word appears after a short wait; the first viewer to type it in chat wins. */
public final class ReactionGame extends AbstractGame {
	private static final Random RNG = new Random();
	private static final String[] WORDS = {"DONUT", "GOLD", "SWORD", "SPEED", "CRYSTAL", "DIAMOND", "NETHERITE", "ENCHANT", "TOTEM", "SPAWNER"};

	private String word = "";
	private long showAt;

	@Override
	public String title() {
		return "REACTION GAME";
	}

	@Override
	public int maxEntries() {
		return 0;
	}

	@Override
	public int minEntries() {
		return 0;
	}

	@Override
	public String keyword() {
		return "word";
	}

	@Override
	public void onMessage(String user, String message) {
		if (state == State.RUNNING && !word.isEmpty() && System.currentTimeMillis() >= showAt && message.equalsIgnoreCase(word)) {
			long ms = System.currentTimeMillis() - showAt;
			finish(System.currentTimeMillis(), "Winner: " + user + "  (" + ms + " ms)");
		}
	}

	@Override
	protected void onStart(long now) {
		word = WORDS[RNG.nextInt(WORDS.length)];
		showAt = now + 2000 + RNG.nextInt(3500);
	}

	@Override
	public void update(long now) {
		// nothing to animate: the word appears at showAt
	}

	@Override
	public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int h, long now) {
		int cx = x + w / 2;
		int cy = y + h / 2;
		String line;
		int color;
		if (state == State.LOBBY) {
			line = "Press start - the word appears soon";
			color = Theme.GRAY;
		} else if (now < showAt) {
			line = "Get ready...";
			color = Colors.hsv((now % 1000) / 1000f, 0.4f, 1f);
		} else {
			line = "TYPE:  " + word;
			color = Theme.accent();
		}
		g.text(f, line, cx - f.width(line) / 2, cy - 4, color, true);
	}
}
