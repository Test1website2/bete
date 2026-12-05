# Bete Noire: Glitchtale (Fabric 1.21.11)

Requires JDK 21, Fabric Loader 0.18.1+, Fabric API.

## Build the jar on GitHub (no installs needed)
1. Make a free GitHub account, then **New repository** (Public or Private, no README).
2. Unzip this project. On the repo page click **uploading an existing file** and drag in EVERYTHING from inside the
   unzipped folder (all files and folders, including `.github` and `.gitignore`), then **Commit changes**.
   (A browser upload allows 100 files at a time; this project is under that.)
3. Open the **Actions** tab -> **Build mod jar**. It starts by itself and takes a few minutes.
4. Click the finished run, scroll to **Artifacts**, download **betenoire-mod-jar**, unzip it: that is your mod jar.
   If the run is red, open the failed step and read the first error (see docs/COMPILE_FIX_GUIDE.md).
5. Optional public download: create a tag like `v0.1.0` (Releases -> Draft a new release) and the jar is attached to it.

## Build locally instead
1. Create the Gradle wrapper once (it is not included): `gradle wrapper --gradle-version latest`
   (or copy `gradlew`, `gradlew.bat` and `gradle/wrapper/` from the Fabric example mod).
2. `./gradlew build`  -> jar in `build/libs/` (use the one without `-sources`)
3. `./gradlew runClient` to test in a dev client.

## Commands
- `/bete` toggle, `/bete on`, `/bete off`
- `/bete souls <0-6>` set souls (testing)
- `/bete status`

## Keys (rebind in Options > Controls > Bete Noire)
Z = 1 Kleptophobia, X = 2 Mnemophobia, C = 3 Basophobia, V = 5 Aicophobia, B = 6 Rhabdophobia
G = switch weapon (Fists -> Spear -> Scythe)
R = lock on to the crosshair target / release (press again, or lock someone else)
Left click = attack with the current weapon (hold to keep attacking)

Note: in Spear/Scythe form every left click fires the weapon, even at blocks. Switch back to Fists
(or /bete off) when you want to mine.

