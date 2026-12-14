package nl.donuthud.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

import nl.donuthud.client.Rows.Row;
import nl.donuthud.client.game.GameManager;

/** TheSpearMace's Donutmod menu: black & gold, sidebar pages, search, scrolling, animated opening. */
public final class MenuScreen extends Screen {
	private enum Page {
		DASHBOARD("Dashboard"), PROFIT("Profit HUD"), SKY("Sky"), TIKTOK("TikTok LIVE"), GAMES("Games"), PAY("Pay Confirm"),
		HUD("HUD & Layout"), ALERTS("Alerts"), THEME("Theme"), STATS("Statistics"), LAB("Feature Lab");

		final String label;

		Page(String label) {
			this.label = label;
		}
	}

	private static final Sprite[] ICONS = {Sprite.STAR, Sprite.COIN, Sprite.DONUT_SMALL, Sprite.HEART, Sprite.SWORD, Sprite.COIN_RED,
			Sprite.GIFT, Sprite.STAR, Sprite.DONUT_SMALL, Sprite.COIN, Sprite.GIFT};

	private static final double[] GOALS = {0, 100_000, 1_000_000, 10_000_000, 100_000_000, 1_000_000_000};
	private static final String[] GOAL_N = {"Off", "$100K", "$1M", "$10M", "$100M", "$1B"};
	private static final double[] MILES = {0, 100_000, 1_000_000, 10_000_000};
	private static final String[] MILE_N = {"Off", "$100K", "$1M", "$10M"};
	private static final double[] BIG = {100_000, 1_000_000, 10_000_000, 100_000_000};
	private static final String[] BIG_N = {"$100K", "$1M", "$10M", "$100M"};
	private static final double[] PAYMIN = {0, 10_000, 100_000, 1_000_000, 10_000_000};
	private static final String[] PAYMIN_N = {"Every payment", "$10K+", "$100K+", "$1M+", "$10M+"};
	private static final double[] FGOAL = {0, 10, 25, 50, 100, 250, 500, 1000};
	private static final String[] FGOAL_N = {"Off", "10", "25", "50", "100", "250", "500", "1000"};
	private static final int[] LOBBY = {15, 30, 60, 120};
	private static final String[] LOBBY_N = {"15 s", "30 s", "60 s", "120 s"};
	private static final int[] PORTS = {8765, 8766, 9000, 9001};
	private static final String[] PORT_N = {"8765", "8766", "9000", "9001"};
	private static final String[] JOIN_KW = {"!join", "!enter", "!play", "join"};
	private static final String[] WHEEL_KW = {"!spin", "!wheel", "spin"};
	private static final String[] RACE_KW = {"!race", "!ride", "race"};
	private static final String[] RAFFLE_KW = {"!raffle", "!ticket", "raffle"};
	private static final String[] HEADS_KW = {"!heads", "!h", "heads"};
	private static final String[] TAILS_KW = {"!tails", "!t", "tails"};

	private static Page page = Page.DASHBOARD;
	private static String search = "";
	private static long resetArmed = 0;

	private final long openedAt = System.currentTimeMillis();
	private final Row searchRow = Rows.field("Search settings...", () -> search, v -> {
		search = v;
		scroll = 0;
		rebuild();
	}, 24);

	private List<Row> rows = new ArrayList<>();
	private float scroll = 0;
	private float scrollTarget = 0;
	private Row focus;
	private int dragIndex = -1;
	private int lastButton = -99;
	private boolean pressHandled = false;
	private boolean closeRequested = false;
	private int eventClicks = 0;
	private int pollClicks = 0;
	private boolean mouseDown = false;
	private int mx;
	private int my;
	private double dmx;
	private double dmy;

	// geometry
	private int px;
	private int py;
	private int pw;
	private int ph;
	private int sbX;
	private int sbW;
	private int ctX;
	private int ctY;
	private int ctW;
	private int ctH;

	public MenuScreen() {
		super(Component.literal("TheSpearMace's Donutmod"));
	}

	@Override
	protected void init() {
		Minecraft.getInstance().mouseHandler.releaseMouse();
		pw = Math.min(430, this.width - 8);
		ph = Math.min(262, this.height - 8);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		sbX = px + 6;
		sbW = 100;
		ctX = px + 112;
		ctY = py + 30;
		ctW = pw - 120;
		ctH = ph - 30 - 14;
		rebuild();
	}

	@Override
	public void onClose() {
		Config.save();
		super.onClose();
	}

	// ------------------------------------------------------------------ rows

	private void rebuild() {
		rows = search.isBlank() ? pageRows(page) : searchRows();
		focus = null;
		dragIndex = -1;
		clampScroll();
	}

