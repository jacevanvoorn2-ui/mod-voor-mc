package nl.donuthud.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/** The custom sky only shows in the overworld while you can see the real sky; it fades in and out. */
public final class SkyGate {
	private SkyGate() {
	}

	private static float visibility = 0f;
	private static long last = 0;

	public static float visibility(long now) {
		Minecraft mc = Minecraft.getInstance();
		boolean open = false;
		if (mc.player != null && mc.level != null) {
			open = mc.level.dimension() == Level.OVERWORLD && mc.level.canSeeSky(mc.player.blockPosition());
		}
		float dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1000f);
		last = now;
		visibility += ((open ? 1f : 0f) - visibility) * Math.min(1f, dt * 3f);
		return visibility;
	}
}