## Kleptophobia (Z)
1.5s windup: the pink soul beats twice and twists into a spear, then flies along your crosshair (~100 block range).
Hit = instant death (generic-kill damage, so totems don't save them) and the soul flies back to you:
+5 max HP, +5% damage, +1.5 armor per soul (max 6). Souls come from players, hostile mobs and villagers.
Bosses take 20 HP instead; creative players (and everyone when PvP is off) are immune.
While casting you are "busy": no melee, no other ability, and Akumu cannot block.

## Rhabdophobia (B)
Says "Rhabdophobia" in chat, 0.5s charge (arms-back streaks, light pulled inward), then a 10-block dome blooms from
her feet and stands for 5s. Cooldown 100s with no souls, 39s with 6.
Inside it every ranged attack - arrows, tridents, fireballs, wind charges, shulker bullets, llama spit, and this mod's
spears - is turned around and flies at whoever fired it, whatever it was aimed at, for DOUBLE damage. Bete's own
shots pass through, and a reflected shot never hurts the Bete who reflected it. A reflected Kleptophobia spear steals
the thrower's soul. Ender pearls, fishing bobbers, fireworks and XP bottles are left alone.
Visuals: two-tone white/black checker shell, pink rim, inverted motes. Anyone inside gets a washed-out negative screen
effect. For TRUE colour inversion see experimental/NegativeInversion.java.txt (optional, untested).

## Lock-on (R)
Aim at anything and press R. A pink reticle rings the target (everyone can see it), the HUD shows name and distance,
and the spear throw, Kleptophobia, punches and the scythe all aim at it. Breaks on death, dimension change or 96+ blocks.

## Basophobia (C)
Target = locked target in 7 blocks, else the crosshair, else the nearest thing in front. Akumu's arm stretches out
(0.4s). Latch = 1 HP, target thrown ~4 blocks up and frozen at the top. Bete leaps after them, kicks (6 HP) and
slams them down; floor impact = 6 HP and they are knocked flat for 1.5s. A raised shield or Akumu's block stops it.
No fall damage for Bete while it runs.

## Aicophobia (V)
Needs a locked target (any distance up to the lock range). 1s conjure while a pink ring closes in on the target's
feet, teleport behind them, 0.3s wind-up, stab (12 HP, ignores Akumu's block), then Akumu rams (6 HP + knockback).
Dodge: keep moving out of the spear's line, strafe, or run right up to her (the aim breaks when you are < 1 block away).

## Mnemophobia (X)
Needs someone within 24 blocks who you are looking toward AND who is looking back at you, with a clear line of sight
(the closest one is chosen). 0.7s stare: glowing eyes, a pink spiral beam and a ring closing around their head.
If they look away or break line of sight, the stare fails (cooldown is still spent).
Stun: 5s, rising to 10s as their health falls from 50% to 0%. Stunned = cannot walk or jump, attack, mine, place,
use items (no ender pearls / chorus fruit / potions) and mobs lose their AI. Shields and Akumu cannot stop it.
The victim sees a pink glitch overlay with a timer. Bete herself is free as soon as the stare lands.

## Combat (Step 3)
- Fists: 6-punch combo, 1 HP each, 6th punch knocks back. Combo resets after ~1.25s of not hitting.
- Spear: thrown spear (particle-drawn for now), 4 HP.   [numbers assumed]
- Scythe: 140 degree slash, 3 HP to everything in the arc.   [numbers assumed]
- Akumu auto-blocks hits from in front. Bar drains 4 per HP blocked; at 0 Akumu is out for 3s, then it refills.

## Look (Step 8)
- Every active Bete is drawn with her own skin (see tools/generate_skins.py): brown bob with pink tips, the left lock over
  half her face, hot-pink eyes, lavender/pink turtleneck, torn magenta skirt, lavender leggings, brown knee-high boots.
  Her hair gets pinker with each soul (variants 0-6) and is completely pink (variant 7) during Rhabdophobia and
  when she is below 30% health, as in the show. Everyone sees it - the server broadcasts the variant to all clients.
- The skin override is one tiny mixin on AbstractClientPlayer.getSkin(). It is configured fail-soft
  (betenoire.client.mixins.json, defaultRequire 0): if it ever stops matching, the game logs a warning and Bete simply keeps
  the normal skin instead of crashing. Arms are painted uniformly per row, so the skin works on slim and wide models.
- Akumu is a real entity (a vanilla Slime with AI, physics, sound and damage switched off) drawn with a pink slime
  texture. He orbits her head, leaps in front of her to take a blocked hit, becomes the stretching arm in Basophobia,
  sits at her foot for the leap, rams in Aicophobia and tucks in behind her for Rhabdophobia. He is never saved to the
  world and cannot be hit, pushed or targeted.
- Mnemophobia hallucination: while you are lost in it, the Bete who stared at you is drawn with the skin (and arm model)
  of a random other online player. Her floating name tag still says Bete.

## Config (config/betenoire.json)
Created on first launch (and rewritten on each start so new options appear). Options: hpScale, manaRegenPerSecond,
blockDrainPerHp, lockRange, kleptophobiaWindupSeconds, stunSeconds, stunSecondsAtLowHealth, domeRadius, domeSeconds,
rhabdophobiaCooldownSeconds(+AtMaxSouls), cooldownMultiplier, manaCostMultiplier, and allowedPlayers (names; empty = everyone
may use /bete). Edit the file and restart. On a dedicated server the server's copy is the one that matters.

## Optional extras (experimental/)
- NegativeInversion.java.txt: real photographic-negative screen for anyone inside the Negative Dome.
- PlayerModelPoseMixin.java.txt: Bete's body poses (hands behind back, Rhabdophobia lean, reaching arm, duck). The server
  already sends them; this mixin is what draws them. Both files explain how to switch them on and are untested.

## If the build fails
Read docs/COMPILE_FIX_GUIDE.md - it lists every call I was unsure about, with the fix.

## Regenerating the icons
`python3 tools/generate_icons.py`, `python3 tools/generate_skins.py` and `python3 tools/generate_icon.py` (need Pillow)

## Progress
- [x] Step 1: project, state, souls, mana, regen, /bete
- [x] Step 2: networking, keybinds, HUD, icons (abilities are placeholders)
- [x] Step 3: melee combo, weapon forms, Akumu blocking
- [x] Step 4: Kleptophobia (soul steal, up to 6 souls, Rhabdophobia cooldown scaling)
- [x] Step 5: Mnemophobia (stare, stun, hallucination overlay; skin swap comes with the model step)
- [x] Step 6: Basophobia, Aicophobia, auto-lock
- [x] Step 7: Rhabdophobia (Negative Dome, projectile reflection, double damage)
- [x] Step 8: Bete skin (8 hair variants), Akumu entity, hallucination skin swap
- [x] Step 9: config file, mod icon, pose plumbing, compile-fix guide (body-pose mixin is optional, in experimental/)
