# Pacts: element classes (S202)

Glenn approved the pitch on 2026-12-06 ("S202 is missing some basic elemental magic instead of 'deep research
systems'"). Built the same day with the pitch defaults; compile-only, not yet run in-game.

- **8 classes** (`core/pact/PactClass.java`, all numbers there): Paladin (Order+Aether), Rogue (Chaos+Shadow),
  Warlock (Nether+Void), Pyromancer (Fire+Lava), Frostcaller (Water+Frost), Warden (Earth+Quake), Stormcaller
  (Air+Arcane), Venomancer (Poison). Each: one passive (`Pacts.java`) + 3 abilities built only from existing Lycanites
  projectiles/effects (`PactAction` kinds: Projectile, AreaEffect, SelfEffect, HealAllies, Dash, Launch, HealthCost,
  DropAggro, Empower).
- **Joining:** craft a Pact Tome (book + 4 + 4 element charges) and use it on a Summoning Pedestal. Switching consumes a
  typed Soulstone (`soulstone_<type>`, not the craftable plain one) and resets class experience. Creative skips costs.
- **Levels:** 1 on joining; experience +1 per kill of a Lycanites creature sharing an element with the class (+25 for
  bosses; pet kills count); level 2 at 50, level 3 at 150 (config `pactLevel2Experience` etc.). Ability N unlocks at
  level N.
- **Resource:** Lycanites spirit (`ExtendedPlayer.useSpirit`). Spirit refills fast, so cooldowns are the main limiter
  and spirit reserved by summoned pets is the real trade-off.
- **Keys:** Pact Ability 1/2/3 = H, J, Shift+J (only H and J were free in S202). Shift+J drains J so it doesn't double-cast.
- **Synergy:** imprinted parts sharing an element with your class get +15% effect trigger chance.
- **Data:** `PactData` player attachment (class, experience, cooldown end times, empower window), kept on death.
- **Command:** `/lm pact info`; admin `/lm pact set <class> [level]`, `/lm pact clear`.
- **Textures:** `textures-src/pacts/gen_tomes.py`.
- **Not done:** Lycanites Kin armour sets as class sets (open question), a HUD for cooldowns (action-bar messages only),
  client-side sync of the class (not needed yet).

## Expansion (2026-12-06, Glenn: "Just add ALL of them")

| # | System | Where |
|---|---|---|
| A | **Empowered casts**: an element charge of the class in the offhand is spent per cast; damage/healing/durations x1.5, +1 projectile | `Pacts.cast` |
| B | **Pets**: pets sharing a class element get +15% max health (refreshed every 5 s within 48 blocks) and +15% damage; Warlock Hellgate buffs pets; pet melee hits share Empower effects; summons of class elements cost 25% less spirit (pets) / focus (staffs) | `Pacts`, `PetEntry.getSpiritCost`, `PortalEntity` |
| C | **Elemental taming**: the 13 summon-only elementals (Sylph, Argus, Spectre, Grue, Wraith, Cinder, Volcan, Jengu, Reiver, Geonach, Tremor, Zephyr, Eechetik) are tameable with Elemental Treats by a class sharing their element; class-element taming gives x1.5 reputation per treat | `Pacts.canPactTame`, `TameableCreatureEntity` |
| D | **Client sync + HUD + Beastiary**: `PactSyncPayload` (login, respawn, dimension change, every change); 4 slots right of the hotbar; Beastiary "Pact" tab | `client/pact/` |
| E | **Pact Trials + ultimates**: level 3 + own tome on a pedestal: 3 waves (4/6/8) of class-element creatures, 5 min, 48-block arena, boss bar; victory unlocks the 4th ability (Shift+H). Not saved across restarts | `PactTrials`, `PactClass` level-4 abilities |
| F | **Boss sigils**: Rahovart (cooldowns), Asmodeus (spirit), Amalgalich (damage); 15% for all, 30% for matched classes; bound permanently, kept through class switches | `PactSigils`, boss JSON drops |
| G | **Element matchups**: ability damage +25% vs opposed elements, -25% vs shared ones. Opposed: fire/lava vs water/frost; order/aether vs chaos/shadow/nether/void; earth/quake vs air/arcane; poison vs aether/water/earth | `Pacts.elementFactor` |
| H | **Class armour**: 8 of Glenn's Kin sets (MIT) — Roc Feather (Paladin), Argus Scale (Rogue), Reaper Bone (Warlock), Salamander Scale (Pyromancer), Frostweaver Silk (Frostcaller), Jouste Shell (Warden), Ioray Membrane (Stormcaller), Vespid Chitin (Venomancer). Iron-like (2/6/5/2, toughness 1, x22 durability); material drops 35% (1-2) from the creature; Kin recipe shapes with the class charge. Full set of your class strengthens the passive | `PactArmor`, `tools/pact_armor.py` |

Not run in-game yet (Glenn: no servers). Riskiest untested bits: armour material registration order, Trial spawning in tight terrain, HUD overlap with Spiffy HUD.

## Round 3 (2026-12-06)
- **Class staves** (`PactStaffItem`, 8): basic staff stats; for its class, summons of class elements cost half focus and get Strength + Resistance for the summon; holding it empowers casts for free. Recipe: summoning staff + diamond + 2x each class charge. Textures: `textures-src/pacts/gen_staffs.py` (base staff recoloured, gem/frame split by hue).
- **Redux-style 2D**: tomes redrawn with class glyphs (`gen_tomes2.py`); class armour icons regenerated (`tools/class_armor_icons.py`), Kin worn layers kept.
- **Mob armour** (`core/mobarmor`, `tools/mob_armor.py` -> generated `MobArmorSets.java`): 100 sets (every mob except the 8 class-set mobs, Concapede segment, Fear; Maka Alpha drops Maka's material). Material `<mob>_<noun>` (noun from creature type) drops 35% x1-2. Pieces: material in the armour shape with a level 2+ part of that mob in the gap (`lycanitesmobs:part_level` ingredient). Iron-tier (2/5/6/2, x15 durability, enchant 9). Full set = element bonus (see MobArmor javadoc). Icons from `tools/armor_icons.py` (templates + creature palette + element-coloured trim); worn layers are a Kin layer per material kind recoloured — **placeholders until the stitched Lycanites/Redux textures + models**.
- **48 generated parts** (`tools/mob_parts.py`, `generatedBy: mob_parts`) for every mob that had none, so each set has a part: name/model from creature type, 3-level feature from first element; textures + Redux variants via `part_textures.py` (reads `tools/mob_parts.json`).
