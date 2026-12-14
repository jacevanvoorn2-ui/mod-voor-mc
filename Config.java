package nl.donuthud.client;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import nl.donuthud.DonutHudMod;

/** All settings. Saved as config/donuthud.json - you can edit the regexes and the wheel prizes there. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	public static Config I = new Config();

	public int configVersion = 0;

	// ---- profit HUD
	public boolean hudEnabled = true;
	public boolean showFeed = true;
	public boolean showGraph = true;
	public boolean showBoard = false;
	public boolean showRecent = true;
	public boolean showRate = true;
	public boolean compactHud = false;
	public int hudOpacity = 82;
	public double goal = 0;
	public double milestone = 0;
	public double lifetimeProfit = 0;

	// ---- panel positions: fraction (0..1) of the free screen space, so they scale with the window
	public float profitX = 0f;
	public float profitY = 0f;
	public float graphX = 0f;
	public float graphY = 0.58f;
	public float boardX = 0f;
	public float boardY = 0.84f;
	public float gameX = 1f;
	public float gameY = 0.62f;
	public float feedX = 1f;
	public float feedY = 0f;

	// ---- alerts and sky
	public boolean alertsEnabled = true;
	public boolean soundOn = true;
	public int alertSeconds = 4;
	public double bigPayment = 1_000_000;
	public boolean tiktokAlerts = true;
	public boolean giftRain = true;
	public int skyPreset = 0;
	public int skyIntensity = 60;
	public boolean skyCycle = false;
	public int skyCycleSeconds = 45;

	// ---- theme
	public int themeIndex = 0; // 6 = custom
	public int customR = 255;
	public int customG = 111;
	public int customB = 181;
	public boolean tintMenus = true;

	// ---- TikTok bridge and games
	public boolean bridgeEnabled = true;
	public int bridgePort = 8765;
	public String raceKeyword = "!race";
	public String raffleKeyword = "!raffle";
	public String wheelKeyword = "!spin";
	public String slotsKeyword = "!slots";
	public String headsKeyword = "!heads";
	public String tailsKeyword = "!tails";
	public boolean viewerCommands = true;
	public int viewerCooldown = 20;
	public String pollQuestion = "Which one?";
	public List<String> pollOptions = new ArrayList<>(Arrays.asList("Option A", "Option B", "Option C"));
	public boolean autoOpenLobby = true;
	public boolean autoStart = true;
	public int lobbySeconds = 30;
	public boolean wheelUsesViewers = false;
	public List<String> wheelPrizes = new ArrayList<>(Arrays.asList(
			"$1K", "$10K", "$100K", "JACKPOT", "Try again", "x2", "Nothing", "$50K"));

	// ---- chat patterns (Java regex, matched against the plain chat text, must contain group "amt";
	// group "name" is optional). These are best guesses for DonutSMP - edit them in the json if needed.
	public String receivedRegex = "(?i)^(?:\\[[^\\]]*\\]|[^\\w\\s.]|\\s)*(?<name>[.\\w]{3,20}) (?:has )?paid you \\$?\\s?(?<amt>[\\d.,]+\\s?[kmbt]?)";
	public String receivedAltRegex = "(?i)^(?:\\[[^\\]]*\\]|[^\\w\\s.]|\\s)*you were paid \\$?\\s?(?<amt>[\\d.,]+\\s?[kmbt]?) by (?<name>[.\\w]{3,20})";
	public String sentRegex = "(?i)^(?:\\[[^\\]]*\\]|[^\\w\\s.]|\\s)*you (?:have )?paid (?<name>[.\\w]{3,20}) \\$?\\s?(?<amt>[\\d.,]+\\s?[kmbt]?)";
	public String soldRegex = "(?i)^(?:\\[[^\\]]*\\]|[^\\w\\s.]|\\s)*you sold .*? for \\$?\\s?(?<amt>[\\d.,]+\\s?[kmbt]?)";
	public String boughtRegex = "(?i)^(?:\\[[^\\]]*\\]|[^\\w\\s.]|\\s)*you (?:bought|purchased) .*? for \\$?\\s?(?<amt>[\\d.,]+\\s?[kmbt]?)";
	/** A line that is only an amount (how some servers print a sale): "$1.2K" or "+$ 3M". */
	public String soldBareRegex = "(?i)^\\+?\\s*\\$\\s?(?<amt>[\\d.,]+\\s?[kmbt]?)\\s*$";
	public boolean countSales = true;
	public boolean salesFromActionBar = false;

	// ---- TikTok LIVE
	public String tiktokUser = "";
	public boolean tiktokAutoConnect = false;
	public boolean autoReconnect = true;
	public String joinKeyword = "!join";
	public int giveawayWinners = 1;
	public double followGoal = 0;
	public boolean captureChat = true;

	// ---- Pay Confirm (client side only: it asks you before YOUR /pay command is sent)
	public boolean payConfirm = false;
	public double payConfirmMin = 0;
	public int payDoubleBlockSeconds = 8;
	public boolean payConfirmSound = true;

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("donuthud.json");
	}

	public static void load() {
		Path p = path();
		if (Files.exists(p)) {
			try (Reader r = Files.newBufferedReader(p)) {
				Config c = GSON.fromJson(r, Config.class);
				if (c != null) {
					I = c;
				}
			} catch (Exception e) {
				DonutHudMod.LOGGER.warn("Could not read donuthud.json, using defaults", e);
			}
		}
		I.sanitize();
		save();
	}

	public static void save() {
		try (Writer w = Files.newBufferedWriter(path())) {
			GSON.toJson(I, w);
		} catch (Exception e) {
			DonutHudMod.LOGGER.warn("Could not save donuthud.json", e);
		}
	}

	private static float clamp01(float v) {
		return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v));
	}

	private static Path sideDir(String name) {
		Path d = FabricLoader.getInstance().getConfigDir().resolve(name);
		try {
			Files.createDirectories(d);
		} catch (Exception ignored) {
			// handled when writing
		}
		return d;
	}

	/** Saves the current settings as profile 1..3. */
	public static boolean saveProfile(int n) {
		try (Writer w = Files.newBufferedWriter(sideDir("donuthud-profiles").resolve("profile" + n + ".json"))) {
			GSON.toJson(I, w);
			return true;
		} catch (Exception e) {
			DonutHudMod.LOGGER.warn("Could not save profile {}", n, e);
			return false;
		}
	}

	/** Loads profile 1..3; returns false if it does not exist or is unreadable. */
	public static boolean loadProfile(int n) {
		Path p = sideDir("donuthud-profiles").resolve("profile" + n + ".json");
		if (!Files.exists(p)) {
			return false;
		}
		try (Reader r = Files.newBufferedReader(p)) {
			Config c = GSON.fromJson(r, Config.class);
			if (c == null) {
				return false;
			}
			String user = I.tiktokUser;
			I = c;
			I.sanitize();
			if (I.tiktokUser.isEmpty()) {
				I.tiktokUser = user;
			}
			ChatParser.compile();
			save();
			return true;
		} catch (Exception e) {
			DonutHudMod.LOGGER.warn("Could not load profile {}", n, e);
			return false;
		}
	}

	/** Copies the config to config/donuthud-backups/ (keeps the newest 10). */
	public static boolean backup() {
		try {
			Path dir = sideDir("donuthud-backups");
			String stamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
			try (Writer w = Files.newBufferedWriter(dir.resolve("config-" + stamp + ".json"))) {
				GSON.toJson(I, w);
			}
			try (java.util.stream.Stream<Path> files = Files.list(dir)) {
				List<Path> all = new ArrayList<>(files.sorted().toList());
				while (all.size() > 10) {
					Files.deleteIfExists(all.remove(0));
				}
			}
			return true;
		} catch (Exception e) {
			DonutHudMod.LOGGER.warn("Backup failed", e);
			return false;
		}
	}

	/** Back to factory settings (keeps your TikTok username and lifetime profit). */
	public static void resetAll() {
		Config fresh = new Config();
		fresh.tiktokUser = I.tiktokUser;
		fresh.lifetimeProfit = I.lifetimeProfit;
		I = fresh;
		I.sanitize();
		ChatParser.compile();
		save();
	}

	/** Puts every panel back on its default spot. */
	public void resetLayout() {
		Config d = new Config();
		profitX = d.profitX;
		profitY = d.profitY;
		graphX = d.graphX;
		graphY = d.graphY;
		boardX = d.boardX;
		boardY = d.boardY;
		gameX = d.gameX;
		gameY = d.gameY;
		feedX = d.feedX;
		feedY = d.feedY;
	}

	private void sanitize() {
		if (configVersion < 3) {
			Config d = new Config();
			receivedRegex = d.receivedRegex;
			receivedAltRegex = d.receivedAltRegex;
			sentRegex = d.sentRegex;
			soldRegex = d.soldRegex;
			boughtRegex = d.boughtRegex;
			soldBareRegex = d.soldBareRegex;
			configVersion = 3;
		}
		if (tiktokUser == null) {
			tiktokUser = "";
		}
		if (joinKeyword == null || joinKeyword.isBlank()) {
			joinKeyword = "!join";
		}
		giveawayWinners = Math.max(1, Math.min(5, giveawayWinners));
		payDoubleBlockSeconds = Math.max(0, Math.min(60, payDoubleBlockSeconds));

		hudOpacity = Math.max(20, Math.min(100, hudOpacity));
		alertSeconds = Math.max(2, Math.min(12, alertSeconds));
		skyCycleSeconds = Math.max(10, Math.min(300, skyCycleSeconds));
		viewerCooldown = Math.max(0, Math.min(600, viewerCooldown));
		profitX = clamp01(profitX);
		profitY = clamp01(profitY);
		graphX = clamp01(graphX);
		graphY = clamp01(graphY);
		boardX = clamp01(boardX);
		boardY = clamp01(boardY);
		gameX = clamp01(gameX);
		gameY = clamp01(gameY);
		feedX = clamp01(feedX);
		feedY = clamp01(feedY);
		if (pollOptions == null || pollOptions.size() < 2) {
			pollOptions = new ArrayList<>(Arrays.asList("Option A", "Option B", "Option C"));
		}
		if (pollOptions.size() > 5) {
			pollOptions = new ArrayList<>(pollOptions.subList(0, 5));
		}
		if (slotsKeyword == null || slotsKeyword.isBlank()) {
			slotsKeyword = "!slots";
		}
		if (headsKeyword == null || headsKeyword.isBlank()) {
			headsKeyword = "!heads";
		}
		if (tailsKeyword == null || tailsKeyword.isBlank()) {
			tailsKeyword = "!tails";
		}
		if (pollQuestion == null || pollQuestion.isBlank()) {
			pollQuestion = "Which one?";
		}
		skyPreset = Math.max(0, Math.min(SkyFx.NAMES.length - 1, skyPreset));
		skyIntensity = Math.max(0, Math.min(100, skyIntensity));
		themeIndex = Math.max(0, Math.min(Theme.NAMES.length - 1, themeIndex));
		bridgePort = Math.max(1024, Math.min(65535, bridgePort));
		lobbySeconds = Math.max(5, Math.min(600, lobbySeconds));
		if (wheelPrizes == null || wheelPrizes.size() < 2) {
			wheelPrizes = new ArrayList<>(Arrays.asList("$1K", "$10K", "$100K", "JACKPOT", "Try again", "x2"));
		}
		if (raceKeyword == null || raceKeyword.isBlank()) {
			raceKeyword = "!race";
		}
		if (raffleKeyword == null || raffleKeyword.isBlank()) {
			raffleKeyword = "!raffle";
		}
		if (wheelKeyword == null || wheelKeyword.isBlank()) {
			wheelKeyword = "!spin";
		}
	}
}