	private List<Row> searchRows() {
		List<Row> out = new ArrayList<>();
		String q = search.toLowerCase();
		for (Page p : Page.values()) {
			for (Row r : pageRows(p)) {
				if (!r.label().isEmpty() && r.label().toLowerCase().contains(q)) {
					out.add(r);
				}
			}
		}
		if (out.isEmpty()) {
			out.add(Rows.info(() -> "No settings match \"" + search + "\""));
		}
		return out;
	}

	private int totalHeight() {
		int t = 0;
		for (Row r : rows) {
			t += r.height();
		}
		return t;
	}

	private void clampScroll() {
		float max = Math.max(0, totalHeight() - ctH);
		scrollTarget = Math.max(0, Math.min(max, scrollTarget));
		scroll = Math.max(0, Math.min(max, scroll));
	}

	private static String onOff(boolean b) {
		return b ? "ON" : "OFF";
	}

	private static int idx(double[] arr, double v) {
		for (int i = 0; i < arr.length; i++) {
			if (arr[i] == v) {
				return i;
			}
		}
		return 0;
	}

	private static int idx(int[] arr, int v) {
		for (int i = 0; i < arr.length; i++) {
			if (arr[i] == v) {
				return i;
			}
		}
		return 0;
	}

	private static int idx(String[] arr, String v) {
		for (int i = 0; i < arr.length; i++) {
			if (arr[i].equalsIgnoreCase(v)) {
				return i;
			}
		}
		return 0;
	}

	private static void note(String title, String sub) {
		Alerts.pushCustom(title, sub, Theme.accent(), Sprite.STAR, false);
	}

