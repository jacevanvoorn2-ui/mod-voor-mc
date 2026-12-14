package nl.donuthud.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the HUD panels with the mouse. Positions are saved as fractions of the screen. */
public final class LayoutScreen extends Screen {
	private interface Setter {
		void set(float fx, float fy);
	}

	private record Box(String name, IntSupplier w, IntSupplier h, java.util.function.Supplier<Float> fx,
			java.util.function.Supplier<Float> fy, Setter setter) {
	}

	private final List<Box> boxes = new ArrayList<>();
	private Box dragging;
	private int grabX;
	private int grabY;
	private int mx;
	private int my;
	private boolean pressHandled = false;
	private boolean closeRequested = false;

	public LayoutScreen() {
		super(Component.literal("Layout"));
		Config c = Config.I;
		boxes.add(new Box("Profit HUD", () -> Layout.PROFIT_W, Hud::profitHeight, () -> c.profitX, () -> c.profitY,
				(x, y) -> {
					c.profitX = x;
					c.profitY = y;
				}));
		boxes.add(new Box("Profit graph", () -> Layout.GRAPH_W, () -> Layout.GRAPH_H, () -> c.graphX, () -> c.graphY,
				(x, y) -> {
					c.graphX = x;
					c.graphY = y;
				}));
		boxes.add(new Box("Top payers", () -> Layout.BOARD_W, Hud::boardHeight, () -> c.boardX, () -> c.boardY,
				(x, y) -> {
					c.boardX = x;
					c.boardY = y;
				}));
		boxes.add(new Box("TikTok LIVE", () -> Layout.FEED_W, () -> 74, () -> c.feedX, () -> c.feedY,
				(x, y) -> {
					c.feedX = x;
					c.feedY = y;
				}));
		boxes.add(new Box("Game panel", () -> Layout.GAME_W, () -> Layout.GAME_H, () -> c.gameX, () -> c.gameY,
				(x, y) -> {
					c.gameX = x;
					c.gameY = y;
				}));
	}

	@Override
	protected void init() {
		Minecraft.getInstance().mouseHandler.releaseMouse();
	}

	@Override
	public void onClose() {
		Config.save();
		Minecraft.getInstance().gui.setScreen(new MenuScreen());
	}

	private int bx(Box b) {
		return Layout.x(b.fx().get(), b.w().getAsInt(), this.width);
	}

	private int by(Box b) {
		return Layout.y(b.fy().get(), b.h().getAsInt(), this.height);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			return super.mouseClicked(event, doubleClick);
		}
		if (!pressHandled) {
			pressHandled = true;
			press();
			if (closeRequested) {
				closeRequested = false;
				this.onClose();
			}
		}
		return true;
	}

	private void readMouse() {
		Minecraft mc = Minecraft.getInstance();
		mx = (int) mc.mouseHandler.getScaledXPos(mc.getWindow());
		my = (int) mc.mouseHandler.getScaledYPos(mc.getWindow());
	}

	private void moveDragged() {
		if (dragging != null) {
			Box b = dragging;
			b.setter().set(Layout.fx(mx - grabX, b.w().getAsInt(), this.width), Layout.fy(my - grabY, b.h().getAsInt(), this.height));
		}
	}

	private void press() {
		readMouse();
		int bw = 80;
		int baseY = this.height - 28;
		if (Rows.hit(mx, my, this.width / 2 - bw - 4, baseY, bw, 18)) {
			Config.I.resetLayout();
			return;
		}
		if (Rows.hit(mx, my, this.width / 2 + 4, baseY, bw, 18)) {
			closeRequested = true;
			return;
		}
		for (int i = boxes.size() - 1; i >= 0; i--) {
			Box b = boxes.get(i);
			if (Rows.hit(mx, my, bx(b), by(b), b.w().getAsInt(), b.h().getAsInt())) {
				dragging = b;
				grabX = mx - bx(b);
				grabY = my - by(b);
				return;
			}
		}
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null) {
			readMouse();
			moveDragged();
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		pressHandled = false;
		return super.mouseReleased(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0x88000000);
		for (int x = 0; x < this.width; x += 20) {
			g.fill(x, 0, x + 1, this.height, 0x14FFFFFF);
		}
		for (int y = 0; y < this.height; y += 20) {
			g.fill(0, y, this.width, y + 1, 0x14FFFFFF);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		boolean down = Minecraft.getInstance().mouseHandler.isLeftPressed();
		if (down && !pressHandled) {
			pressHandled = true;
			press();
		} else if (!down) {
			pressHandled = false;
			dragging = null;
		} else if (dragging != null) {
			readMouse();
			moveDragged();
		}
		mx = mouseX;
		my = mouseY;
		int acc = Theme.accent();
		for (Box b : boxes) {
			int x = bx(b);
			int y = by(b);
			int w = b.w().getAsInt();
			int h = b.h().getAsInt();
			boolean active = b == dragging;
			g.fill(x, y, x + w, y + h, Colors.alpha(acc, active ? 120 : 60));
			g.outline(x, y, w, h, active ? Theme.WHITE : acc);
			g.text(this.font, b.name(), x + 4, y + 4, Theme.WHITE, true);
		}
		String hint = "Drag the panels where you want them";
		g.text(this.font, hint, (this.width - this.font.width(hint)) / 2, this.height / 2 - 4, Theme.WHITE, true);

		int bw = 80;
		int baseY = this.height - 28;
		button(g, this.width / 2 - bw - 4, baseY, bw, "Reset", mouseX, mouseY);
		button(g, this.width / 2 + 4, baseY, bw, "Done", mouseX, mouseY);
		if (closeRequested) {
			closeRequested = false;
			this.onClose();
		}
	}

	private void button(GuiGraphicsExtractor g, int x, int y, int w, String text, int mouseX, int mouseY) {
		int acc = Theme.accent();
		boolean hover = Rows.hit(mouseX, mouseY, x, y, w, 18);
		g.fill(x, y, x + w, y + 18, Colors.mix(Theme.panel(), acc, hover ? 0.5f : 0.16f));
		g.outline(x, y, w, 18, hover ? Theme.WHITE : acc);
		g.text(this.font, text, x + (w - this.font.width(text)) / 2, y + 5, Theme.WHITE, true);
	}
}
