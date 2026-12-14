package nl.donuthud.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import net.fabricmc.loader.api.FabricLoader;

import nl.donuthud.DonutHudMod;

/**
 * Starts / stops the TikTok LIVE bridge (a small Node.js script using the unofficial tiktok-live-connector
 * library) and reports its REAL state. "Connected" is only shown after the script itself says it connected.
 * Needs Node.js on this computer. Never runs on the render thread.
 */
public final class TikTokManager {
	private TikTokManager() {
	}

	public enum State { DISCONNECTED, STARTING, INSTALLING, CONNECTING, CONNECTED, ERROR }

	private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_.]{2,24}");

	private static volatile State state = State.DISCONNECTED;
	private static volatile String message = "Not connected";
	private static volatile long connectedAt = 0;
	private static Process process;
	private static Thread worker;
	private static volatile boolean wanted = false;
	private static int retries = 0;

	public static State state() {
		return state;
	}

	public static String message() {
		return message;
	}

	public static long connectedSince() {
		return state == State.CONNECTED ? connectedAt : 0;
	}

	public static boolean isValidName(String name) {
		return name != null && USERNAME.matcher(name.replaceFirst("^@", "")).matches();
	}

	private static void set(State s, String m) {
		state = s;
		message = m;
	}

	private static Path dir() {
		return FabricLoader.getInstance().getConfigDir().resolve("donuthud-bridge");
	}

	private static boolean windows() {
		return System.getProperty("os.name", "").toLowerCase().contains("win");
	}

	public static synchronized void connect(String rawName) {
		String name = rawName == null ? "" : rawName.trim().replaceFirst("^@", "");
		if (!isValidName(name)) {
			set(State.ERROR, "Enter a valid TikTok username (letters, numbers, _ and .)");
			return;
		}
		stopProcess();
		Config.I.tiktokUser = name;
		Config.save();
		TikTokBridge.start();
		wanted = true;
		retries = 0;
		set(State.STARTING, "Starting...");
		worker = new Thread(() -> run(name), "DonutHUD-TikTok");
		worker.setDaemon(true);
		worker.start();
	}

	public static synchronized void disconnect() {
		wanted = false;
		stopProcess();
		set(State.DISCONNECTED, "Not connected");
	}

	private static synchronized void stopProcess() {
		Process p = process;
		process = null;
		if (p != null) {
			p.destroy();
			try {
				if (!p.waitFor(2, TimeUnit.SECONDS)) {
					p.destroyForcibly();
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
	}

	private static void extract(String name, Path target) throws IOException {
		try (InputStream in = TikTokManager.class.getResourceAsStream("/tiktok-bridge/" + name)) {
			if (in == null) {
				throw new IOException("missing resource " + name);
			}
			Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private static String lastLines(List<String> lines) {
		int from = Math.max(0, lines.size() - 3);
		return String.join(" | ", lines.subList(from, lines.size()));
	}

	private static void run(String name) {
		try {
			Path d = dir();
			Files.createDirectories(d);
			extract("bridge.mjs", d.resolve("bridge.mjs"));
			extract("package.json", d.resolve("package.json"));

			// 1. Node.js present?
			try {
				Process v = new ProcessBuilder("node", "--version").redirectErrorStream(true).start();
				v.getInputStream().readAllBytes();
				if (v.waitFor() != 0) {
					throw new IOException("node failed");
				}
			} catch (IOException e) {
				set(State.ERROR, "Node.js not found. Install Node.js LTS from nodejs.org, then restart Minecraft.");
				return;
			}

			// 2. library installed?
			if (!Files.exists(d.resolve("node_modules").resolve("tiktok-live-connector"))) {
				set(State.INSTALLING, "Installing TikTok library (first time, ~1 minute)...");
				List<String> out = new ArrayList<>();
				Process npm = new ProcessBuilder(windows() ? "npm.cmd" : "npm", "install", "--no-audit", "--no-fund")
						.directory(d.toFile()).redirectErrorStream(true).start();
				try (BufferedReader r = new BufferedReader(new InputStreamReader(npm.getInputStream(), StandardCharsets.UTF_8))) {
					String line;
					while ((line = r.readLine()) != null) {
						out.add(line);
					}
				}
				if (!npm.waitFor(5, TimeUnit.MINUTES) || npm.exitValue() != 0) {
					set(State.ERROR, "npm install failed: " + lastLines(out));
					return;
				}
			}
			if (!wanted) {
				return;
			}

			// 3. run the bridge and read its status lines
			set(State.CONNECTING, "Connecting to @" + name + "...");
			Process p = new ProcessBuilder("node", "bridge.mjs", name, String.valueOf(Config.I.bridgePort))
					.directory(d.toFile()).redirectErrorStream(true).start();
			synchronized (TikTokManager.class) {
				process = p;
			}
			try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
				String line;
				while ((line = r.readLine()) != null) {
					handleLine(line, name);
				}
			}
			int code = p.waitFor();
			if (wanted) {
				onStopped(name, code);
			}
		} catch (Exception e) {
			DonutHudMod.LOGGER.warn("TikTok bridge error", e);
			set(State.ERROR, "Bridge error: " + e.getMessage());
		}
	}

	private static void handleLine(String line, String name) {
		if (!line.startsWith("DONUTHUD:")) {
			return;
		}
		String rest = line.substring(9);
		int sp = rest.indexOf(' ');
		String kind = sp < 0 ? rest : rest.substring(0, sp);
		String text = sp < 0 ? "" : rest.substring(sp + 1);
		switch (kind) {
			case "CONNECTED":
				connectedAt = System.currentTimeMillis();
				retries = 0;
				set(State.CONNECTED, "Connected to @" + name);
				break;
			case "CONNECTING":
				set(State.CONNECTING, "Connecting to @" + name + "...");
				break;
			case "RETRY":
				set(State.CONNECTING, text);
				break;
			case "ERROR":
				set(State.ERROR, text);
				break;
			default:
				break;
		}
	}

	private static void onStopped(String name, int code) {
		if (Config.I.autoReconnect && wanted && retries < 5) {
			retries++;
			set(State.CONNECTING, "Bridge stopped (code " + code + "), reconnecting " + retries + "/5...");
			try {
				Thread.sleep(8000);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			}
			if (wanted) {
				run(name);
			}
		} else {
			set(State.ERROR, "Bridge stopped (exit code " + code + ")");
		}
	}

	public static void shutdown() {
		wanted = false;
		stopProcess();
	}
}
