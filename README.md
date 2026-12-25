# Mod Fixes 1.3.0 (source)

NOT YET COMPILED OR TESTED. GitHub builds it for you.

## Build
1. Unzip this folder.
2. On github.com make a new repository.
3. "uploading an existing file": drag in everything INSIDE this folder, then Commit.
4. Open the Actions tab. If there is no "Build mod" workflow, the hidden .github folder was skipped:
   use Add file > Create new file, name it .github/workflows/build.yml, paste in that file's text, Commit.
5. Green tick: open the run and download "mod-fixes" (your .mrpack is inside).
   Red cross: open the failed step, copy the lines containing "error", and send them to Claude.

## Commands (operators)
/modfixes status
/modfixes lock nether|end
/modfixes unlock nether|end
/modfixes auto nether|end      (back to the normal timer)

## Test list (on a copy of your world)
- Kill, die to lava, die to a player: check both streaks.
- Respawn, drink milk, relog: buffs and debuffs come back; potions are not removed.
- Mace: 4th craft refused, shift-click refused, Crafter block makes none.
- Netherite: refused without the egg, one of each piece, trimming still works.
- Explosion: charge at tiers 1-4, watch another player flash; bed and TNT damage.
- Death streak 10+: kills give nothing until a Kill Streak Fixer is used.
- Cooldown bars: use each ability, check colour, name and countdown; try with a boss bar showing.
- TNT minecart: with and without armor, one cart takes 6 hearts at most.
- Death streak 20 on a dedicated server: banned; Revive Beacon unbans.
