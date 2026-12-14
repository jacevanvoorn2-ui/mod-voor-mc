# Test results (what was actually run)

All tests ran in a sandbox **without Minecraft**. Minecraft/Fabric classes were replaced by small stubs, so these
tests prove my own logic, not the integration with the game.

| Test | Result |
|---|---|
| Type-check of all 5 700+ lines against API stubs, `-Xlint:all` | 0 errors, 0 warnings |
| Logic tests, part 1 (amount parsing, profit maths, wheel pointer vs drawn slice over 20 000 spins, raffle reel) | 21 / 21 passed |
| Payment recognition for the documented DonutSMP formats (space after $, dotted names, 'You were paid ... by', amount-only sales, action bar, spoof attempts, `/dhud line`) | 19 / 19 passed |
| Logic tests, part 2 (payment recognition, spoofing, giveaway, !join, duplicates, remove, multiple winners, custom join word, coinflip, poll, reaction, Pay Confirm chain, profiles, backup, reset, sky gate, username validation) | 52 / 52 passed |
| TikTok bridge over real HTTP on 127.0.0.1 (valid events accepted; missing header, bad JSON rejected) | passed (earlier version, same receiver) |
| TikTok manager with **real Node + npm**: extracts files, runs `npm install`, starts the bridge, reports status, disconnects | passed. The sandbox cannot reach TikTok, so it correctly reported "could not connect" and **never** "Connected" |
| TikTok manager with Node.js missing | passed: clear "Node.js not found" error |
| Sky presets rendered to pictures | 15 / 15 look as intended; at most 399 draw calls per frame |
| Mouse handling with a simulated mouse (click as event only, as held button only, both at once = counted once, second click after release, slider drag, cycle arrows, close button, dragging a panel in the layout editor) | 13 / 13 passed |
| Menu pages and HUD rendered to pictures | layout checked, 3 layout problems found and fixed (clipped text, tight buttons, overlapping default panels) |
| Resource pack textures | generated from the official 26.3 textures, checked visually |

## NOT tested
Real compile against Minecraft 26.3 (happens on GitHub), starting the game, menu opening with the backslash key,
Dutch keyboard layout, mouse/keyboard use of the menu in the real game (only simulated), a real TikTok LIVE connection, gift/follow events, resource
pack loading, real payments on DonutSMP, frame rate and memory.
