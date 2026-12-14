package nl.donuthud.client;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import nl.donuthud.client.game.GameManager;

/** /dhud ... (client side only, never sent to the server). */
public final class Commands {
	private Commands() {
	}

	private static int say(CommandContext<FabricClientCommandSource> c, String msg) {
		c.getSource().sendFeedback(Component.literal("[Donutmod] " + msg));
		return Command.SINGLE_SUCCESS;
	}

	private static com.mojang.brigadier.builder.LiteralArgumentBuilder<FabricClientCommandSource> game(String name, GameManager.Type type) {
		return ClientCommands.literal(name).executes(c -> {
			GameManager.openLobby(type);
			return say(c, type.label + " lobby open.");
		});
	}

	private static String setKeyword(String which, String word) {
		Config c = Config.I;
		switch (which) {
			case "join":
				c.joinKeyword = word;
				return "Join word is now " + word;
			case "wheel":
				c.wheelKeyword = word;
				return "Wheel word is now " + word;
			case "race":
				c.raceKeyword = word;
				return "Race word is now " + word;
			case "raffle":
				c.raffleKeyword = word;
				return "Raffle word is now " + word;
			case "heads":
				c.headsKeyword = word;
				return "Heads word is now " + word;
			case "tails":
				c.tailsKeyword = word;
				return "Tails word is now " + word;
			default:
				return "Unknown game. Use join, wheel, race, raffle, heads or tails.";
		}
	}


	private static final String[] TOGGLES = {"hud", "graph", "board", "feed", "recent", "rate", "compact", "alerts", "sound", "tiktokalerts",
			"giftrain", "viewercommands", "payconfirm", "autostart", "autoopen", "skycycle", "tint", "reconnect", "autoconnect", "chatlog"};

	/** Flips a setting by name. Returns a message for the player. */
	private static String toggle(String name, Boolean value) {
		Config c = Config.I;
		boolean cur;
		switch (name) {
			case "hud": cur = c.hudEnabled; break;
			case "graph": cur = c.showGraph; break;
			case "board": cur = c.showBoard; break;
			case "feed": cur = c.showFeed; break;
			case "recent": cur = c.showRecent; break;
			case "rate": cur = c.showRate; break;
			case "compact": cur = c.compactHud; break;
			case "alerts": cur = c.alertsEnabled; break;
			case "sound": cur = c.soundOn; break;
			case "tiktokalerts": cur = c.tiktokAlerts; break;
			case "giftrain": cur = c.giftRain; break;
			case "viewercommands": cur = c.viewerCommands; break;
			case "payconfirm": cur = c.payConfirm; break;
			case "autostart": cur = c.autoStart; break;
			case "autoopen": cur = c.autoOpenLobby; break;
			case "skycycle": cur = c.skyCycle; break;
			case "tint": cur = c.tintMenus; break;
			case "reconnect": cur = c.autoReconnect; break;
			case "autoconnect": cur = c.tiktokAutoConnect; break;
			case "chatlog": cur = c.captureChat; break;
			default: return "Unknown setting. Options: " + String.join(", ", TOGGLES);
		}
		boolean next = value == null ? !cur : value;
		switch (name) {
			case "hud": c.hudEnabled = next; break;
			case "graph": c.showGraph = next; break;
			case "board": c.showBoard = next; break;
			case "feed": c.showFeed = next; break;
			case "recent": c.showRecent = next; break;
			case "rate": c.showRate = next; break;
			case "compact": c.compactHud = next; break;
			case "alerts": c.alertsEnabled = next; break;
			case "sound": c.soundOn = next; break;
			case "tiktokalerts": c.tiktokAlerts = next; break;
			case "giftrain": c.giftRain = next; break;
			case "viewercommands": c.viewerCommands = next; break;
			case "payconfirm": c.payConfirm = next; break;
			case "autostart": c.autoStart = next; break;
			case "autoopen": c.autoOpenLobby = next; break;
			case "skycycle": c.skyCycle = next; break;
			case "tint": c.tintMenus = next; break;
			case "reconnect": c.autoReconnect = next; break;
			case "autoconnect": c.tiktokAutoConnect = next; break;
			default: c.captureChat = next; break;
		}
		Config.save();
		return name + " is now " + (next ? "ON" : "OFF");
	}

