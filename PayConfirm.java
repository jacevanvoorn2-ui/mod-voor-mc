package nl.donuthud.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Optional safety net for YOUR OWN /pay command. When enabled, "/pay <player> <amount>" is held back and
 * shown on screen; it is only sent to the server after you confirm. Nothing is bypassed: the command is
 * sent exactly as you typed it and the server decides. A payment is only called "server confirmed"
 * when the server's own "You paid ..." message arrives afterwards.
 */
public final class PayConfirm {
	private PayConfirm() {
	}

	public static final class Entry {
		public final String text;
		public String status;
		public final long time;
		public final double amount;

		Entry(String text, String status, double amount) {
			this.text = text;
			this.status = status;
			this.amount = amount;
			this.time = System.currentTimeMillis();
		}
	}

	private record Pending(String command, String player, String typedAmount, double amount, long created) {
	}

	private static final Pattern PAY = Pattern.compile("(?i)^pay\\s+(\\S+)\\s+(\\S+)\\s*$");
	private static final long EXPIRE_MS = 20_000;
	private static final List<Entry> HISTORY = new ArrayList<>();

	private static Pending pending;
	private static boolean bypass = false;
	private static String lastCommand = null;
	private static long lastSentAt = 0;

	public static boolean hasPending() {
		return pending != null;
	}

	public static List<Entry> history(int n) {
		return new ArrayList<>(HISTORY.subList(Math.max(0, HISTORY.size() - n), HISTORY.size()));
	}

	private static void log(String text, String status, double amount) {
		HISTORY.add(new Entry(text, status, amount));
		while (HISTORY.size() > 60) {
			HISTORY.remove(0);
		}
		try {
			Path p = FabricLoader.getInstance().getConfigDir().resolve("donuthud-payments.log");
			String line = "[" + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "] " + status + " | " + text
					+ System.lineSeparator();
			Files.writeString(p, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (Exception ignored) {
			// the history in memory is enough
		}
	}

	/** Fabric ALLOW_COMMAND handler. Returns false to hold the command back. */
	public static boolean allowCommand(String command) {
		if (bypass || !Config.I.payConfirm) {
			return true;
		}
		Matcher m = PAY.matcher(command.trim());
		if (!m.matches()) {
			return true;
		}
		double amount = Money.parse(m.group(2));
		if (Double.isNaN(amount) || amount <= 0) {
			return true; // not an amount we understand: leave it to the server
		}
		long now = System.currentTimeMillis();
		if (Config.I.payDoubleBlockSeconds > 0 && lastCommand != null && command.trim().equalsIgnoreCase(lastCommand)
				&& now - lastSentAt < Config.I.payDoubleBlockSeconds * 1000L) {
			log(command, "Blocked (same payment twice)", amount);
			Alerts.pushCustom("Pay blocked", "same payment twice in a row", Theme.RED, Sprite.COIN_RED, false);
			sound(0.6f);
			return false;
		}
		if (amount < Config.I.payConfirmMin) {
			markSent(command, now);
			return true;
		}
		pending = new Pending(command.trim(), m.group(1), m.group(2), amount, now);
		sound(1.2f);
		return false;
	}

	private static void markSent(String command, long now) {
		lastCommand = command.trim();
		lastSentAt = now;
	}

	private static void sound(float pitch) {
		if (Config.I.payConfirmSound) {
			Sound.click(pitch);
		}
	}

	public static void confirm() {
		Pending p = pending;
		if (p == null) {
			return;
		}
		pending = null;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		bypass = true;
		try {
			mc.player.connection.sendCommand(p.command());
		} finally {
			bypass = false;
		}
		markSent(p.command(), System.currentTimeMillis());
		log(p.command(), "Sent to server (waiting for the server's reply)", p.amount());
		sound(1.8f);
	}

	public static void cancel() {
		Pending p = pending;
		if (p == null) {
			return;
		}
		pending = null;
		log(p.command(), "Cancelled by you", p.amount());
		sound(0.8f);
	}

	/** Called when the server's own "You paid X $Y" message was recognised. */
	public static void onServerPaid(String who, double amount) {
		for (int i = HISTORY.size() - 1; i >= 0; i--) {
			Entry e = HISTORY.get(i);
			if (e.status.startsWith("Sent to server") && System.currentTimeMillis() - e.time < 30_000
					&& Math.abs(e.amount - amount) <= Math.max(1.0, amount * 0.01)) {
				e.status = "Server confirmed";
				return;
			}
		}
	}

	public static void render(GuiGraphicsExtractor g, Font f, int sw, int sh, long now) {
		Pending p = pending;
		if (p == null) {
			return;
		}
		if (now - p.created() > EXPIRE_MS) {
			pending = null;
			log(p.command(), "Expired (not confirmed)", p.amount());
			return;
		}
		int w = 190;
		boolean big = p.amount() >= Config.I.bigPayment;
		int h = 58 + (big ? 10 : 0);
		int x = (sw - w) / 2;
		int y = sh - h - 60;
		int acc = Theme.accent();
		g.fill(x, y, x + w, y + h, Colors.fade(Theme.bg(), 0.95f));
		g.outline(x, y, w, h, acc);
		g.fill(x, y, x + w, y + 2, acc);
		g.text(f, "PAY CONFIRM", x + 6, y + 6, acc, true);
		String to = "Pay " + p.player();
		g.text(f, to, x + 6, y + 19, Theme.WHITE, true);
		String amt = "$" + Money.format(p.amount()) + "  (typed: " + p.typedAmount() + ")";
		g.text(f, amt, x + 6, y + 30, Theme.GREEN, true);
		int cy = y + 41;
		if (big) {
			g.text(f, "Large payment - check the amount!", x + 6, cy, Theme.RED, false);
			cy += 10;
		}
		g.text(f, "[Y] confirm   [N] cancel", x + 6, cy, Theme.GRAY, false);
		float remain = 1f - (now - p.created()) / (float) EXPIRE_MS;
		g.fill(x + 3, y + h - 3, x + 3 + (int) ((w - 6) * Math.max(0f, remain)), y + h - 1, acc);
	}
}
