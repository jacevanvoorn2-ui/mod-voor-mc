package nl.donuthud.client;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;

import nl.donuthud.DonutHudMod;

/**
 * A tiny HTTP receiver on 127.0.0.1 (this computer only). The small Node script in tiktok-bridge/
 * reads your TikTok LIVE chat and POSTs each comment here as {"user":"..","comment":".."}.
 * Plain sockets are used on purpose so it works with Minecraft's trimmed-down Java runtime.
 */
public final class TikTokBridge {
	private TikTokBridge() {
	}

	private static volatile ServerSocket server;
	private static volatile String status = "offline";

	public static String status() {
		return status;
	}

	public static synchronized void restart() {
		stop();
		start();
	}

	public static synchronized void stop() {
		ServerSocket s = server;
		server = null;
		if (s != null) {
			try {
				s.close();
			} catch (IOException ignored) {
				// closing anyway
			}
		}
		status = "offline";
	}

	public static synchronized void start() {
		if (!Config.I.bridgeEnabled || server != null) {
			return;
		}
		int port = Config.I.bridgePort;
		try {
			ServerSocket s = new ServerSocket(port, 8, InetAddress.getLoopbackAddress());
			server = s;
			status = "listening on 127.0.0.1:" + port;
			Thread t = new Thread(() -> loop(s), "DonutHUD-Bridge");
			t.setDaemon(true);
			t.start();
		} catch (IOException e) {
			status = "error: " + e.getMessage();
			DonutHudMod.LOGGER.warn("TikTok bridge could not start on port {}", port, e);
		}
	}

	private static void loop(ServerSocket s) {
		while (!s.isClosed()) {
			try (Socket c = s.accept()) {
				c.setSoTimeout(2000);
				handle(c);
			} catch (IOException e) {
				if (s.isClosed()) {
					break;
				}
			}
		}
	}

	private static String readLine(InputStream in) throws IOException {
		ByteArrayOutputStream buf = new ByteArrayOutputStream();
		int b;
		while ((b = in.read()) != -1) {
			if (b == '\n') {
				break;
			}
			if (b != '\r') {
				buf.write(b);
			}
			if (buf.size() > 8192) {
				throw new IOException("line too long");
			}
		}
		return buf.toString(StandardCharsets.ISO_8859_1);
	}

	private static void respond(OutputStream out, int code, String text) throws IOException {
		byte[] body = text.getBytes(StandardCharsets.UTF_8);
		String head = "HTTP/1.1 " + code + " " + (code == 200 ? "OK" : "Error") + "\r\nContent-Type: text/plain\r\nContent-Length: "
				+ body.length + "\r\nConnection: close\r\n\r\n";
		out.write(head.getBytes(StandardCharsets.ISO_8859_1));
		out.write(body);
		out.flush();
	}

	private static void handle(Socket c) throws IOException {
		InputStream in = c.getInputStream();
		OutputStream out = c.getOutputStream();
		String request = readLine(in);
		int contentLength = 0;
		boolean hasMarker = false;
		String line;
		while (!(line = readLine(in)).isEmpty()) {
			String lower = line.toLowerCase();
			if (lower.startsWith("content-length:")) {
				try {
					contentLength = Integer.parseInt(line.substring(15).trim());
				} catch (NumberFormatException ignored) {
					contentLength = 0;
				}
			} else if (lower.startsWith("x-donuthud:")) {
				hasMarker = true;
			}
		}
		if (request.startsWith("GET")) {
			respond(out, 200, "DonutHUD bridge ok");
			return;
		}
		// A browser page cannot add this custom header without a preflight, which we never answer.
		if (!request.startsWith("POST") || !hasMarker || contentLength <= 0 || contentLength > 8192) {
			respond(out, 400, "bad request");
			return;
		}
		byte[] body = in.readNBytes(contentLength);
		try {
			JsonObject o = JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
			String type = o.has("type") ? o.get("type").getAsString() : "chat";
			String user = o.has("user") ? clean(o.get("user").getAsString(), 32) : "";
			int count = o.has("count") ? Math.max(0, Math.min(1_000_000, o.get("count").getAsInt())) : 1;
			Minecraft mc = Minecraft.getInstance();
			switch (type) {
				case "chat":
					String comment = o.has("comment") ? clean(o.get("comment").getAsString(), 200) : "";
					if (!user.isEmpty() && !comment.isEmpty()) {
						mc.execute(() -> TikTokEvents.chat(user, comment));
					}
					break;
				case "gift":
					String gift = o.has("gift") ? clean(o.get("gift").getAsString(), 40) : "a gift";
					mc.execute(() -> TikTokEvents.gift(user, gift, count));
					break;
				case "follow":
					mc.execute(() -> TikTokEvents.follow(user));
					break;
				case "share":
					mc.execute(() -> TikTokEvents.share(user));
					break;
				case "like":
					mc.execute(() -> TikTokEvents.like(count));
					break;
				case "viewers":
					mc.execute(() -> TikTokEvents.viewers(count));
					break;
				default:
					break;
			}
			respond(out, 200, "ok");
		} catch (Exception e) {
			respond(out, 400, "bad json");
		}
	}

	private static String clean(String s, int max) {
		String t = s.replaceAll("[\\p{Cntrl}§]", "").trim();
		return t.length() > max ? t.substring(0, max) : t;
	}
}
