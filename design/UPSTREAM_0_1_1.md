# Upstream Incursion 0.1.1-alpha: port status

The port's reference snapshot (`reference/official-forge-1.20.1-dev`) is upstream commit 97afbb1 (0.1.0-alpha, 2026-08-01).
0.1.1-alpha is upstream 45547c5 (2026-10-29), 31 commits later. Each commit was reviewed against the port by hand
(2026-11-05, nothing compiled yet). Status per commit:

- cdc72fc applied (true sight; triffid cut); 21f5e89 already in port; 2aebb19 N/A (assembled equipment scrapped)
- 669f3b0 resources applied (smitefireball projectile+texture, aether spawner, crusk/tremor/dungeon ids, dweller->ningen); java N/A (Forge DistExecutor/mixin remap)
- 8b3e029: port already had SavedData load + long timers; applied Summoning Focus Recharge default 5->10; skipped Spirit Recharge/Force Remove Ticks configs (unneeded)
- bf01f29: N/A (new optional configs; XP bottle path removed by port's infuser rework)
- e8ee8c1: applied (inventory empty/compare via isSameItemSameComponents, random-effect duration, projectile shield blocking, darkling latch, village path, rider revenge, Concapede defend, Jouste Alpha, plague poison, fear wall bosses, raytrace); Kobold already fixed in port; enchant post-hit done via 1.21 doPostAttackEffects
- 772afe1: applied boss bar range (120) + cleanup on death/removal, boss nearby range 60->30, enforceBlockCost check; dropped unused blockProtection field; dungeon spawner weight N/A (no DungeonHooks in NeoForge)
- 6d68897,f23bc9a,b2f5867: N/A (port's SpawnBudget replaces upstream spawn scaling/chunk triggers/vanilla spawn control). 9ab39a7: took the below-y0 block search fix only (BlockSpawnLocation); its dungeon/legacy removals N/A
- d2a34d3,222d0e5,50e2f88: DEFERRED - port's dungeon builder diverged (no DungeonBuildPlan, own structure placement); needs in-game check of entrance clearing/boss rooms/high stairs before porting
- b8c9212: applied (Yale colors, Vespid fire mult, propolis/veswax decay, flying arrival range squared)
- 7d164d6: applied (frostfire/icefire, acid 10s, poison liquid plague 10s amp1 + no extinguish; client deps)
- 74a95cc: applied (staggered target searches, Aegis defends Iron Golems, Raidra + Abaia lightning aura via port getDamageSource since ElementDamageSource doesn't exist in port)
- 12e25f5: N/A (seasonal/holiday scrapped in S202)
- 89a8091,5bd6dd1: DEFERRED (perf refactors only partly apply; backed out cleanly; target-selection 'improved nearby target selection' part of 89a8091 is the main gameplay bit)
- 27bfece: applied swim speed compounding + zero-distance guard (approachAISpeed), cold_fire damage type (+tags, lang), frostfire/explosion fire/falling-sand bits; block placer sound already server-side in port; dismount key overlay N/A (no dismount key in port, vanilla sneak)
- 1a6204a: applied retarget after 3 hits (RevengeGoal from upstream, hurt() hook), melee without path; skipped JEI egg species + creative pick (nice-to-have)
- f110380: applied MinionEntityDamageSource null fix + stale event name clear; Redux legacy model path resolver DEFERRED (Redux not in S202; client pack API needs compile check)
- 17da045 (partial): applied visibility-percent direction fix (sneaking/invisibility now attenuates correctly) and bright liquid light 10->3 (ooze/acid etc; moglava stays 15). Rest (refactors, Cherufe lob, Geckolib, dungeon step) deferred
- a7e7b94: N/A (shader fix for the official VBO renderer; the port renders through vanilla render types)
- c0bb8a4, 3122142, 72de44e: DEFERRED - Summoning Pedestal/Summon Set validation (incl. packets accepting unauthorized changes,
  a multiplayer exploit). Port's pedestal diverged, needs a hand port.
- 35ac206: cleanup only.

## Still to do from 0.1.1
1. Summoning pedestal + summon set packet validation (multiplayer exploit) - highest value of the remainder.
2. Dungeon fixes (entrance clearing, boss rooms, high stairs, minDistanceFromSpawn ghost starts) - check in-game first.
3. Perf: staggered spawner/entity ticks, target selection (89a8091, 5bd6dd1).
4. Cherufe random lob hitting the roof in boss rooms; JEI spawn egg species; Redux legacy model paths.
