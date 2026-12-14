package nl.donuthud.client;

import java.util.ArrayList;
import java.util.List;

/** Session totals. Profit = received + sold - sent - bought. */
public final class ProfitTracker {
	private ProfitTracker() {
	}

	public record Entry(Kind kind, double amount, String who, long time) {
	}

	public static double received;
	public static double sent;
	public static double sold;
	public static double bought;
	public static int count;
	public static long startMs = System.currentTimeMillis();
	private static final List<Entry> RECENT = new ArrayList<>();

	public static double earned() {
		return received + sold;
	}

	public static double spent() {
		return sent + bought;
	}

	public static double profit() {
		return earned() - spent();
	}

	public static double perHour() {
		long ms = System.currentTimeMillis() - startMs;
		if (ms < 60_000) {
			return 0;
		}
		return profit() / (ms / 3_600_000.0);
	}

	public static List<Entry> recent(int n) {
		return new ArrayList<>(RECENT.subList(0, Math.min(n, RECENT.size())));
	}

	public static void record(Kind kind, double amount, String who) {
		if (Double.isNaN(amount) || amount <= 0) {
			return;
		}
		switch (kind) {
			case RECEIVED:
				received += amount;
				break;
			case SENT:
				sent += amount;
				break;
			case SOLD:
				sold += amount;
				break;
			case BOUGHT:
				bought += amount;
				break;
			default:
				break;
		}
		count++;
		RECENT.add(0, new Entry(kind, amount, who, System.currentTimeMillis()));
		while (RECENT.size() > 20) {
			RECENT.remove(RECENT.size() - 1);
		}
		Stats.onPayment(kind, amount, who);
		if (kind == Kind.SENT) {
			PayConfirm.onServerPaid(who, amount);
		}
		Config.I.lifetimeProfit += kind.positive ? amount : -amount;
		Config.save();
		Alerts.push(kind, amount, who);
	}

	public static void reset() {
		History.saveCurrent();
		Stats.resetSession();
		received = 0;
		sent = 0;
		sold = 0;
		bought = 0;
		count = 0;
		RECENT.clear();
		startMs = System.currentTimeMillis();
	}
}
