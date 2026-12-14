package nl.donuthud.client;

/** Panel sizes and the fraction -> pixel position mapping shared by the HUD and the layout editor. */
public final class Layout {
	private Layout() {
	}

	public static final int PROFIT_W = 150;
	public static final int GAME_W = 250;
	public static final int GAME_H = 150;
	public static final int FEED_W = 150;
	public static final int BOARD_W = 130;
	public static final int GRAPH_W = 150;
	public static final int GRAPH_H = 46;

	public static int x(float fraction, int w, int screenW) {
		return Math.round(Math.max(0f, Math.min(1f, fraction)) * Math.max(0, screenW - w));
	}

	public static int y(float fraction, int h, int screenH) {
		return Math.round(Math.max(0f, Math.min(1f, fraction)) * Math.max(0, screenH - h));
	}

	public static float fx(int px, int w, int screenW) {
		int free = Math.max(1, screenW - w);
		return Math.max(0f, Math.min(1f, px / (float) free));
	}

	public static float fy(int py, int h, int screenH) {
		int free = Math.max(1, screenH - h);
		return Math.max(0f, Math.min(1f, py / (float) free));
	}
}
