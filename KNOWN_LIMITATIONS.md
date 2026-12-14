# Known limitations (read this first)

## Not tested inside Minecraft
This version was written and checked **without being able to run Minecraft**. Everything below "works" only in the
sense that it was type-checked, unit-tested and rendered to pictures. The first real test is yours.
- The mod has never been loaded in the game. A crash on start-up is possible; send `.minecraft/logs/latest.log`.
- The GitHub build is the first compile against the real Minecraft 26.3 classes. A few API names were used
  without being able to verify them (key and character events, `canSeeSky`, `sendCommand`, `KEY_BACKSLASH`).
  If the build fails, send the error and it will be fixed.
- Mouse and keyboard handling in the menu was only exercised with a simulated mouse. If clicks do not work, the
  bottom-right line of the menu shows what the game reports (`mouse x,y down=... ev=... poll=... btn=.../...`).
  Send me that line.
- Frame rate and memory use in the real game were not measured.

## Profit HUD
- Payments are recognised from **messages your server sends**. The patterns follow the formats that several other DonutSMP mods document (`X paid you $5K`, `You paid X $5K`, `You were paid $5K by X`), but I could not check them on the server myself. If your HUD stays at
  $0, open the menu -> *Profit HUD* and look at "Payments not detected?". It lists the money messages the mod saw
  and marks each OK or ??. Send me those lines (or `config/donuthud-chatlog.txt`) and the patterns can be fixed.
- Only server (system) messages are read, and only lines that start with the pattern, so players cannot fake payments.
- Your balance is not read from the scoreboard; profit is the sum of the events that were recognised.

## TikTok LIVE
- Uses the **unofficial** library `tiktok-live-connector` (needs **Node.js** on your PC). TikTok can change or block
  this at any time, and the library uses an external signing service. Check TikTok's terms.
- The first Connect runs `npm install` (needs internet, about a minute).
- Connecting was tested here with real Node/npm, but this sandbox cannot reach TikTok, so a **successful** live
  connection, gift events and viewer counts were never seen. The mod only shows "Connected" after the script says so.
- The username box has no paste support.

## Skies
- The sky layers are an **overlay on the top of your screen**, not a replacement of Minecraft's real sky. They only
  show in the overworld while you can see the sky, and fade out otherwise.
- The real sun and moon are replaced by a built-in resource pack (donut sun, neon moons). Disable it under
  Options -> Resource Packs. Texture paths were taken from the official 26.3 assets.
- Fabric's sky/dimension API only works on servers, so it cannot change the sky on DonutSMP.

## Pay Confirm
- Works on **your own `/pay <player> <amount>` command only**. It cannot read or answer a confirmation screen that a
  server might show itself, because the format of such a screen is unknown.
- It never bypasses anything: the command is sent exactly as typed, the server decides.
- Confirm/cancel are keys (Y / N by default), `/dhud confirm`, `/dhud cancel` or the menu buttons.

## Keybind
- Default menu key is the backslash key. **Dutch keyboard layout was not tested.** In Options -> Controls -> Key Binds
  -> *TheSpearMace's Donutmod*, click the entry and press the key you want.

## Not built
96 of the 217 requested features are not built (all of Advanced HUD, Inventory System and Quality of Life, most
statistics, favorites, custom fonts, loading screen, plugin API, scripting, cloud sync...). See FEATURES.md.
Some items were too vague to build honestly (for example "Safe Custom Scripting" or "Integrations").
