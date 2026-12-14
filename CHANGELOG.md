# Changelog

## 2.1.1
- **Profit HUD**: payment patterns rebuilt from the formats other DonutSMP mods document. Now recognised: a space after the dollar sign (`paid you $ 25M`), names that start with a dot (Bedrock), `You were paid $ 60K by Steve`, and a line that is only an amount (sales).
- New `/dhud line <text>` tells you whether a chat line would be counted (it counts nothing).
- New switches: count amount-only lines as sales, and read sales from the action bar.
- The old pattern settings are reset once to the new defaults.

## 2.1.0
- The jar is now called `TheSpearMaces-Donutmod-2.1.0.jar` and the menu header shows `build 2.1.0`, so you can see which version runs.
- Menu clicks: release the mouse on open, read the mouse position directly, watch the button state as a fallback.
- New commands so every important setting also works without clicking: `/dhud toggle <name> [on|off]`, `/dhud sky <n>`, `/dhud theme <n>`, `/dhud goal <amount>`.

## 2.0 - Ultimate Edition (this version)
New
- Black-and-gold menu with sidebar, search, scrolling, sliders, colour picker, opening animation; opens with `\`.
- **TikTok LIVE** from inside the game: username field + Connect / Disconnect, real status, auto-reconnect.
  Chat, gifts, follows, shares, likes and viewers. Viewer commands (!sky !swords !donuts !hearts !confetti !fireworks).
- **Giveaway** with `!join` (custom word), duplicate protection, remove participant, 1-5 winners, history.
- Universal `!join` for every open lobby. New games: Giveaway, Coinflip vote, Reaction game, Chat poll.
- **Pay Confirm** for your own /pay command, with double-payment protection and history.
- **Skies**: 15 presets (was 7), only in the overworld above ground, auto-cycle, plus a built-in resource pack with a donut sun and neon moons.
- Draggable HUD panels, profit graph, top-payers board, opacity, compact mode, profit goal and milestone celebrations.
- Profiles (3 slots), automatic backups, session and giveaway history, Feature Lab, dashboard.
- Money chat log in the menu and in `config/donuthud-chatlog.txt` to debug payment detection.
Changed
- Payment patterns now allow `[tags]` and symbols in front of a line (still no chat spoofing).
- Mod renamed to TheSpearMace's Donutmod - Ultimate Edition 2.0 (mod id stays `donuthud`, so old settings carry over).
- Old pattern settings are reset once to the new defaults.
Fixed
- `afterBackground` event signature (build error in 1.0).
- Menu clicks did nothing: the left mouse button is now compared with Minecraft's own constant, the menu releases the
  mouse when it opens, reads the mouse position directly, and also watches the button state as a fallback.
Removed
- The separate `tiktok-bridge` folder: the mod now installs and starts the bridge itself.

## 1.0
First version: profit HUD, alerts, sky overlays, wheel, horse race, raffle.
