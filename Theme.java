package nl.donuthud.client;

/** Menu / HUD colours. Everything is derived from one accent colour. */
public final class Theme {
	private Theme() {
	}

	public static final String[] NAMES = {"Black & Gold", "Donut Pink", "Ocean", "Emerald", "Violet", "Crimson", "Custom"};
	private static final int[] ACCENTS = {0xFFFFC83D, 0xFFFF6FB5, 0xFF3EA6FF, 0xFF2ECC71, 0xFF9B6BFF, 0xFFFF4D4D};

	public static final int GREEN = 0xFF55FF7A;
	public static final int RED = 0xFFFF5566;
	public static final int WHITE = 0xFFFFFFFF;
	public static final int GRAY = 0xFFB8B8C8;

	public static int accent() {
		int i = Config.I.themeIndex;
		if (i < 0 || i >= ACCENTS.length) {
			return Colors.argb(255, Config.I.customR, Config.I.customG, Config.I.customB);
		}
		return ACCENTS[i];
	}

	public static int bg() {
		return Colors.mix(0xFF060606, accent(), 0.06f);
	}

	public static int panel() {
		return Colors.mix(0xFF0D0D0D, accent(), 0.14f);
	}

	public static int accentRaw(int index) {
		return ACCENTS[Math.max(0, Math.min(ACCENTS.length - 1, index))];
	}
}
