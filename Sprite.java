package nl.donuthud.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Tiny pixel-art sprites drawn with rectangles (no textures needed). */
public final class Sprite {
	private final int w;
	private final int h;
	private final int[][] runs; // x, y, length, colour

	public Sprite(String[] rows, Map<Character, Integer> palette) {
		this.h = rows.length;
		int maxW = 0;
		List<int[]> list = new ArrayList<>();
		for (int y = 0; y < rows.length; y++) {
			String row = rows[y];
			maxW = Math.max(maxW, row.length());
			int x = 0;
			while (x < row.length()) {
				char c = row.charAt(x);
				Integer col = palette.get(c);
				if (col == null) {
					x++;
					continue;
				}
				int start = x;
				while (x < row.length() && row.charAt(x) == c) {
					x++;
				}
				list.add(new int[] {start, y, x - start, col});
			}
		}
		this.w = maxW;
		this.runs = list.toArray(new int[0][]);
	}

	public int width() {
		return w;
	}

	public int height() {
		return h;
	}

	public void draw(GuiGraphicsExtractor g, int x, int y, int px, float alpha) {
		for (int[] r : runs) {
			g.fill(x + r[0] * px, y + r[1] * px, x + (r[0] + r[2]) * px, y + (r[1] + 1) * px, Colors.fade(r[3], alpha));
		}
	}

	private static Sprite coin(int dark, int mid, int light) {
		return new Sprite(new String[] {
				"..ddd..",
				".dmmmd.",
				"dmmlmmd",
				"dmlllmd",
				"dmmlmmd",
				".dmmmd.",
				"..ddd.."
		}, Map.of('d', dark, 'm', mid, 'l', light));
	}

	public static final Sprite COIN = coin(0xFFC98A00, 0xFFFFC83D, 0xFFFFE680);
	public static final Sprite COIN_RED = coin(0xFF8E1B2A, 0xFFFF5566, 0xFFFFA0A8);

	public static final Sprite SWORD = new Sprite(new String[] {
			"......ww",
			".....wbb",
			"....wbb.",
			"...wbb..",
			"g.wbb...",
			".ggb....",
			".hgg....",
			"h......."
	}, Map.of('w', 0xFFFFFFFF, 'b', 0xFFB8C4D8, 'g', 0xFFFFC83D, 'h', 0xFF8B5A2B));

	/** A round donut with pink glaze and sprinkles, generated from a ring mask. */
	private static Sprite donut(int size) {
		String[] rows = new String[size];
		double c = (size - 1) / 2.0;
		double outer = size / 2.0 - 0.3;
		double inner = size * 0.2;
		char[] sprinkle = {'s', 't', 'u'};
		int n = 0;
		for (int y = 0; y < size; y++) {
			StringBuilder sb = new StringBuilder();
			for (int x = 0; x < size; x++) {
				double d = Math.hypot(x - c, y - c);
				if (d > outer || d < inner) {
					sb.append('.');
				} else if (d > outer - 1.1) {
					sb.append('d');
				} else {
					boolean spr = size >= 10 && ((x * 7 + y * 13) % 11 == 0);
					sb.append(spr ? sprinkle[n++ % 3] : ((x + y) % 5 == 0 ? 'G' : 'g'));
				}
			}
			rows[y] = sb.toString();
		}
		return new Sprite(rows, Map.of('d', 0xFFD9A05B, 'g', 0xFFFF7EB6, 'G', 0xFFFFA8D0,
				's', 0xFFFFFFFF, 't', 0xFF6BE3FF, 'u', 0xFFFFE680));
	}

	public static final Sprite DONUT = donut(12);
	public static final Sprite DONUT_SMALL = donut(8);

	public static final Sprite HEART = new Sprite(new String[] {
			".hh.hh.",
			"hlhhhhh",
			"hhhhhhh",
			".hhhhh.",
			"..hhh..",
			"...h..."
	}, Map.of('h', 0xFFFF4D6D, 'l', 0xFFFFB3C1));

	public static final Sprite STAR = new Sprite(new String[] {
			"...y...",
			"...y...",
			"yyyyyyy",
			".yyyyy.",
			"..yyy..",
			".yy.yy.",
			".y...y."
	}, Map.of('y', 0xFFFFD23F));

	public static final Sprite GIFT = new Sprite(new String[] {
			"..rr.rr.",
			"...rrr..",
			"bbbrrbbb",
			"bbbrrbbb",
			"rrrrrrrr",
			"bbbrrbbb",
			"bbbrrbbb",
			"bbbrrbbb"
	}, Map.of('r', 0xFFFF4D6D, 'b', 0xFF7B5CFF));
}
