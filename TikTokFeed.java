package nl.donuthud.client;

import java.util.ArrayList;
import java.util.List;

/** The most recent TikTok live chat messages (shown in a small HUD panel). */
public final class TikTokFeed {
	private TikTokFeed() {
	}

	public record Msg(String user, String text, long time) {
	}

	private static final List<Msg> MSGS = new ArrayList<>();

	public static void add(String user, String text) {
		MSGS.add(new Msg(user, text, System.currentTimeMillis()));
		while (MSGS.size() > 30) {
			MSGS.remove(0);
		}
	}

	public static List<Msg> recent(int n, long now) {
		List<Msg> out = new ArrayList<>();
		for (int i = MSGS.size() - 1; i >= 0 && out.size() < n; i--) {
			Msg m = MSGS.get(i);
			if (now - m.time() < 30_000) {
				out.add(0, m);
			}
		}
		return out;
	}
}
