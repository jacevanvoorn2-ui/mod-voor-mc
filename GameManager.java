package nl.donuthud.client.game;

import java.util.Locale;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import nl.donuthud.client.Colors;
import nl.donuthud.client.Config;
import nl.donuthud.client.Fx;
import nl.donuthud.client.Layout;
import nl.donuthud.client.Sound;
import nl.donuthud.client.Theme;
import nl.donuthud.client.TikTokFeed;

/** Owns the one active mini game, feeds it TikTok chat, and draws its panel. */
public final class GameManager {
	private GameManager() {
	}

	public enum Type {
		WHEEL("Wheel of Fortune"), RACE("Horse Race"), RAFFLE("Raffle"), GIVEAWAY("Giveaway"),
		COINFLIP("Coinflip"), REACTION("Reaction Game"), POLL("Chat Poll");

		public final String label;

		Type(String label) {
			this.label = label;
		}
	}

	private static AbstractGame current;
	private static Type currentType;
	private static long lobbyOpened;

	public static AbstractGame current() {
		return current;
	}

	public static Type currentType() {
		return currentType;
	}

	public static void openLobby(Type type) {
		switch (type) {
			case WHEEL:
				current = new WheelGame();
				break;
			case RACE:
				current = new HorseRaceGame();
				break;
			case RAFFLE:
				current = new RaffleGame(false);
				break;
			case GIVEAWAY:
				current = new RaffleGame(true);
				break;
			case COINFLIP:
				current = new CoinflipGame();
				break;
			case REACTION:
				current = new ReactionGame();
				break;
			default:
				current = new PollGame();
				break;
		}
		currentType = type;
		lobbyOpened = System.currentTimeMillis();
	}

	public static boolean start() {
		AbstractGame g = current;
		if (g == null || g.state != AbstractGame.State.LOBBY || g.entries.size() < g.minEntries()) {
			return false;
		}
		g.start(System.currentTimeMillis());
		return true;
	}

	public static void stop() {
		current = null;
		currentType = null;
	}

	public static boolean addEntry(String name) {
		return current != null && current.add(name);
	}

	public static boolean removeEntry(String name) {
		return current != null && current.remove(name);
	}

	/** Adds a few fake viewers so you can try a game without TikTok. */
	public static void fillTest() {
		if (current == null) {
			return;
		}
		String[] names = {"Alex", "Bram", "Cleo", "Dion", "Eva", "Finn", "Gigi", "Hugo"};
		int added = 0;
		for (String s : names) {
			if (added < 5 && current.add(s)) {
				added++;
			}
		}
	}

	private static boolean is(String msg, String keyword) {
		return keyword != null && !keyword.isBlank() && msg.equalsIgnoreCase(keyword.trim());
	}

	/** Called on the client thread for every TikTok live chat message. */
	public static void onViewerChat(String user, String message) {
		TikTokFeed.add(user, message);
		String m = message.trim();
		String lower = m.toLowerCase(Locale.ROOT);
		Type matched = null;
		if (is(lower, Config.I.wheelKeyword)) {
			matched = Type.WHEEL;
		} else if (is(lower, Config.I.raceKeyword)) {
			matched = Type.RACE;
		} else if (is(lower, Config.I.raffleKeyword)) {
			matched = Type.RAFFLE;
		} else if (is(lower, Config.I.headsKeyword) || is(lower, Config.I.tailsKeyword)) {
			matched = Type.COINFLIP;
		}
		if (matched != null && (current == null || current.state == AbstractGame.State.DONE) && Config.I.autoOpenLobby) {
			openLobby(matched);
		}
		AbstractGame g = current;
		if (g != null) {
			int before = g.entries.size();
			g.onMessage(user, m);
			if (g.entries.size() > before) {
				Sound.click(1.5f);
			}
		}
	}

	public static String status() {
		if (current == null) {
			return "No game running";
		}
		return current.title() + " - " + current.state + " - " + current.entries.size() + " entries";
	}

	private static boolean autoStarts() {
		return currentType != Type.GIVEAWAY && currentType != Type.REACTION;
	}

	public static void render(GuiGraphicsExtractor g, Font f, int sw, int sh, long now) {
		AbstractGame gm = current;
		if (gm == null) {
			return;
		}
		if (gm.state == AbstractGame.State.LOBBY && Config.I.autoStart && autoStarts()
				&& now - lobbyOpened >= Config.I.lobbySeconds * 1000L && gm.entries.size() >= gm.minEntries()
				&& !gm.isContinuous()) {
			gm.start(now);
		}
		gm.update(now);

		int w = Layout.GAME_W;
		int h = Layout.GAME_H;
		int x = Layout.x(Config.I.gameX, w, sw);
		int y = Layout.y(Config.I.gameY, h, sh);

		if (gm.justFinished) {
			gm.justFinished = false;
			Fx.confetti(x + w / 2, y + h / 2, now);
			Fx.requestFireworks(2);
			Fx.skyBoost(now, 5000, Theme.accent());
			Sound.fanfare();
		}
		if (gm.state == AbstractGame.State.DONE && now - gm.doneMs > 15000) {
			current = null;
			currentType = null;
			return;
		}

		int acc = Theme.accent();
		g.fill(x, y, x + w, y + h, Colors.fade(Theme.bg(), 0.9f));
		g.fill(x, y, x + w, y + 2, acc);
		g.outline(x, y, w, h, Colors.fade(acc, 0.7f));

		g.text(f, gm.title(), x + 6, y + 5, acc, true);
		String tag = gm.state == AbstractGame.State.LOBBY ? "LOBBY" : gm.state == AbstractGame.State.RUNNING ? "LIVE" : "DONE";
		g.text(f, tag, x + w - 6 - f.width(tag), y + 5, gm.state == AbstractGame.State.RUNNING ? Theme.RED : Theme.GREEN, true);

		String sub;
		int subColor = Theme.GRAY;
		if (gm.state == AbstractGame.State.LOBBY) {
			long left = Math.max(0, Config.I.lobbySeconds - (now - lobbyOpened) / 1000);
			String timer = !Config.I.autoStart || !autoStarts() ? "" : gm.entries.size() < gm.minEntries() ? "  |  waiting" : "  |  " + left + "s";
			String how = currentType == Type.POLL ? "vote !1 !2 ..." : currentType == Type.COINFLIP ? Config.I.headsKeyword + " / " + Config.I.tailsKeyword
					: currentType == Type.REACTION ? "be ready" : "type " + gm.keyword() + " to join";
			sub = how + "  |  " + gm.entries.size() + (currentType == Type.POLL || currentType == Type.COINFLIP ? " voted" : " joined") + timer;
		} else if (gm.state == AbstractGame.State.RUNNING) {
			sub = "Good luck!";
		} else {
			sub = gm.resultText;
			subColor = Colors.hsv((now % 1500) / 1500f, 0.5f, 1f);
		}
		g.text(f, clip(f, sub, w - 12), x + 6, y + 17, subColor, gm.state == AbstractGame.State.DONE);

		gm.render(g, f, x + 4, y + 30, w - 8, h - 34, now);
	}

	private static String clip(Font f, String s, int maxW) {
		String out = s;
		while (f.width(out) > maxW && out.length() > 1) {
			out = out.substring(0, out.length() - 1);
		}
		return out;
	}
}