	private List<Row> pageRows(Page p) {
		Config c = Config.I;
		List<Row> r = new ArrayList<>();
		switch (p) {
			case DASHBOARD:
				r.add(Rows.header("Overview"));
				r.add(Rows.info(() -> "Profit " + Money.signed(ProfitTracker.profit()) + "    lifetime " + Money.signed(Config.I.lifetimeProfit), () -> Theme.WHITE));
				r.add(Rows.info(() -> "TikTok: " + TikTokManager.message(), () -> TikTokManager.state() == TikTokManager.State.CONNECTED ? Theme.GREEN
						: TikTokManager.state() == TikTokManager.State.ERROR ? Theme.RED : Theme.GRAY));
				r.add(Rows.info(() -> "Game: " + GameManager.status()));
				r.add(Rows.info(() -> "Sky: " + SkyFx.NAMES[SkyFx.active(System.currentTimeMillis())] + (Config.I.skyPreset == 0 && !Config.I.skyCycle ? "" : "  (only above ground)")));
				r.add(Rows.header("Profiles"));
				for (int i = 1; i <= 3; i++) {
					final int n = i;
					r.add(Rows.two("Save profile " + n, () -> note("Profile " + n, Config.saveProfile(n) ? "saved" : "could not save"),
							"Load profile " + n, () -> {
								boolean ok = Config.loadProfile(n);
								note("Profile " + n, ok ? "loaded" : "no saved profile");
								rebuild();
							}));
				}
				r.add(Rows.header("Safety"));
				r.add(Rows.two("Backup settings now", () -> note("Backup", Config.backup() ? "saved to config/donuthud-backups" : "failed"),
						"Reset ALL settings", () -> {
							long now = System.currentTimeMillis();
							if (now - resetArmed < 5000) {
								Config.resetAll();
								resetArmed = 0;
								note("Settings reset", "back to factory defaults");
								rebuild();
							} else {
								resetArmed = now;
								note("Reset all settings?", "click again within 5 seconds");
							}
						}));
				r.add(Rows.action("Edit HUD layout (drag panels)", () -> Minecraft.getInstance().gui.setScreen(new LayoutScreen())));
				break;
			case PROFIT:
				r.add(Rows.header("Profit tracking"));
				r.add(Rows.toggle("Profit HUD", () -> c.hudEnabled, v -> c.hudEnabled = v));
				r.add(Rows.cycle("Profit goal", GOAL_N, () -> idx(GOALS, c.goal), i -> c.goal = GOALS[i]));
				r.add(Rows.cycle("Milestone alert every", MILE_N, () -> idx(MILES, c.milestone), i -> c.milestone = MILES[i]));
				r.add(Rows.info(() -> "Income +$" + Money.format(ProfitTracker.earned()) + "   Expenses -$" + Money.format(ProfitTracker.spent())
						+ "   Net " + Money.signed(ProfitTracker.profit()), () -> Theme.WHITE));
				r.add(Rows.two("Reset session", ProfitTracker::reset, "Simulate payment",
						() -> ProfitTracker.record(Kind.RECEIVED, 12_500 + Math.round(Math.random() * 90_000), "TestUser")));
				r.add(Rows.header("Payments not detected?"));
				r.add(Rows.info(() -> "Money messages your server sent (OK = counted, ?? = not recognised):"));
				for (int i = 0; i < 6; i++) {
					final int n = i;
					r.add(Rows.info(() -> {
						List<ChatParser.Seen> seen = ChatParser.seen(6);
						int k = seen.size() - 6 + n;
						if (k < 0 || k >= seen.size()) {
							return n == 0 && seen.isEmpty() ? "(nothing yet - make a payment or a sale)" : "";
						}
						ChatParser.Seen s = seen.get(k);
						return (s.matched() ? "[OK] " : "[??] ") + s.text();
					}, () -> Theme.WHITE));
				}
				r.add(Rows.toggle("Save these lines to config/donuthud-chatlog.txt", () -> c.captureChat, v -> c.captureChat = v));
				r.add(Rows.toggle("Count a line that is only an amount as a sale", () -> c.countSales, v -> c.countSales = v));
				r.add(Rows.toggle("Also read sales from the action bar", () -> c.salesFromActionBar, v -> c.salesFromActionBar = v));
				r.add(Rows.info(() -> "Test any line: /dhud line You paid Steve $5K  (counts nothing, only tells you if it is recognised)"));
				r.add(Rows.info(() -> "Patterns can be edited in config/donuthud.json"));
				break;
			case SKY:
				r.add(Rows.header("Custom sky (only above ground, overworld)"));
				r.add(Rows.cycle("Sky", SkyFx.NAMES, () -> c.skyPreset, i -> c.skyPreset = i));
				r.add(Rows.slider("Intensity", 10, 100, 5, () -> c.skyIntensity, v -> c.skyIntensity = (int) v, v -> (int) v + "%"));
				r.add(Rows.toggle("Auto-cycle skies", () -> c.skyCycle, v -> c.skyCycle = v));
				r.add(Rows.slider("Seconds per sky", 10, 120, 5, () -> c.skyCycleSeconds, v -> c.skyCycleSeconds = (int) v, v -> (int) v + " s"));
				r.add(Rows.two("Next sky", () -> c.skyPreset = 1 + (c.skyPreset % (SkyFx.NAMES.length - 1)), "Random sky",
						() -> c.skyPreset = 1 + (int) (Math.random() * (SkyFx.NAMES.length - 1))));
				r.add(Rows.header("Real sun and moon"));
				r.add(Rows.info(() -> "The 'DonutHUD Skies' resource pack gives a donut sun and neon moons."));
				r.add(Rows.info(() -> "Options > Resource Packs: enable or disable it there."));
				r.add(Rows.info(() -> "The sky layers fade out underground, in the Nether and in the End."));
				break;
			case TIKTOK:
				r.add(Rows.header("TikTok LIVE connection"));
				r.add(Rows.fieldAndButtons("TikTok username", () -> c.tiktokUser, v -> c.tiktokUser = v, 24,
						"Connect", () -> TikTokManager.connect(Config.I.tiktokUser), "Disconnect", TikTokManager::disconnect));
				r.add(Rows.info(() -> "Status: " + TikTokManager.message(), () -> switch (TikTokManager.state()) {
					case CONNECTED -> Theme.GREEN;
					case ERROR -> Theme.RED;
					default -> Theme.WHITE;
				}));
				r.add(Rows.info(() -> "Viewers " + TikTokEvents.viewers + "   New followers " + TikTokEvents.followers + "   Likes " + TikTokEvents.likes
						+ "   Gifts " + TikTokEvents.gifts));
				r.add(Rows.info(() -> "Needs Node.js from nodejs.org. The first connect installs the TikTok library (about a minute)."));
				r.add(Rows.toggle("Reconnect automatically", () -> c.autoReconnect, v -> c.autoReconnect = v));
				r.add(Rows.toggle("Connect when the game starts", () -> c.tiktokAutoConnect, v -> c.tiktokAutoConnect = v));
				r.add(Rows.header("Events"));
				r.add(Rows.toggle("Show chat + status panel", () -> c.showFeed, v -> c.showFeed = v));
				r.add(Rows.toggle("Alerts for gifts, follows and shares", () -> c.tiktokAlerts, v -> c.tiktokAlerts = v));
				r.add(Rows.toggle("Heart / sword rain on gifts", () -> c.giftRain, v -> c.giftRain = v));
				r.add(Rows.cycle("Follower goal", FGOAL_N, () -> idx(FGOAL, c.followGoal), i -> c.followGoal = FGOAL[i]));
				r.add(Rows.header("Viewer commands in chat"));
				r.add(Rows.toggle("Allow !sky !swords !donuts !hearts !confetti !fireworks", () -> c.viewerCommands, v -> c.viewerCommands = v));
				r.add(Rows.slider("Cooldown", 0, 120, 5, () -> c.viewerCooldown, v -> c.viewerCooldown = (int) v, v -> (int) v + " s"));
				r.add(Rows.header("Join words"));
				r.add(Rows.cycle("Giveaway / join", JOIN_KW, () -> idx(JOIN_KW, c.joinKeyword), i -> c.joinKeyword = JOIN_KW[i]));
				r.add(Rows.cycle("Wheel", WHEEL_KW, () -> idx(WHEEL_KW, c.wheelKeyword), i -> c.wheelKeyword = WHEEL_KW[i]));
				r.add(Rows.cycle("Horse race", RACE_KW, () -> idx(RACE_KW, c.raceKeyword), i -> c.raceKeyword = RACE_KW[i]));
				r.add(Rows.cycle("Raffle", RAFFLE_KW, () -> idx(RAFFLE_KW, c.raffleKeyword), i -> c.raffleKeyword = RAFFLE_KW[i]));
				r.add(Rows.cycle("Coinflip heads", HEADS_KW, () -> idx(HEADS_KW, c.headsKeyword), i -> c.headsKeyword = HEADS_KW[i]));
				r.add(Rows.cycle("Coinflip tails", TAILS_KW, () -> idx(TAILS_KW, c.tailsKeyword), i -> c.tailsKeyword = TAILS_KW[i]));
				r.add(Rows.info(() -> "Any word: /dhud keyword <join|wheel|race|raffle|heads|tails> <word>"));
				r.add(Rows.header("Connection"));
				r.add(Rows.toggle("Local receiver (127.0.0.1 only)", () -> c.bridgeEnabled, v -> {
					c.bridgeEnabled = v;
					TikTokBridge.restart();
				}));
				r.add(Rows.cycle("Receiver port", PORT_N, () -> idx(PORTS, c.bridgePort), i -> {
					c.bridgePort = PORTS[i];
					TikTokBridge.restart();
				}));
				r.add(Rows.info(() -> "Receiver: " + TikTokBridge.status()));
				break;
			case GAMES:
				r.add(Rows.header("Open a lobby (viewers type the join word)"));
				r.add(Rows.two("Wheel of Fortune", () -> GameManager.openLobby(GameManager.Type.WHEEL), "Horse Race", () -> GameManager.openLobby(GameManager.Type.RACE)));
				r.add(Rows.two("Raffle", () -> GameManager.openLobby(GameManager.Type.RAFFLE), "Giveaway", () -> GameManager.openLobby(GameManager.Type.GIVEAWAY)));
				r.add(Rows.two("Coinflip vote", () -> GameManager.openLobby(GameManager.Type.COINFLIP), "Reaction game", () -> GameManager.openLobby(GameManager.Type.REACTION)));
				r.add(Rows.two("Chat poll", () -> GameManager.openLobby(GameManager.Type.POLL), "Stop game", GameManager::stop));
				r.add(Rows.two("Start / draw / flip", GameManager::start, "Add 5 test viewers", GameManager::fillTest));
				r.add(Rows.info(() -> GameManager.status(), () -> Theme.WHITE));
				r.add(Rows.header("Giveaway"));
				r.add(Rows.slider("Number of winners", 1, 5, 1, () -> c.giveawayWinners, v -> c.giveawayWinners = (int) v, v -> String.valueOf((int) v)));
				r.add(Rows.info(() -> "Viewers join with " + Config.I.joinKeyword + " (no duplicates). Remove: /dhud giveaway remove <name>"));
				r.add(Rows.header("Behaviour"));
				r.add(Rows.toggle("Open a lobby when a viewer types a game word", () -> c.autoOpenLobby, v -> c.autoOpenLobby = v));
				r.add(Rows.toggle("Start automatically after the lobby time", () -> c.autoStart, v -> c.autoStart = v));
				r.add(Rows.cycle("Lobby time", LOBBY_N, () -> idx(LOBBY, c.lobbySeconds), i -> c.lobbySeconds = LOBBY[i]));
				r.add(Rows.toggle("Wheel slices are the viewers (not prizes)", () -> c.wheelUsesViewers, v -> c.wheelUsesViewers = v));
				r.add(Rows.info(() -> "Poll: /dhud poll Question | Option A | Option B | Option C"));
				break;
			case PAY:
				r.add(Rows.header("Pay Confirm (only your own /pay command)"));
				r.add(Rows.toggle("Ask before sending /pay", () -> c.payConfirm, v -> c.payConfirm = v));
				r.add(Rows.cycle("Ask from", PAYMIN_N, () -> idx(PAYMIN, c.payConfirmMin), i -> c.payConfirmMin = PAYMIN[i]));
				r.add(Rows.slider("Duplicate block", 0, 30, 1, () -> c.payDoubleBlockSeconds, v -> c.payDoubleBlockSeconds = (int) v,
						v -> (int) v == 0 ? "off" : (int) v + " s"));
				r.add(Rows.toggle("Sound effects", () -> c.payConfirmSound, v -> c.payConfirmSound = v));
				r.add(Rows.info(() -> "Holds back YOUR /pay command. Press Y to confirm or N to cancel (or /dhud confirm, /dhud cancel). "
						+ "Nothing is bypassed: the server still decides. 'Server confirmed' only appears when the server's own 'You paid ...' message arrives."));
				r.add(Rows.header("Payment history"));
				for (int i = 0; i < 6; i++) {
					final int n = i;
					r.add(Rows.info(() -> {
						List<PayConfirm.Entry> h = PayConfirm.history(6);
						int k = h.size() - 6 + n;
						if (k < 0 || k >= h.size()) {
							return n == 0 && h.isEmpty() ? "(no payments yet)" : "";
						}
						PayConfirm.Entry e = h.get(k);
						return e.status + " - " + e.text;
					}, () -> Theme.WHITE));
				}
				r.add(Rows.two("Confirm now", PayConfirm::confirm, "Cancel", PayConfirm::cancel));
				break;
			case HUD:
				r.add(Rows.header("Panels"));
				r.add(Rows.toggle("Profit HUD", () -> c.hudEnabled, v -> c.hudEnabled = v));
				r.add(Rows.toggle("Profit graph", () -> c.showGraph, v -> c.showGraph = v));
				r.add(Rows.toggle("Top payers board", () -> c.showBoard, v -> c.showBoard = v));
				r.add(Rows.toggle("TikTok chat + status panel", () -> c.showFeed, v -> c.showFeed = v));
				r.add(Rows.toggle("Recent transactions", () -> c.showRecent, v -> c.showRecent = v));
				r.add(Rows.toggle("Profit per hour", () -> c.showRate, v -> c.showRate = v));
				r.add(Rows.toggle("Compact profit panel", () -> c.compactHud, v -> c.compactHud = v));
				r.add(Rows.slider("Panel opacity", 20, 100, 5, () -> c.hudOpacity, v -> c.hudOpacity = (int) v, v -> (int) v + "%"));
				r.add(Rows.header("Layout"));
				r.add(Rows.action("Edit layout (drag panels with the mouse)", () -> Minecraft.getInstance().gui.setScreen(new LayoutScreen())));
				r.add(Rows.action("Reset layout", () -> {
					c.resetLayout();
					note("Layout", "panels back on default spots");
				}));
				break;
			case ALERTS:
				r.add(Rows.header("Alerts"));
				r.add(Rows.toggle("Payment alerts", () -> c.alertsEnabled, v -> c.alertsEnabled = v));
				r.add(Rows.toggle("Sound effects", () -> c.soundOn, v -> c.soundOn = v));
				r.add(Rows.slider("Alert time", 2, 12, 1, () -> c.alertSeconds, v -> c.alertSeconds = (int) v, v -> (int) v + " s"));
				r.add(Rows.cycle("Sword rain from", BIG_N, () -> idx(BIG, c.bigPayment), i -> c.bigPayment = BIG[i]));
				r.add(Rows.header("Test"));
				r.add(Rows.two("Payment", () -> ProfitTracker.record(Kind.RECEIVED, 12_500, "TestUser"), "Big payment",
						() -> ProfitTracker.record(Kind.RECEIVED, Math.max(Config.I.bigPayment, 2_000_000), "BigSpender")));
				r.add(Rows.two("Sword rain", () -> Fx.swordRain(System.currentTimeMillis(), 4000), "Donut rain",
						() -> Fx.rain(Sprite.DONUT, 2, System.currentTimeMillis(), 4000)));
				r.add(Rows.two("Fireworks", () -> Fx.requestFireworks(4), "Confetti", Fx::requestConfetti));
				break;
			case THEME:
				r.add(Rows.header("Theme"));
				r.add(Rows.swatches());
				r.add(Rows.info(() -> "Selected: " + Theme.NAMES[Config.I.themeIndex]));
				r.add(Rows.colorPicker());
				r.add(Rows.toggle("Tint the vanilla menus too", () -> c.tintMenus, v -> c.tintMenus = v));
				break;
			case STATS:
				r.add(Rows.header("This session"));
				r.add(Rows.info(() -> "Playtime " + Money.duration(System.currentTimeMillis() - ProfitTracker.startMs) + "   Payments " + ProfitTracker.count, () -> Theme.WHITE));
				r.add(Rows.info(() -> "Best payment: " + (Stats.bestPayment > 0 ? "$" + Money.format(Stats.bestPayment) + " (" + Stats.bestWho + ")" : "none yet"), () -> Theme.WHITE));
				r.add(Rows.header("Top payers"));
				for (int i = 0; i < 5; i++) {
					final int n = i;
					r.add(Rows.info(() -> {
						List<Map.Entry<String, Double>> t = Stats.topPayers(5);
						return n < t.size() ? (n + 1) + ". " + t.get(n).getKey() + "  $" + Money.format(t.get(n).getValue()) : "";
					}, () -> Theme.WHITE));
				}
				r.add(Rows.header("Top TikTok gifters"));
				for (int i = 0; i < 3; i++) {
					final int n = i;
					r.add(Rows.info(() -> {
						List<Map.Entry<String, Integer>> t = Stats.topGifters(3);
						return n < t.size() ? (n + 1) + ". " + t.get(n).getKey() + "  " + t.get(n).getValue() + " gifts" : "";
					}, () -> Theme.WHITE));
				}
				r.add(Rows.header("Past sessions"));
				List<History.Session> sessions = History.load();
				for (int i = 0; i < Math.min(5, sessions.size()); i++) {
					History.Session s = sessions.get(sessions.size() - 1 - i);
					String line = s.date + "  " + Money.signed(s.profit) + "  (" + s.payments + " payments, " + Money.duration(s.durationMs) + ")";
					r.add(Rows.info(() -> line, () -> Theme.WHITE));
				}
				if (sessions.isEmpty()) {
					r.add(Rows.info(() -> "(saved when you reset a session or close the game)"));
				}
				r.add(Rows.header("Giveaway history"));
				List<History.Giveaway> gv = History.loadGiveaways();
				for (int i = 0; i < Math.min(4, gv.size()); i++) {
					History.Giveaway x = gv.get(gv.size() - 1 - i);
					String line = x.date + "  " + String.join(", ", x.winners) + "  (" + x.participants + " entered)";
					r.add(Rows.info(() -> line, () -> Theme.WHITE));
				}
				if (gv.isEmpty()) {
					r.add(Rows.info(() -> "(no giveaways yet)"));
				}
				break;
			default:
				r.add(Rows.header("Feature Lab"));
				r.add(Rows.info(() -> "Every switch here changes a real setting. Reset puts one feature back to its default."));
				r.add(Rows.feature("Sky auto-cycle", "Switches sky every few seconds with a fade.", true,
						() -> c.skyCycle, v -> c.skyCycle = v, () -> c.skyCycle = false));
				r.add(Rows.feature("Pay Confirm", "Holds back your own /pay until you confirm (Y/N).", true,
						() -> c.payConfirm, v -> c.payConfirm = v, () -> c.payConfirm = false));
				r.add(Rows.feature("Connect TikTok on start", "Starts the TikTok bridge when the game launches.", true,
						() -> c.tiktokAutoConnect, v -> c.tiktokAutoConnect = v, () -> c.tiktokAutoConnect = false));
				r.add(Rows.feature("Viewer chat commands", "!sky !swords !donuts !hearts !confetti !fireworks.", false,
						() -> c.viewerCommands, v -> c.viewerCommands = v, () -> c.viewerCommands = true));
				r.add(Rows.feature("Gift rain", "Hearts and swords fall when someone sends a gift.", false,
						() -> c.giftRain, v -> c.giftRain = v, () -> c.giftRain = true));
				r.add(Rows.feature("Profit graph", "Small bar graph of your profit over time.", false,
						() -> c.showGraph, v -> c.showGraph = v, () -> c.showGraph = true));
				r.add(Rows.feature("Top payers board", "Who paid you the most this session.", false,
						() -> c.showBoard, v -> c.showBoard = v, () -> c.showBoard = false));
				r.add(Rows.feature("Money chat log", "Keeps money messages in config/donuthud-chatlog.txt.", false,
						() -> c.captureChat, v -> c.captureChat = v, () -> c.captureChat = true));
				r.add(Rows.feature("Menu tint", "Colours the vanilla menus with your accent.", false,
						() -> c.tintMenus, v -> c.tintMenus = v, () -> c.tintMenus = true));
				break;
		}
		return r;
	}

