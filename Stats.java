package nl.donuthud.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Leaderboards, best payment and the profit-over-time samples for the graph. */
public final class Stats {
	private Stats() {
	}

	public static final Map<String, Double> PAYERS = new HashMap<>();
	public static final Map<String, Integer> GIFTERS = new HashMap<>();
	public static final List<Double> SAMPLES = new ArrayList<>();
	public static double bestPayment = 0;
	public static String bestWho = "";
	private static long lastSample = 0;
	private static double lastMilestone = 0;
	private static boolean goalCelebrated = false;

	public static void onPayment(Kind kind, double amount, String who) {
		if (kind == Kind.RECEIVED && who != null) {
			PAYERS.merge(who, amount, Double::sum);
		}
		if (kind.positive && amount > bestPayment) {
			bestPayment = amount;
			bestWho = who != null ? who : "shop";
		}
	}

	public static void onGift(String user, int count) {
		GIFTERS.merge(user, Math.max(1, count), Integer::sum);
	}

	public static List<Map.Entry<String, Double>> topPayers(int n) {
		List<Map.Entry<String, Double>> list = new ArrayList<>(PAYERS.entrySet());
		list.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
		return list.subList(0, Math.min(n, list.size()));
	}

	public static List<Map.Entry<String, Integer>> topGifters(int n) {
		List<Map.Entry<String, Integer>> list = new ArrayList<>(GIFTERS.entrySet());
		list.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
		return list.subList(0, Math.min(n, list.size()));
	}

	/** Called every HUD frame: samples the profit, and fires milestone / goal celebrations. */
	public static void tick(long now) {
		if (now - lastSample >= 20_000) {
			lastSample = now;
			SAMPLES.add(ProfitTracker.profit());
			while (SAMPLES.size() > 180) {
				SAMPLES.remove(0);
			}
		}
		double profit = ProfitTracker.profit();
		Config c = Config.I;
		if (c.milestone > 0) {
			double step = Math.floor(profit / c.milestone) * c.milestone;
			if (step > lastMilestone && step > 0) {
				lastMilestone = step;
				Alerts.pushCustom("MILESTONE", "$" + Money.format(step) + " profit!", 0xFFFFC83D, Sprite.STAR, true);
				Fx.requestConfetti();
			}
		}
		if (c.goal > 0 && !goalCelebrated && profit >= c.goal) {
			goalCelebrated = true;
			Alerts.pushCustom("GOAL REACHED", "$" + Money.format(c.goal), Theme.GREEN, Sprite.STAR, true);
			Fx.requestConfetti();
		}
		if (c.goal <= 0 || profit < c.goal) {
			goalCelebrated = false;
		}
	}

	public static void resetSession() {
		SAMPLES.clear();
		lastSample = 0;
		lastMilestone = 0;
		goalCelebrated = false;
		PAYERS.clear();
		bestPayment = 0;
		bestWho = "";
	}
}