	private static String listSkies() {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < SkyFx.NAMES.length; i++) {
			sb.append(i).append("=").append(SkyFx.NAMES[i]).append(i + 1 < SkyFx.NAMES.length ? ", " : "");
		}
		return sb.toString();
	}

	private static String listThemes() {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < Theme.NAMES.length; i++) {
			sb.append(i).append("=").append(Theme.NAMES[i]).append(i + 1 < Theme.NAMES.length ? ", " : "");
		}
		return sb.toString();
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> d) {
		d.register(ClientCommands.literal("dhud")
				.executes(c -> {
					DonutHudClient.openMenuLater();
					return Command.SINGLE_SUCCESS;
				})
				.then(ClientCommands.literal("menu").executes(c -> {
					DonutHudClient.openMenuLater();
					return Command.SINGLE_SUCCESS;
				}))
				.then(ClientCommands.literal("test").executes(c -> {
					ProfitTracker.record(Kind.RECEIVED, 12_500, "TestUser");
					return say(c, "Simulated a $12.5K payment.");
				}))
				.then(ClientCommands.literal("bigtest").executes(c -> {
					ProfitTracker.record(Kind.RECEIVED, Math.max(Config.I.bigPayment, 2_000_000), "BigSpender");
					return say(c, "Simulated a big payment (sword rain).");
				}))
				.then(ClientCommands.literal("reset").executes(c -> {
					ProfitTracker.reset();
					return say(c, "Session reset.");
				}))
				.then(ClientCommands.literal("add").then(ClientCommands.argument("amount", DoubleArgumentType.doubleArg(0))
						.executes(c -> {
							ProfitTracker.record(Kind.SOLD, DoubleArgumentType.getDouble(c, "amount"), "manual");
							return say(c, "Added to profit.");
						})))
				.then(ClientCommands.literal("sub").then(ClientCommands.argument("amount", DoubleArgumentType.doubleArg(0))
						.executes(c -> {
							ProfitTracker.record(Kind.BOUGHT, DoubleArgumentType.getDouble(c, "amount"), "manual");
							return say(c, "Subtracted from profit.");
						})))
				.then(ClientCommands.literal("line").then(ClientCommands.argument("text", StringArgumentType.greedyString())
						.executes(c -> say(c, ChatParser.explain(StringArgumentType.getString(c, "text"))))))
				.then(ClientCommands.literal("chatlog").executes(c -> {
					java.util.List<ChatParser.Seen> seen = ChatParser.seen(8);
					if (seen.isEmpty()) {
						return say(c, "No money messages seen yet.");
					}
					for (ChatParser.Seen s : seen) {
						say(c, (s.matched() ? "[OK] " : "[??] ") + s.text());
					}
					return Command.SINGLE_SUCCESS;
				}))
				.then(ClientCommands.literal("confirm").executes(c -> {
					PayConfirm.confirm();
					return Command.SINGLE_SUCCESS;
				}))
				.then(ClientCommands.literal("cancel").executes(c -> {
					PayConfirm.cancel();
					return Command.SINGLE_SUCCESS;
				}))
				.then(ClientCommands.literal("toggle")
						.executes(c -> say(c, "Usage: /dhud toggle <name> [on|off]. Names: " + String.join(", ", TOGGLES)))
						.then(ClientCommands.argument("name", StringArgumentType.word())
								.executes(c -> say(c, toggle(StringArgumentType.getString(c, "name"), null)))
								.then(ClientCommands.literal("on").executes(c -> say(c, toggle(StringArgumentType.getString(c, "name"), true))))
								.then(ClientCommands.literal("off").executes(c -> say(c, toggle(StringArgumentType.getString(c, "name"), false))))))
				.then(ClientCommands.literal("sky")
						.executes(c -> say(c, "Usage: /dhud sky <number>. " + listSkies()))
						.then(ClientCommands.argument("number", DoubleArgumentType.doubleArg(0, SkyFx.NAMES.length - 1))
								.executes(c -> {
									Config.I.skyPreset = (int) DoubleArgumentType.getDouble(c, "number");
									Config.save();
									return say(c, "Sky: " + SkyFx.NAMES[Config.I.skyPreset]);
								})))
				.then(ClientCommands.literal("theme")
						.executes(c -> say(c, "Usage: /dhud theme <number>. " + listThemes()))
						.then(ClientCommands.argument("number", DoubleArgumentType.doubleArg(0, Theme.NAMES.length - 1))
								.executes(c -> {
									Config.I.themeIndex = (int) DoubleArgumentType.getDouble(c, "number");
									Config.save();
									return say(c, "Theme: " + Theme.NAMES[Config.I.themeIndex]);
								})))
				.then(ClientCommands.literal("goal").then(ClientCommands.argument("amount", DoubleArgumentType.doubleArg(0))
						.executes(c -> {
							Config.I.goal = DoubleArgumentType.getDouble(c, "amount");
							Config.save();
							return say(c, Config.I.goal <= 0 ? "Goal off." : "Profit goal: $" + Money.format(Config.I.goal));
						})))
				.then(ClientCommands.literal("tiktok")
						.then(ClientCommands.literal("connect").then(ClientCommands.argument("user", StringArgumentType.word())
								.executes(c -> {
									TikTokManager.connect(StringArgumentType.getString(c, "user"));
									return say(c, "Connecting... watch the status in the menu (TikTok LIVE).");
								})))
						.then(ClientCommands.literal("disconnect").executes(c -> {
							TikTokManager.disconnect();
							return say(c, "Disconnected.");
						}))
						.then(ClientCommands.literal("status").executes(c -> say(c, TikTokManager.message()))))
				.then(ClientCommands.literal("keyword")
						.then(ClientCommands.argument("game", StringArgumentType.word())
								.then(ClientCommands.argument("word", StringArgumentType.word()).executes(c ->
										say(c, setKeyword(StringArgumentType.getString(c, "game"), StringArgumentType.getString(c, "word")))))))
				.then(ClientCommands.literal("poll").then(ClientCommands.argument("text", StringArgumentType.greedyString())
						.executes(c -> {
							String[] parts = StringArgumentType.getString(c, "text").split("\\|");
							if (parts.length < 3) {
								return say(c, "Use: /dhud poll Question | Option A | Option B | ...");
							}
							Config.I.pollQuestion = parts[0].trim();
							java.util.List<String> opts = new java.util.ArrayList<>();
							for (int i = 1; i < parts.length && opts.size() < 5; i++) {
								if (!parts[i].isBlank()) {
									opts.add(parts[i].trim());
								}
							}
							Config.I.pollOptions = opts;
							GameManager.openLobby(GameManager.Type.POLL);
							return say(c, "Poll open: viewers vote with !1 !2 ...");
						})))
				.then(ClientCommands.literal("giveaway")
						.then(ClientCommands.literal("remove").then(ClientCommands.argument("name", StringArgumentType.word())
								.executes(c -> say(c, GameManager.removeEntry(StringArgumentType.getString(c, "name"))
										? "Removed from the giveaway." : "Not found (or the giveaway already started)."))))
						.then(ClientCommands.literal("open").executes(c -> {
							GameManager.openLobby(GameManager.Type.GIVEAWAY);
							return say(c, "Giveaway open. Viewers type " + Config.I.joinKeyword);
						})))
				.then(ClientCommands.literal("game")
						.then(game("wheel", GameManager.Type.WHEEL))
						.then(game("race", GameManager.Type.RACE))
						.then(game("raffle", GameManager.Type.RAFFLE))
						.then(game("giveaway", GameManager.Type.GIVEAWAY))
						.then(game("coinflip", GameManager.Type.COINFLIP))
						.then(game("reaction", GameManager.Type.REACTION))
						.then(ClientCommands.literal("start").executes(c -> say(c,
								GameManager.start() ? "Started!" : "Cannot start (no lobby or not enough entries).")))
						.then(ClientCommands.literal("stop").executes(c -> {
							GameManager.stop();
							return say(c, "Game stopped.");
						}))
						.then(ClientCommands.literal("fill").executes(c -> {
							GameManager.fillTest();
							return say(c, "Added test viewers.");
						}))
						.then(ClientCommands.literal("add").then(ClientCommands.argument("name", StringArgumentType.word())
								.executes(c -> say(c, GameManager.addEntry(StringArgumentType.getString(c, "name"))
										? "Added." : "Could not add (no lobby, duplicate or full)."))))));
	}
}
