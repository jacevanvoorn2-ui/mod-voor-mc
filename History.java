package nl.donuthud.client;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import nl.donuthud.DonutHudMod;

/** Remembers finished sessions in config/donuthud-history.json (shown on the Stats page). */
public final class History {
	private History() {
	}

	public static final class Session {
		public String date = "";
		public long durationMs;
		public double earned;
		public double spent;
		public double profit;
		public int payments;
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("donuthud-history.json");
	}

	public static List<Session> load() {
		Path p = path();
		if (Files.exists(p)) {
			try (Reader r = Files.newBufferedReader(p)) {
				Session[] arr = GSON.fromJson(r, Session[].class);
				if (arr != null) {
					List<Session> list = new ArrayList<>(List.of(arr));
					list.removeIf(s -> s == null);
					return list;
				}
			} catch (Exception e) {
				DonutHudMod.LOGGER.warn("Could not read history", e);
			}
		}
		return new ArrayList<>();
	}

	/** Saves the running session (if anything happened in it). */
	public static void saveCurrent() {
		if (ProfitTracker.count == 0) {
			return;
		}
		Session s = new Session();
		s.date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
		s.durationMs = System.currentTimeMillis() - ProfitTracker.startMs;
		s.earned = ProfitTracker.earned();
		s.spent = ProfitTracker.spent();
		s.profit = ProfitTracker.profit();
		s.payments = ProfitTracker.count;
		List<Session> all = load();
		all.add(s);
		while (all.size() > 30) {
			all.remove(0);
		}
		try (Writer w = Files.newBufferedWriter(path())) {
			GSON.toJson(all, w);
		} catch (Exception e) {
			DonutHudMod.LOGGER.warn("Could not save history", e);
		}
	}

	public static final class Giveaway {
		public String date = "";
		public List<String> winners = new ArrayList<>();
		public int participants;
	}

	private static Path giveawayPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("donuthud-giveaways.json");
	}

	public static List<Giveaway> loadGiveaways() {
		Path p = giveawayPath();
		if (Files.exists(p)) {
			try (Reader r = Files.newBufferedReader(p)) {
				Giveaway[] arr = GSON.fromJson(r, Giveaway[].class);
				if (arr != null) {
					List<Giveaway> list = new ArrayList<>(List.of(arr));
					list.removeIf(x -> x == null);
					return list;
				}
			} catch (Exception e) {
				DonutHudMod.LOGGER.warn("Could not read giveaway history", e);
			}
		}
		return new ArrayList<>();
	}

	public static void saveGiveaway(List<String> winners, int participants) {
		Giveaway g = new Giveaway();
		g.date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
		g.winners = new ArrayList<>(winners);
		g.participants = participants;
		List<Giveaway> all = loadGiveaways();
		all.add(g);
		while (all.size() > 50) {
			all.remove(0);
		}
		try (Writer w = Files.newBufferedWriter(giveawayPath())) {
			GSON.toJson(all, w);
		} catch (Exception e) {
			DonutHudMod.LOGGER.warn("Could not save giveaway history", e);
		}
	}
}
