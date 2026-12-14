package nl.donuthud.client;

/** Small ARGB colour helpers (no AWT needed). */
public final class Colors {
	private Colors() {
	}

	public static int clamp255(int v) {
		return Math.max(0, Math.min(255, v));
	}

	public static int argb(int a, int r, int g, int b) {
		return (clamp255(a) << 24) | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
	}

	/** Replaces the alpha channel. */
	public static int alpha(int color, int a) {
		return (clamp255(a) << 24) | (color & 0xFFFFFF);
	}

	/** Multiplies the existing alpha by f (0..1). */
	public static int fade(int color, float f) {
		float k = Math.max(0f, Math.min(1f, f));
		return alpha(color, (int) ((color >>> 24) * k));
	}

	public static int mix(int c1, int c2, float t) {
		float k = Math.max(0f, Math.min(1f, t));
		int a = (int) (((c1 >>> 24) & 255) * (1 - k) + ((c2 >>> 24) & 255) * k);
		int r = (int) (((c1 >> 16) & 255) * (1 - k) + ((c2 >> 16) & 255) * k);
		int g = (int) (((c1 >> 8) & 255) * (1 - k) + ((c2 >> 8) & 255) * k);
		int b = (int) ((c1 & 255) * (1 - k) + (c2 & 255) * k);
		return argb(a, r, g, b);
	}

	/** Hue 0..1 (wraps), saturation 0..1, value 0..1. Fully opaque. */
	public static int hsv(float h, float s, float v) {
		float hh = (h - (float) Math.floor(h)) * 6f;
		int i = (int) hh;
		float f = hh - i;
		float p = v * (1 - s);
		float q = v * (1 - s * f);
		float t = v * (1 - s * (1 - f));
		float r;
		float g;
		float b;
		switch (i % 6) {
			case 0:
				r = v;
				g = t;
				b = p;
				break;
			case 1:
				r = q;
				g = v;
				b = p;
				break;
			case 2:
				r = p;
				g = v;
				b = t;
				break;
			case 3:
				r = p;
				g = q;
				b = v;
				break;
			case 4:
				r = t;
				g = p;
				b = v;
				break;
			default:
				r = v;
				g = p;
				b = q;
				break;
		}
		return argb(255, (int) (r * 255), (int) (g * 255), (int) (b * 255));
	}

	/** Returns {h, s, v}, each 0..1. */
	public static float[] toHsv(int color) {
		float r = ((color >> 16) & 255) / 255f;
		float g = ((color >> 8) & 255) / 255f;
		float b = (color & 255) / 255f;
		float max = Math.max(r, Math.max(g, b));
		float min = Math.min(r, Math.min(g, b));
		float d = max - min;
		float h;
		if (d == 0) {
			h = 0;
		} else if (max == r) {
			h = ((g - b) / d) % 6f;
		} else if (max == g) {
			h = (b - r) / d + 2f;
		} else {
			h = (r - g) / d + 4f;
		}
		h /= 6f;
		if (h < 0) {
			h += 1f;
		}
		return new float[] {h, max == 0 ? 0 : d / max, max};
	}
}
