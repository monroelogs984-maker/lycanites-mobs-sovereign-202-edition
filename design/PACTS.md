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