	// ------------------------------------------------------------------ input

	private boolean inContent(int x, int y) {
		return Rows.hit(x, y, ctX, ctY, ctW, ctH);
	}

	private int rowY(int index) {
		int y = ctY - Math.round(scroll);
		for (int i = 0; i < index; i++) {
			y += rows.get(i).height();
		}
		return y;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		lastButton = event.button();
		eventClicks++;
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

	/** Reads the mouse position straight from Minecraft (GUI-scaled), not from the last frame. */
	private void readMouse() {
		Minecraft mc = Minecraft.getInstance();
		mx = (int) mc.mouseHandler.getScaledXPos(mc.getWindow());
		my = (int) mc.mouseHandler.getScaledYPos(mc.getWindow());
	}

	/** One left click at the current mouse position. */
	private void press() {
		readMouse();
		for (Row r : rows) {
			r.blur();
		}
		searchRow.blur();
		focus = null;

		if (Rows.hit(mx, my, px + pw - 20, py + 5, 14, 14)) {
			closeRequested = true;
			return;
		}
		Page[] pages = Page.values();
		int itemH = Math.max(12, Math.min(19, (ph - 30 - 22 - 16) / pages.length));
		for (int i = 0; i < pages.length; i++) {
			if (Rows.hit(mx, my, sbX, py + 30 + 22 + i * itemH, sbW, itemH)) {
				page = pages[i];
				search = "";
				scroll = 0;
				scrollTarget = 0;
				rebuild();
				return;
			}
		}
		if (Rows.hit(mx, my, sbX, py + 30, sbW, 16)) {
			searchRow.click(sbX, py + 30, sbW, mx, my);
			if (searchRow.focusable()) {
				focus = searchRow;
			}
			return;
		}
		if (inContent(mx, my)) {
			for (int i = 0; i < rows.size(); i++) {
				Row r = rows.get(i);
				int y = rowY(i);
				if (my >= y && my < y + r.height()) {
					r.click(ctX, y, ctW - 6, mx, my);
					if (r.focusable()) {
						focus = r;
					}
					if (r.draggable()) {
						dragIndex = i;
					}
					return;
				}
			}
		}
		return;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragIndex = -1;
		pressHandled = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragIndex >= 0 && dragIndex < rows.size()) {
			readMouse();
			rows.get(dragIndex).drag(ctX, rowY(dragIndex), ctW - 6, mx, my);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (inContent(mx, my)) {
			scrollTarget -= (float) (scrollY * 26);
			clampScroll();
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (focus != null) {
			focus.type(event.codepoint());
			return true;
		}
		return super.charTyped(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (focus != null) {
			if (key == InputConstants.KEY_BACKSPACE) {
				focus.backspace();
			} else if (key == InputConstants.KEY_RETURN) {
				Row f = focus;
				focus = null;
				f.enter();
				f.blur();
			} else if (key == InputConstants.KEY_ESCAPE) {
				focus.blur();
				focus = null;
			}
			return true;
		}
		if (key == KeyMappingHelper.getBoundKeyOf(DonutHudClient.menuKey).getValue()) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	// ------------------------------------------------------------------ drawing

	private static float ease(float t) {
		float u = 1f - Math.max(0f, Math.min(1f, t));
		return 1f - u * u * u;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		float e = ease((System.currentTimeMillis() - openedAt) / 300f);
		g.fillGradient(0, 0, this.width, this.height, Colors.alpha(0xFF000000, (int) (210 * e)), Colors.alpha(Theme.panel(), (int) (230 * e)));
		long now = System.currentTimeMillis();
		for (int i = 0; i < 46; i++) {
			int x = (int) ((i * 7919L + now / 45) % Math.max(1, this.width));
			int y = (int) (this.height - ((i * 104729L + now / 25) % Math.max(1, this.height)));
			g.fill(x, y, x + 1, y + 1, Colors.alpha(Theme.accent(), (int) (70 * e)));
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		mx = mouseX;
		my = mouseY;
		// Fallback in case Minecraft does not deliver click events to this screen: watch the button ourselves.
		mouseDown = Minecraft.getInstance().mouseHandler.isLeftPressed();
		if (mouseDown && !pressHandled) {
			pressHandled = true;
			pollClicks++;
			press();
		} else if (!mouseDown) {
			pressHandled = false;
			dragIndex = -1;
		} else if (dragIndex >= 0 && dragIndex < rows.size()) {
			readMouse();
			rows.get(dragIndex).drag(ctX, rowY(dragIndex), ctW - 6, mx, my);
		}
		mx = mouseX;
		my = mouseY;
		long now = System.currentTimeMillis();
		float t = (now - openedAt) / 520f;
		float wide = ease(t / 0.45f);
		float tall = ease((t - 0.25f) / 0.75f);
		int acc = Theme.accent();
		int cx = px + pw / 2;
		int cy = py + ph / 2;
		int halfW = (int) (pw / 2f * wide);
		int halfH = Math.max(1, (int) (ph / 2f * tall));

		g.enableScissor(cx - halfW, cy - halfH, cx + halfW, cy + halfH);
		g.fill(px, py, px + pw, py + ph, Colors.fade(Theme.bg(), 0.97f));
		g.fill(px, py, px + pw, py + 3, acc);
		g.outline(px, py, pw, ph, Colors.fade(acc, 0.85f));
		g.fill(px, py + 24, px + pw, py + 25, Colors.alpha(acc, 90));
		g.fill(px + 109, py + 28, px + 110, py + ph - 14, Colors.alpha(acc, 60));
		float shine = (now % 3000) / 3000f;
		g.fill(px + (int) (shine * pw) - 20, py + 3, px + (int) (shine * pw) + 20, py + 4, Colors.alpha(0xFFFFFFFF, 90));

		Sprite.COIN.draw(g, px + 7, py + 8, 1, 1f);
		g.text(this.font, "TheSpearMace's Donutmod", px + 18, py + 8, acc, true);
		String ed = "Ultimate Edition 2.0   build " + nl.donuthud.DonutHudMod.BUILD;
		g.text(this.font, ed, px + pw - 26 - this.font.width(ed), py + 8, Theme.GRAY, false);
		boolean overClose = Rows.hit(mouseX, mouseY, px + pw - 20, py + 5, 14, 14);
		g.fill(px + pw - 20, py + 5, px + pw - 6, py + 19, overClose ? Theme.RED : Colors.alpha(acc, 50));
		g.text(this.font, "x", px + pw - 16, py + 8, Theme.WHITE, true);

		// sidebar
		searchRow.render(g, this.font, sbX, py + 30, sbW, mouseX, mouseY, now);
		Page[] pages = Page.values();
		int itemH = Math.max(12, Math.min(19, (ph - 30 - 22 - 16) / pages.length));
		boolean searching = !search.isBlank();
		for (int i = 0; i < pages.length; i++) {
			int iy = py + 30 + 22 + i * itemH;
			boolean active = !searching && pages[i] == page;
			boolean hover = Rows.hit(mouseX, mouseY, sbX, iy, sbW, itemH);
			if (active) {
				g.fill(sbX, iy, sbX + sbW, iy + itemH - 1, Colors.alpha(acc, 70));
				g.fill(sbX, iy, sbX + 3, iy + itemH - 1, acc);
			} else if (hover) {
				g.fill(sbX, iy, sbX + sbW, iy + itemH - 1, Colors.alpha(acc, 28));
			}
			ICONS[i].draw(g, sbX + 6, iy + Math.max(0, (itemH - 1 - ICONS[i].height()) / 2), 1, active ? 1f : 0.75f);
			g.text(this.font, pages[i].label, sbX + 18, iy + (itemH - 1 - 8) / 2, active ? Theme.WHITE : Theme.GRAY, active);
		}

		// content (smooth scroll)
		scroll += (scrollTarget - scroll) * 0.35f;
		if (Math.abs(scrollTarget - scroll) < 0.3f) {
			scroll = scrollTarget;
		}
		g.enableScissor(ctX, ctY, ctX + ctW, ctY + ctH);
		int y = ctY - Math.round(scroll);
		for (Row r : rows) {
			if (y + r.height() > ctY && y < ctY + ctH) {
				r.render(g, this.font, ctX, y, ctW - 6, mouseX, mouseY, now);
			}
			y += r.height();
		}
		g.disableScissor();
		int total = totalHeight();
		if (total > ctH) {
			int barH = Math.max(14, ctH * ctH / total);
			int barY = ctY + (int) ((ctH - barH) * (scroll / (float) (total - ctH)));
			g.fill(ctX + ctW - 3, ctY, ctX + ctW - 1, ctY + ctH, Colors.alpha(acc, 30));
			g.fill(ctX + ctW - 3, barY, ctX + ctW - 1, barY + barH, acc);
		}
		g.text(this.font, "Esc or the menu key: close   |   mouse wheel: scroll", px + 8, py + ph - 11, 0xFF707070, false);
		String dbg = "mouse " + mouseX + "," + mouseY + " down=" + mouseDown + " ev=" + eventClicks + " poll=" + pollClicks
				+ " btn=" + (lastButton == -99 ? "-" : String.valueOf(lastButton)) + "/" + InputConstants.MOUSE_BUTTON_LEFT;
		g.text(this.font, dbg, px + pw - 8 - this.font.width(dbg), py + ph - 11, 0xFF707070, false);
		g.disableScissor();
		if (closeRequested) {
			closeRequested = false;
			this.onClose();
		}
	}
}
