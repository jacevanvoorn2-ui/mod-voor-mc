package nl.donuthud.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** UI sounds built from vanilla events only (pitch-shifted clicks make chimes). */
public final class Sound {
	private Sound() {
	}

	private record Pending(long at, float pitch, boolean boom) {
	}

	private static final List<Pending> QUEUE = new ArrayList<>();

	public static void click(float pitch) {
		if (!Config.I.soundOn) {
			return;
		}
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
	}

	private static void boomNow(float pitch) {
		if (!Config.I.soundOn) {
			return;
		}
		Minecraft.getInstance().getSoundManager()
				.play(SimpleSoundInstance.forUI(SoundEvents.GENERIC_EXPLODE.value(), pitch, 0.35f));
	}

	public static void later(long delayMs, float pitch) {
		QUEUE.add(new Pending(System.currentTimeMillis() + delayMs, pitch, false));
	}

	public static void coin() {
		click(1.7f);
		later(90, 2.0f);
	}

	public static void loss() {
		click(0.7f);
		later(110, 0.55f);
	}

	public static void fanfare() {
		click(1.0f);
		later(120, 1.25f);
		later(240, 1.5f);
		later(400, 2.0f);
	}

	public static void boom() {
		boomNow(1.6f);
	}

	/** Called every HUD frame. */
	public static void pump(long now) {
		for (int i = QUEUE.size() - 1; i >= 0; i--) {
			Pending p = QUEUE.get(i);
			if (now >= p.at()) {
				QUEUE.remove(i);
				if (p.boom()) {
					boomNow(p.pitch());
				} else {
					click(p.pitch());
				}
			}
		}
	}
}
