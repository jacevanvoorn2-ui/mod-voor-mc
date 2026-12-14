package nl.donuthud.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.network.chat.Component;

import net.fabricmc.loader.api.FabricLoader;

import nl.donuthud.DonutHudMod;

/**
 * Reads server (system) messages and turns them into profit events.
 * Only system messages are used and the patterns only allow [tags] and symbols in front of the line,
 * so other players cannot fake a payment by typing it in chat ("Name: X paid you $1M" never matches).
 *
 * Money-looking lines are also kept in a small log (menu -> Profit) so that you can see exactly what
 * your server sends, and which lines were recognised.
 */
public final class ChatParser {
	private ChatParser() {
	}

	public record Seen(String text, boolean matched, long time) {
	}

	private static final Pattern MONEY_HINT = Pattern.compile("(?i)\\$|\\b(paid|pay|sold|sell|bought|buy|balance|money|received|payment)\\b");
	private static final List<Seen> SEEN = new ArrayList<>();

	private static Pattern received;
	private static Pattern receivedAlt;
	private static Pattern soldBare;
	private static String lastOverlay = "";
	private static long lastOverlayAt = 0;
	private static Pattern sent;
	private static Pattern sold;
	private static Pattern bought;

	public static void compile() {
		Config c = Config.I;
		received = compileOne(c.receivedRegex, new Config().receivedRegex);
		receivedAlt = compileOne(c.receivedAltRegex, new Config().receivedAltRegex);
		soldBare = compileOne(c.soldBareRegex, new Config().soldBareRegex);
		sent = compileOne(c.sentRegex, new Config().sentRegex);
		sold = compileOne(c.soldRegex, new Config().soldRegex);
		bought = compileOne(c.boughtRegex, new Config().boughtRegex);
	}

	private static Pattern compileOne(String regex, String fallback) {
		try {
			return Pattern.compile(regex);
		} catch (Exception e) {
			DonutHudMod.LOGGER.warn("Bad regex in donuthud.json, using default: {}", regex);
			return Pattern.compile(fallback);
		}
	}

	public static List<Seen> seen(int n) {
		return new ArrayList<>(SEEN.subList(Math.max(0, SEEN.size() - n), SEEN.size()));
	}

	public static void onGameMessage(Component message, boolean overlay) {
		if (received == null) {
			return;
		}
		String text = message.getString().replaceAll("§.", "").trim();
		if (overlay) {
			// action bar: only sales, only if switched on, and the same text is ignored for 2 seconds
			// (servers often re-send the action bar every second)
			if (!Config.I.salesFromActionBar || text.isEmpty()) {
				return;
			}
			long now = System.currentTimeMillis();
			if (text.equals(lastOverlay) && now - lastOverlayAt < 2000) {
				return;
			}
			lastOverlay = text;
			lastOverlayAt = now;
			if (tryMatch(sold, Kind.SOLD, text) || tryMatch(soldBare, Kind.SOLD, text)) {
				remember("[action bar] " + text, true);
			}
			return;
		}
		handle(text);
	}

	/** Says which pattern (if any) a line would match, without counting anything. */
	public static String explain(String text) {
		String t = text.replaceAll("§.", "").trim();
		Object[][] all = {{"received", received, true}, {"received (alt)", receivedAlt, true}, {"sent", sent, true},
				{"sold", sold, true}, {"bought", bought, true}, {"sale (amount only)", soldBare, Config.I.countSales}};
		for (Object[] a : all) {
			Matcher m = ((Pattern) a[1]).matcher(t);
			if (m.find()) {
				double amt;
				try {
					amt = Money.parse(m.group("amt"));
				} catch (IllegalArgumentException e) {
					continue;
				}
				String who = "";
				try {
					who = " from/to " + m.group("name");
				} catch (IllegalArgumentException ignored) {
					// no name in this pattern
				}
				if (!Double.isNaN(amt) && amt > 0) {
					return "WOULD COUNT as " + a[0] + ": $" + Money.format(amt) + who + (((Boolean) a[2]) ? "" : "  (but this kind is switched off)");
				}
			}
		}
		return "NOT recognised. Only lines that START like 'Steve paid you $5K' or 'You paid Steve $5K' are counted.";
	}

	static void handle(String text) {
		boolean matched = tryMatch(received, Kind.RECEIVED, text)
				|| tryMatch(receivedAlt, Kind.RECEIVED, text)
				|| tryMatch(sent, Kind.SENT, text)
				|| tryMatch(sold, Kind.SOLD, text)
				|| tryMatch(bought, Kind.BOUGHT, text)
				|| (Config.I.countSales && tryMatch(soldBare, Kind.SOLD, text));
		if (MONEY_HINT.matcher(text).find()) {
			remember(text, matched);
		}
	}

	private static void remember(String text, boolean matched) {
		String t = text.length() > 160 ? text.substring(0, 160) : text;
		SEEN.add(new Seen(t, matched, System.currentTimeMillis()));
		while (SEEN.size() > 40) {
			SEEN.remove(0);
		}
		if (Config.I.captureChat) {
			try {
				Path p = FabricLoader.getInstance().getConfigDir().resolve("donuthud-chatlog.txt");
				Files.writeString(p, (matched ? "[OK] " : "[??] ") + t + System.lineSeparator(),
						StandardOpenOption.CREATE, StandardOpenOption.APPEND);
			} catch (Exception ignored) {
				// logging is optional
			}
		}
	}

	private static boolean tryMatch(Pattern p, Kind kind, String text) {
		Matcher m = p.matcher(text);
		if (!m.find()) {
			return false;
		}
		double amt;
		try {
			amt = Money.parse(m.group("amt"));
		} catch (IllegalArgumentException e) {
			return false;
		}
		if (Double.isNaN(amt) || amt <= 0) {
			return false;
		}
		String who = null;
		try {
			who = m.group("name");
		} catch (IllegalArgumentException ignored) {
			// pattern has no "name" group, that is fine
		}
		ProfitTracker.record(kind, amt, who);
		return true;
	}
}
