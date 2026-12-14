package nl.donuthud.client;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The widgets of the menu. Every row draws itself and handles its own clicks. */
public final class Rows {
	private Rows() {
	}

	public interface Row {
		int height();

		/** Text used by the search box. */
		String label();

		void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now);

		default boolean click(int x, int y, int w, int mx, int my) {
			return false;
		}

		/** True if the row keeps receiving mouse drags after a click (sliders, colour picker). */
		default boolean draggable() {
			return false;
		}

		default void drag(int x, int y, int w, int mx, int my) {
		}

		default boolean focusable() {
			return false;
		}

		default void type(int codepoint) {
		}

		default void backspace() {
		}

		default void enter() {
		}

		default void blur() {
		}
	}

	static boolean hit(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static String clip(Font f, String s, int maxW) {
		String out = s;
		while (f.width(out) > maxW && out.length() > 1) {
			out = out.substring(0, out.length() - 1);
		}
		return out;
	}

	private static void rowBg(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover) {
		if (hover) {
			g.fill(x, y, x + w, y + h - 1, Colors.alpha(Theme.accent(), 26));
		}
		g.fill(x, y + h - 1, x + w, y + h, Colors.alpha(Theme.accent(), 28));
	}

	private static void button(GuiGraphicsExtractor g, Font f, int x, int y, int w, int h, String text, boolean hover) {
		int acc = Theme.accent();
		g.fill(x, y, x + w, y + h, Colors.mix(Theme.panel(), acc, hover ? 0.5f : 0.16f));
		g.outline(x, y, w, h, hover ? Theme.WHITE : Colors.fade(acc, 0.75f));
		String t = clip(f, text, w - 4);
		g.text(f, t, x + (w - f.width(t)) / 2, y + (h - 8) / 2, Theme.WHITE, true);
	}

	// ------------------------------------------------------------------ simple rows

	public static Row header(String text) {
		return new Row() {
			public int height() {
				return 18;
			}

			public String label() {
				return "";
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				g.text(f, text, x + 4, y + 7, Theme.accent(), true);
				g.fill(x + 4 + f.width(text) + 6, y + 11, x + w - 4, y + 12, Colors.alpha(Theme.accent(), 90));
			}
		};
	}

	public static Row info(Supplier<String> text) {
		return info(text, () -> Theme.GRAY);
	}

	/** Characters per line that safely fit the content area (Minecraft's font is ~5-6 px per character). */
	private static final int CPL = 46;

	static java.util.List<String> wrap(String text, int cpl) {
		java.util.List<String> lines = new java.util.ArrayList<>();
		if (text == null || text.isEmpty()) {
			return lines;
		}
		StringBuilder cur = new StringBuilder();
		for (String word : text.split(" ")) {
			while (word.length() > cpl) {
				if (cur.length() > 0) {
					lines.add(cur.toString());
					cur.setLength(0);
				}
				lines.add(word.substring(0, cpl));
				word = word.substring(cpl);
			}
			if (cur.length() > 0 && cur.length() + 1 + word.length() > cpl) {
				lines.add(cur.toString());
				cur.setLength(0);
			}
			if (cur.length() > 0) {
				cur.append(' ');
			}
			cur.append(word);
		}
		if (cur.length() > 0) {
			lines.add(cur.toString());
		}
		return lines;
	}

	public static Row info(Supplier<String> text, IntSupplier color) {
		return new Row() {
			public int height() {
				int n = wrap(text.get(), CPL).size();
				return n == 0 ? 0 : n * 10 + 2;
			}

			public String label() {
				return text.get();
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				int cy = y + 1;
				for (String line : wrap(text.get(), CPL)) {
					g.text(f, clip(f, line, w - 8), x + 5, cy, color.getAsInt(), false);
					cy += 10;
				}
			}
		};
	}

	public static Row toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
		return new Row() {
			float anim = get.getAsBoolean() ? 1f : 0f;

			public int height() {
				return 20;
			}

			public String label() {
				return label;
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				rowBg(g, x, y, w, 20, hit(mx, my, x, y, w, 20));
				g.text(f, clip(f, label, w - 50), x + 5, y + 6, Theme.WHITE, false);
				anim += ((get.getAsBoolean() ? 1f : 0f) - anim) * 0.3f;
				int tx = x + w - 30;
				g.fill(tx, y + 4, tx + 24, y + 15, Colors.mix(0xFF2A2A2A, Theme.accent(), anim));
				g.outline(tx, y + 4, 24, 11, Colors.fade(Theme.accent(), 0.8f));
				int kx = tx + 2 + (int) (anim * 12);
				g.fill(kx, y + 6, kx + 8, y + 13, Theme.WHITE);
			}

			public boolean click(int x, int y, int w, int mx, int my) {
				set.accept(!get.getAsBoolean());
				return true;
			}
		};
	}

	public static Row slider(String label, double min, double max, double step, DoubleSupplier get, DoubleConsumer set,
			java.util.function.DoubleFunction<String> fmt) {
		return new Row() {
			public int height() {
				return 20;
			}

			public String label() {
				return label;
			}

			private int trackX(int x, int w) {
				return x + w / 2 - 10;
			}

			private int trackW(int w) {
				return w / 2 - 36;
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				rowBg(g, x, y, w, 20, hit(mx, my, x, y, w, 20));
				g.text(f, clip(f, label, w / 2 - 16), x + 5, y + 6, Theme.WHITE, false);
				int tx = trackX(x, w);
				int tw = trackW(w);
				double frac = (get.getAsDouble() - min) / (max - min);
				frac = Math.max(0, Math.min(1, frac));
				g.fill(tx, y + 9, tx + tw, y + 12, 0xFF2A2A2A);
				g.fill(tx, y + 9, tx + (int) (tw * frac), y + 12, Theme.accent());
				int kx = tx + (int) (tw * frac) - 2;
				g.fill(kx, y + 5, kx + 5, y + 16, Theme.WHITE);
				String v = fmt.apply(get.getAsDouble());
				g.text(f, v, x + w - 5 - f.width(v), y + 6, Theme.accent(), false);
			}

			public boolean click(int x, int y, int w, int mx, int my) {
				apply(x, w, mx);
				return true;
			}

			public boolean draggable() {
				return true;
			}

			public void drag(int x, int y, int w, int mx, int my) {
				apply(x, w, mx);
			}

			private void apply(int x, int w, int mx) {
				double frac = (mx - trackX(x, w)) / (double) trackW(w);
				frac = Math.max(0, Math.min(1, frac));
				double v = min + frac * (max - min);
				v = Math.round(v / step) * step;
				set.accept(Math.max(min, Math.min(max, v)));
			}
		};
	}

	public static Row cycle(String label, String[] options, IntSupplier get, IntConsumer set) {
		return new Row() {
			public int height() {
				return 20;
			}

			public String label() {
				return label;
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				boolean hover = hit(mx, my, x, y, w, 20);
				rowBg(g, x, y, w, 20, hover);
				g.text(f, clip(f, label, w / 2 - 12), x + 5, y + 6, Theme.WHITE, false);
				int i = Math.floorMod(get.getAsInt(), options.length);
				String v = options[i];
				int bw = w / 2 - 4;
				int bx = x + w - bw - 2;
				g.fill(bx, y + 2, bx + bw, y + 17, Colors.alpha(Theme.accent(), hover ? 60 : 30));
				g.outline(bx, y + 2, bw, 15, Colors.fade(Theme.accent(), 0.7f));
				g.text(f, "<", bx + 4, y + 6, Theme.accent(), true);
				g.text(f, ">", bx + bw - 4 - f.width(">"), y + 6, Theme.accent(), true);
				String t = clip(f, v, bw - 24);
				g.text(f, t, bx + (bw - f.width(t)) / 2, y + 6, Theme.WHITE, true);
			}

			public boolean click(int x, int y, int w, int mx, int my) {
				int bw = w / 2 - 4;
				int bx = x + w - bw - 2;
				int cur = Math.floorMod(get.getAsInt(), options.length);
				boolean left = mx < bx + bw / 3 && mx >= bx;
				set.accept(Math.floorMod(cur + (left ? -1 : 1), options.length));
				return true;
			}
		};
	}

	public static Row action(String label, Runnable run) {
		return two(label, run, null, null);
	}

	/** One or two buttons side by side. */
	public static Row two(String a, Runnable ra, String b, Runnable rb) {
		return new Row() {
			public int height() {
				return 22;
			}

			public String label() {
				return a + (b == null ? "" : " " + b);
			}

			private int bw(int w) {
				return b == null ? w - 4 : (w - 8) / 2;
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				int bw = bw(w);
				button(g, f, x + 2, y + 1, bw, 19, a, hit(mx, my, x + 2, y + 1, bw, 19));
				if (b != null) {
					button(g, f, x + 6 + bw, y + 1, bw, 19, b, hit(mx, my, x + 6 + bw, y + 1, bw, 19));
				}
			}

			public boolean click(int x, int y, int w, int mx, int my) {
				int bw = bw(w);
				if (hit(mx, my, x + 2, y + 1, bw, 19)) {
					ra.run();
					return true;
				}
				if (b != null && hit(mx, my, x + 6 + bw, y + 1, bw, 19)) {
					rb.run();
					return true;
				}
				return false;
			}
		};
	}

	// ------------------------------------------------------------------ text input

	/** A text field with two buttons right next to it (used for "username | Connect | Disconnect"). */
	public static Row fieldAndButtons(String placeholder, Supplier<String> get, Consumer<String> set, int maxLen,
			String b1, Runnable r1, String b2, Runnable r2) {
		return new Row() {
			boolean focused = false;

			public int height() {
				return 24;
			}

			public String label() {
				return placeholder;
			}

			private int fieldW(int w) {
				return w - 2 * 68 - 12;
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				int fw = fieldW(w);
				int acc = Theme.accent();
				g.fill(x + 2, y + 2, x + 2 + fw, y + 21, 0xFF0A0A0A);
				g.outline(x + 2, y + 2, fw, 19, focused ? acc : Colors.fade(acc, 0.45f));
				String v = get.get();
				if (v.isEmpty() && !focused) {
					g.text(f, clip(f, placeholder, fw - 8), x + 7, y + 8, 0xFF707070, false);
				} else {
					String shown = clip(f, v, fw - 14);
					g.text(f, shown, x + 7, y + 8, Theme.WHITE, false);
					if (focused && (now / 500) % 2 == 0) {
						g.fill(x + 7 + f.width(shown), y + 6, x + 8 + f.width(shown), y + 17, acc);
					}
				}
				button(g, f, x + fw + 6, y + 2, 68, 19, b1, hit(mx, my, x + fw + 6, y + 2, 68, 19));
				button(g, f, x + fw + 76, y + 2, 68, 19, b2, hit(mx, my, x + fw + 76, y + 2, 68, 19));
			}

			public boolean click(int x, int y, int w, int mx, int my) {
				int fw = fieldW(w);
				focused = false;
				if (hit(mx, my, x + 2, y + 2, fw, 19)) {
					focused = true;
				} else if (hit(mx, my, x + fw + 6, y + 2, 68, 19)) {
					r1.run();
				} else if (hit(mx, my, x + fw + 76, y + 2, 68, 19)) {
					r2.run();
				}
				return true;
			}

			public boolean focusable() {
				return focused;
			}

			public void blur() {
				focused = false;
			}

			public void type(int cp) {
				String v = get.get();
				if (v.length() < maxLen && cp >= 32 && cp != 127) {
					set.accept(v + new String(Character.toChars(cp)));
				}
			}

			public void backspace() {
				String v = get.get();
				if (!v.isEmpty()) {
					set.accept(v.substring(0, v.length() - 1));
				}
			}

			public void enter() {
				focused = false;
				r1.run();
			}
		};
	}

	/** A plain text field (used by the search box). */
	public static Row field(String placeholder, Supplier<String> get, Consumer<String> set, int maxLen) {
		return new Row() {
			boolean focused = false;

			public int height() {
				return 18;
			}

			public String label() {
				return placeholder;
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				int acc = Theme.accent();
				g.fill(x, y, x + w, y + 16, 0xFF0A0A0A);
				g.outline(x, y, w, 16, focused ? acc : Colors.fade(acc, 0.45f));
				String v = get.get();
				if (v.isEmpty() && !focused) {
					g.text(f, placeholder, x + 5, y + 4, 0xFF707070, false);
				} else {
					String shown = clip(f, v, w - 12);
					g.text(f, shown, x + 5, y + 4, Theme.WHITE, false);
					if (focused && (now / 500) % 2 == 0) {
						g.fill(x + 5 + f.width(shown), y + 3, x + 6 + f.width(shown), y + 13, acc);
					}
				}
			}

			public boolean click(int x, int y, int w, int mx, int my) {
				focused = hit(mx, my, x, y, w, 16);
				return true;
			}

			public boolean focusable() {
				return focused;
			}

			public void blur() {
				focused = false;
			}

			public void type(int cp) {
				String v = get.get();
				if (v.length() < maxLen && cp >= 32 && cp != 127) {
					set.accept(v + new String(Character.toChars(cp)));
				}
			}

			public void backspace() {
				String v = get.get();
				if (!v.isEmpty()) {
					set.accept(v.substring(0, v.length() - 1));
				}
			}

			public void enter() {
				focused = false;
			}
		};
	}

	// ------------------------------------------------------------------ theme widgets

	public static Row swatches() {
		return new Row() {
			public int height() {
				return 28;
			}

			public String label() {
				return "theme presets";
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				for (int i = 0; i < Theme.NAMES.length; i++) {
					int sx = x + 5 + i * 24;
					int color = i == Theme.NAMES.length - 1 ? Colors.argb(255, Config.I.customR, Config.I.customG, Config.I.customB)
							: Theme.accentRaw(i);
					g.fill(sx, y + 4, sx + 20, y + 24, color);
					boolean sel = Config.I.themeIndex == i;
					g.outline(sx - 1, y + 3, 22, 22, sel ? Theme.WHITE : hit(mx, my, sx, y + 4, 20, 20) ? Theme.GRAY : 0xFF000000);
				}
			}

			public boolean click(int x, int y, int w, int mx, int my) {
				for (int i = 0; i < Theme.NAMES.length; i++) {
					if (hit(mx, my, x + 5 + i * 24, y + 4, 20, 20)) {
						Config.I.themeIndex = i;
						return true;
					}
				}
				return false;
			}
		};
	}

	public static Row colorPicker() {
		return new Row() {
			float h;
			float s;
			float v;
			int mode = 0; // 1 = hue bar, 2 = SV box

			{
				float[] hsv = Colors.toHsv(Theme.accent());
				h = hsv[0];
				s = hsv[1];
				v = hsv[2];
			}

			public int height() {
				return 66;
			}

			public String label() {
				return "custom colour picker";
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				int bx = x + 6;
				int by = y + 5;
				for (int cx = 0; cx < 100; cx += 2) {
					float sat = cx / 99f;
					g.fillGradient(bx + cx, by, bx + cx + 2, by + 56, Colors.hsv(h, sat, 1f), Colors.hsv(h, sat, 0f));
				}
				g.outline(bx - 1, by - 1, 102, 58, 0xFFFFFFFF);
				int px = bx + (int) (s * 99);
				int py = by + (int) ((1 - v) * 55);
				g.outline(px - 2, py - 2, 5, 5, 0xFFFFFFFF);

				int hx = bx + 108;
				for (int i = 0; i < 6; i++) {
					g.fillGradient(hx, by + i * 56 / 6, hx + 12, by + (i + 1) * 56 / 6 + 1,
							Colors.hsv(i / 6f, 1f, 1f), Colors.hsv((i + 1) / 6f, 1f, 1f));
				}
				g.outline(hx - 1, by - 1, 14, 58, 0xFFFFFFFF);
				int hy = by + (int) (h * 55);
				g.fill(hx - 2, hy, hx + 14, hy + 2, 0xFFFFFFFF);

				int rgb = Colors.hsv(h, s, v);
				g.fill(hx + 24, by, hx + 64, by + 24, rgb);
				g.outline(hx + 23, by - 1, 42, 26, 0xFFFFFFFF);
				String hex = String.format("#%06X", rgb & 0xFFFFFF);
				g.text(f, hex, hx + 24, by + 30, Theme.WHITE, true);
				g.text(f, "custom accent", hx + 24, by + 42, Theme.GRAY, false);
			}

			public boolean click(int x, int y, int w, int mx, int my) {
				int bx = x + 6;
				int by = y + 5;
				int hx = bx + 108;
				if (hit(mx, my, bx, by, 100, 56)) {
					mode = 2;
				} else if (hit(mx, my, hx, by, 12, 56)) {
					mode = 1;
				} else {
					mode = 0;
					return false;
				}
				drag(x, y, w, mx, my);
				return true;
			}

			public boolean draggable() {
				return true;
			}

			public void drag(int x, int y, int w, int mx, int my) {
				int bx = x + 6;
				int by = y + 5;
				if (mode == 2) {
					s = Math.max(0f, Math.min(1f, (mx - bx) / 99f));
					v = 1f - Math.max(0f, Math.min(1f, (my - by) / 55f));
				} else if (mode == 1) {
					h = Math.max(0f, Math.min(0.999f, (my - by) / 55f));
				} else {
					return;
				}
				int rgb = Colors.hsv(h, s, v);
				Config c = Config.I;
				c.customR = (rgb >> 16) & 255;
				c.customG = (rgb >> 8) & 255;
				c.customB = rgb & 255;
				c.themeIndex = Theme.NAMES.length - 1;
			}
		};
	}

	// ------------------------------------------------------------------ Feature Lab

	public static Row feature(String name, String description, boolean experimental, BooleanSupplier get, Consumer<Boolean> set, Runnable reset) {
		return new Row() {
			float anim = get.getAsBoolean() ? 1f : 0f;

			public int height() {
				return 36;
			}

			public String label() {
				return name + " " + description;
			}

			public void render(GuiGraphicsExtractor g, Font f, int x, int y, int w, int mx, int my, long now) {
				rowBg(g, x, y, w, 36, hit(mx, my, x, y, w, 36));
				String tag = experimental ? "EXPERIMENTAL" : "STABLE";
				int tagColor = experimental ? 0xFFFFA040 : Theme.GREEN;
				g.text(f, clip(f, name, w - 140), x + 5, y + 4, Theme.WHITE, true);
				g.text(f, tag, x + 5 + f.width(clip(f, name, w - 140)) + 6, y + 4, tagColor, false);
				g.text(f, clip(f, description, w - 12), x + 5, y + 15, Theme.GRAY, false);
				anim += ((get.getAsBoolean() ? 1f : 0f) - anim) * 0.3f;
				int tx = x + w - 30;
				g.fill(tx, y + 3, tx + 24, y + 14, Colors.mix(0xFF2A2A2A, Theme.accent(), anim));
				g.outline(tx, y + 3, 24, 11, Colors.fade(Theme.accent(), 0.8f));
				int kx = tx + 2 + (int) (anim * 12);
				g.fill(kx, y + 5, kx + 8, y + 12, Theme.WHITE);
				button(g, f, x + w - 52, y + 22, 50, 12, "Reset", hit(mx, my, x + w - 52, y + 22, 50, 12));
			}

			public boolean click(int x, int y, int w, int mx, int my) {
				if (hit(mx, my, x + w - 52, y + 22, 50, 12)) {
					reset.run();
				} else {
					set.accept(!get.getAsBoolean());
				}
				return true;
			}
		};
	}
}
