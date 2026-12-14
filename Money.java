package nl.donuthud.client;

import java.util.Locale;

/** Parses and formats DonutSMP-style amounts like 1.5K, 2M, 3B, 1T. */
public final class Money {
	private Money() {
	}

	/** Returns NaN if the text is not a number. */
	public static double parse(String raw) {
		if (raw == null) {
			return Double.NaN;
		}
		String s = raw.trim().replace(",", "").replace("$", "").replace(" ", "");
		if (s.isEmpty()) {
			return Double.NaN;
		}
		double mult = 1;
		char last = Character.toLowerCase(s.charAt(s.length() - 1));
		switch (last) {
			case 'k':
				mult = 1e3;
				break;
			case 'm':
				mult = 1e6;
				break;
			case 'b':
				mult = 1e9;
				break;
			case 't':
				mult = 1e12;
				break;
			default:
				break;
		}
		if (mult != 1) {
			s = s.substring(0, s.length() - 1);
		}
		try {
			return Double.parseDouble(s) * mult;
		} catch (NumberFormatException e) {
			return Double.NaN;
		}
	}

	private static String trim(double x) {
		String s = String.format(Locale.ROOT, "%.2f", x);
		if (s.indexOf('.') >= 0) {
			s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
		}
		return s;
	}

	/** Always formats the absolute value (no sign, no $). */
	public static String format(double value) {
		double a = Math.abs(value);
		if (a >= 1e12) {
			return trim(a / 1e12) + "T";
		}
		if (a >= 1e9) {
			return trim(a / 1e9) + "B";
		}
		if (a >= 1e6) {
			return trim(a / 1e6) + "M";
		}
		if (a >= 1e3) {
			return trim(a / 1e3) + "K";
		}
		return trim(a);
	}

	public static String signed(double value) {
		return (value >= 0 ? "+$" : "-$") + format(value);
	}

	public static String duration(long ms) {
		long s = Math.max(0, ms / 1000);
		return String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60);
	}
}
