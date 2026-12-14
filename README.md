# TheSpearMace's Donutmod - Ultimate Edition 2.0 (Fabric, Minecraft 26.3)

Lees ook: KNOWN_LIMITATIONS.md, FEATURES.md, TEST_RESULTS.md, CHANGELOG.md.

## Jar maken (zonder iets te installeren)
1. Ga naar je GitHub-repo -> **Add file -> Upload files**.
2. Sleep **alle bestanden en mappen uit deze zip** erin (inclusief de verborgen map `.github`). Bestanden met dezelfde naam worden overschreven. Dit zijn 63 bestanden, dat past in een keer.
3. **Commit changes**. Ga naar **Actions** en wacht op het groene vinkje.
4. Download onder **Artifacts** het zipje en gebruik de jar **zonder** `-sources` in de naam.
Faalt de build? Stuur de rode foutregels.

## Installeren
- De jar heet nu `TheSpearMaces-Donutmod-2.1.1.jar`. **Verwijder eerst alle oude `donuthud-*.jar` uit `mods`.** In het menu staat bovenin `build 2.1.1` als je de nieuwe draait.
- Werkt klikken niet? Alles kan ook met commando's: `/dhud toggle`, `/dhud sky 6`, `/dhud theme 0`, `/dhud tiktok connect jouwnaam`, `/dhud game race`.
- Fabric Loader + Fabric API voor 26.3, Java 25.
- Zet de jar in `.minecraft/mods`.

## Gebruiken
- Menu: toets **\\** (backslash) of `/dhud`. Verander de toets onder Options -> Controls -> Key Binds -> *TheSpearMace's Donutmod* (klik de regel en druk jouw toets in).
- **TikTok**: menu -> TikTok LIVE -> typ je gebruikersnaam -> **Connect**. Eerst moet **Node.js** (nodejs.org, LTS) op je pc staan. De eerste keer installeert de mod zelf de bibliotheek (ca. 1 minuut). Pas als de status groen **Connected** zegt, is er echt verbinding.
- **Giveaway**: menu -> Games -> Giveaway -> kijkers typen `!join` -> Start. Verwijderen: `/dhud giveaway remove naam`.
- **Pay Confirm**: menu -> Pay Confirm -> aan. Daarna houdt de mod jouw `/pay` vast tot je **Y** (bevestigen) of **N** (annuleren) drukt.
- **Panelen verplaatsen**: menu -> HUD & Layout -> Edit layout.
- **Test of de HUD werkt:** typ `/dhud test`. Er verschijnt een banner en het profit-paneel linksboven telt +$12.5K.
- **Profit HUD telt een betaling niet?** Kopieer de regel uit je chat en typ `/dhud line <die regel>`. Dan zie je of hij herkend wordt.
- **Profit HUD blijft op $0?** Menu -> Profit HUD -> "Payments not detected?" laat de geldberichten van je server zien. Stuur die regels, dan pas ik de patronen aan.
- Hulp: `/dhud` commando's staan in het menu (Games, TikTok) en in FEATURES.md.
