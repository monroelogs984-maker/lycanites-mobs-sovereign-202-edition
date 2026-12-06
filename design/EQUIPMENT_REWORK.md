# Equipment rework: imprinted parts

**DRAFT (2026-09-30).** Glenn's idea (`LYCANITES-REVIEW.txt`): *"Any tool that does damage can have an imprinted passive
effect from an infused equipment part, managed and leveled via the equipment forge."* Originally deferred past the
first release (2026-09-26); Glenn pulled it forward on 2026-09-30.

## Official system (what exists)

- **59 parts**, 7 slot types: head 15, base 11, jewel 10, axe 7, blade 6, pike 5, pommel 5. Levels 1-3; each part
  lists its own elements (old element set) and 1-3 features per level band.
- **Assembly:** the Equipment Forge (lesser / greater / master = max part level 1 / 2 / 3) snaps parts into one
  Lycanites weapon via `slot` features (e.g. a base with head + pommel slots).
- **Leveling:** the **Equipment Infuser** feeds charges into a part for experience -> levels 1-3. This is the *only* XP
  source (kills with the weapon give none).
- **Equipment Station:** repairs sharpness and mana, the weapon's two resources.
- In the port: parts, forges, infuser and station are registered as placeholders (`PortPlaceholder.EQUIPMENT`).

**Feature types across all parts:** effect 77, projectile 73, damage 57, harvest 50, slot 35, summon 10.
- `effect`: on-hit debuff to the target (poison, wither, slowness, paralysis, fear, bleed...) or a self buff
  (strength, resistance, invisibility, leech).
- `projectile`: mostly **secondary** (right-click fires, with a cooldown), some **primary** (fires on swing), 2 **hit**
  (proc on hit: sylphwing aetherwave, vapulacrystal crystalshard).
- `damage`: bonus attack damage. `summon`: chance to summon a minion on hit (10 parts).
- `harvest`: mining/tool types (pickaxe, hoe, shears...). `slot`: which part types attach (assembly only).

**Structural-only parts (9, all level 1, no creature):** woodenrod, woodenguard, woodenpaxel, ironrod, ironguard,
ironpaxel, ironaxehead, ironpikejoint, goldscepterhead. No passive to imprint.
**Parts from cut creatures (removed 2026-09-30):** bruchaquill (Brucha), eyewigeye (Eyewig), malwratheye (Malwrath).
**10 jewel parts are projectile-only** (afritlung, arixbrain, cherufecore, conbabutt, eyewigeye, gammasphere,
malwratheye, naxiriseye, sprigganheart, stryderheart).

## What carries over (proposal)

- Imprintable passives: `effect`, `damage`, `summon`, and `hit` projectiles.
- Dropped: `harvest` and `slot` (the host tool already defines both) and **sharpness** (the host tool's own durability
  replaces it). **Mana stays** (see below).
- Scrapped: the 9 structural parts, plus the 3 from cut creatures -> **47 imprintable parts**.
- Part elements remapped with the element rework (acid, fae, lightning, arbour, phase, light -> new set; Void kept).

## Decided (Glenn 2026-09-30)

- **Eligible items:** any item with an attack-damage attribute (swords, axes, tridents, maces, modded melee such as BMM
  weapons), plus a `lycanitesmobs:imprintable` item tag to add items (e.g. bows) or exclude them.
- **Eligible = has both an attack-damage and an attack-speed attribute** (Glenn 2026-09-30), plus the tag for
  exceptions. **Tools included on purpose** (Glenn 2026-09-30): pickaxes, shovels and hoes qualify. A wide range is a
  safety net so every weapon, vanilla or modded, can take a Lycanites imprint. Imprints work exactly the same on
  tools as on weapons; there are no mining/harvest imprints (the `harvest` feature stays dropped).
- **No visual change to the weapon** (no glint, no model/texture change).
- **Tooltip:** the expanded tooltip (hold Shift while hovering) shows the infused part, current / max mana, and
  the effect.
- **One imprint per tool.**
- **Extract at the forge:** the part comes back out at its current level (and mana), so it can move to a new weapon.
- **Passive or ability, per part:** some parts give a passive, others a right-click ability (draft table below).
- **Mana:** the imprint has the official second durability, mana (max 1500; each projectile shot or on-hit trigger
  costs 1). At 0 mana the effect is simply inactive until recharged; the tool itself keeps working. Official recharge
  items: low 50 (redstone, glowstone dust, slime ball), medium 100 (lapis, blaze powder, gunpowder, phantom membrane,
  frostyfur, poisongland, geistliver), high 500 (experience bottle, magma cream, any Lycanites charge), max (nether star).

- **Blocks keep the official three roles:** **Equipment Forge** imprints and extracts; **Equipment Infuser** levels the
  imprinted part by feeding it charges (official XP source; kills give no XP); **Equipment Station** recharges mana
  with the items above. Proposed default: forge tier (Lesser/Greater/Master) = the highest part level it can imprint
  or extract (1/2/3), as officially.
- **Leveling:** charges only (Glenn 2026-09-30).

## Per-part draft (edit me)

Rule used: a part whose features are *only* projectiles -> right-click ability; otherwise a passive (on-hit
effects, self buffs, bonus damage, summon chance, `hit` procs). The 6 parts marked _(drops right-click ...)_ have both:
pick passive or ability. 17 abilities, 31 passives, 2 cut. Note: some "abilities" are official `primary` triggers
(fire on swing: behemophethand, belphegorarm, gammasphere, malwratheye, sprigganheart, stryderheart), which could
instead be on-swing passive procs.

- **afritlung** (afrit): **Ability:** right-click scorchfireball
- **apollyonclaw** (apollyon): **Passive:** strength (self)
- **argustail** (argus): **Passive:** instability, summon argus _(drops right-click chaosorb; or make it the ability)_
- **arixbrain** (arix): **Ability:** right-click icefireball
- **astarothclaw** (astaroth): **Passive:** wither, +damage _(drops right-click devilstar; or make it the ability)_
- **bansheeeye** (banshee): **Passive:** fear, +damage, summon banshee
- **behemophethand** (behemophet): **Ability:** right-click hellfireball
- **belphegorarm** (belphegor): **Ability:** right-click doomfireball
- **bruchaquill** (brucha): **CUT** (creature cut)
- **cherufecore** (cherufe): **Ability:** right-click magma
- **cinderblade** (cinder): **Passive:** burning, +damage, summon cinder _(drops right-click ember; or make it the ability)_
- **clinkscythe** (clink): **Passive:** aphagia, +damage _(drops right-click throwingscythe; or make it the ability)_
- **conbabutt** (conba): **Ability:** right-click poop
- **darklingskull** (darkling): **Passive:** leech (self), +damage, summon darkling
- **eechetikarm** (eechetik): **Passive:** poison
- **entarm** (ent): **Passive:** leech (self)
- **epionwing** (epion): **Ability:** right-click bloodleech (+damage passive)
- **erepededrill** (erepede): **Ability:** right-click mudshot
- **ettinclub** (ettin): **Passive:** +damage
- **eyewigeye** (eyewig): **CUT** (creature cut)
- **frostweaverleg** (frostweaver): **Ability:** right-click frostweb
- **gammasphere** (wisp): **Ability:** right-click lightball
- **geonachfist** (geonach): **Passive:** weight, +damage
- **geonachspear** (geonach): **Passive:** resistance (self), +damage
- **grueclaw** (grue): **Passive:** blindness, invisibility (self), +damage, summon grue
- **ioraystinger** (ioray): **Ability:** right-click waterjet
- **lacedonhead** (lacedon): **Passive:** weight
- **malwratheye** (malwrath): **CUT** (creature cut)
- **naxiriseye** (naxiris): **Ability:** right-click arcanelaserstorm
- **raidrablade** (raidra): **Passive:** paralysis, +damage, summon raidra
- **reaperclaw** (reaper): **Ability:** right-click spectralbolt (+damage passive)
- **reiverhorns** (reiver): **Passive:** slowness, +damage _(drops right-click frostbolt; or make it the ability)_
- **remobrawing** (remobra): **Passive:** poison, +damage, summon remobra _(drops right-click venomshot; or make it the ability)_
- **serpixmandible** (serpix): **Ability:** right-click blizzard (+damage passive)
- **spectretendril** (spectre): **Passive:** decay, +damage, summon spectre
- **sprigganheart** (spriggan): **Ability:** right-click summoningseed/lifedrain
- **sprigganroot** (spriggan): **Passive:** poison, summon spriggan
- **stryderheart** (stryder): **Ability:** right-click aquapulse
- **sutiramustinger** (sutiramu): **Passive:** slowness, hunger
- **sylphwing** (sylph): **Passive:** smited, aetherwave proc
- **uvaraptorskull** (uvaraptor): **Passive:** slowness, +damage
- **vapulacrystal** (vapula): **Passive:** aphagia, crystalshard proc, +damage
- **ventoraptorskull** (ventoraptor): **Passive:** weakness, +damage
- **vespidstinger** (vespid): **Passive:** poison, penetration
- **wargskull** (warg): **Passive:** paralysis, bleed, +damage
- **wendigoantler** (wendigo): **Passive:** slowness, +damage
- **wildkinarm** (wildkin): **Passive:** resistance (self)
- **wraithskull** (wraith): **Passive:** wither, +damage
- **xaphanspine** (xaphan): **Passive:** penetration
- **zephyrcloud** (zephyr): **Passive:** levitation, summon zephyr

## GUI (implementation note, Glenn 2026-09-30)

The block screens need a significant redesign so they explain the new system.
- **Equipment Forge:** the official screen is a 7-slot assembly tree (base, head, 3 tips, pommel, piece). It gets
  replaced by something like: a weapon slot + a part slot, an Imprint / Extract action, and an info panel showing what
  will happen: the part, its level vs. the forge tier's cap, its mana, the passive or ability, and why it's blocked
  (not eligible, already imprinted, level too high for this forge).
- **Infuser / Station:** officially they take a part or an assembled Lycanites weapon. They now also need to accept
  an **imprinted weapon** (leveling or recharging the part inside it), and show part, level/XP and mana the same way.
- **Layout DECIDED (Glenn 2026-10-03):**
  - **Forge:** weapon slot + part slot, one context button (Imprint when a part is in, Extract when the weapon holds
    an imprint and the part slot is empty), info panel on the right with the result or the reason it's blocked.
  - **Infuser / Station:** official 2-slot auto-consume behaviour (item + charge / mana item, consumed instantly),
    now also accepting imprinted weapons, plus an info panel (part, level/XP bar, mana bar). Infuser charges must
    share an element with the part, as officially.
- **The 6 mixed parts are all passive (Glenn 2026-10-03):** argustail, astarothclaw, cinderblade, clinkscythe,
  reiverhorns, remobrawing keep on-hit effects/summon/damage; their right-click projectile is dropped.

## Implementation status

**Part 1 done (2026-09-30, 54fbafa, deployed to Lycannots):** `core/item/equipment/imprint/Imprints`.
- Stored as data component `lycanitesmobs:imprint` (a copy of the part stack, keeping its level/experience/mana).
  Verified it saves and loads.
- Eligible: attack damage + attack speed attributes, plus the `lycanitesmobs:imprintable` /
  `lycanitesmobs:not_imprintable` item tags (both empty for now).
- Passive: on player melee hits, the part's effect and summon features plus `hit` projectile procs. Damage features
  add 25% of their value (min +1), `Imprints.DAMAGE_BONUS_SCALE`. Costs 1 mana per hit that triggers something.
- Ability: right-click with nothing targeted fires the part's primary/secondary projectiles on their cooldowns, costing
  1 mana per shot. Skipped for items with their own use (bows, tridents, shields, food). Block uses (strip, till,
  path) win because the event only fires on empty air.
- Passive vs ability comes from the part json `imprintMode` ("passive" / "ability"), or by default the draft rule
  (projectile-only = ability). Add `imprintMode` to a part json to override.
- Tooltip (Shift only): part + level, mana x/1500, passive/ability, feature summaries; "inactive" at 0 mana.
- `/lm imprint set <part> [level]`, `/lm imprint extract`, `/lm imprint mana <n>` on the held item (dev/admin).
- **Not verified in-game yet.**

**Part 2 done (2026-10-03, deployed to Lycannots):** Forge (imprint/extract, tier caps part level), Infuser (charges
level a part or an imprinted weapon), Station (mana items recharge either), with the new screens. The imprint
component is now `ItemContainerContents` (part-1 data still loads). Details are in PORT_PLAN "Equipment rework part 2".

## Balance pass (2026-12-06, Glenn's picks)

Measured first: parts were cheap (forges = crafting table + wooden axe / iron block / diamond block, 10-13 charges per
level, 1 mana per trigger with 1500 max, charges refilling 500) and strong (effects on every hit, permanent self buffs,
level-3 Gammasphere/Stryder Heart ~40-48 armour-ignoring dps). Changes:

- **Parts start at level 1** (`randomizeLevel` = levelMin; the port's mob drops were already level 1).
- **Levelling:** level N -> N+1 needs `imprintLevelUpExperience` x N (1250 / 2500 = 25 / 50 single-element charges).
- **Forge recipes:** Lesser = crafting table + 3 iron ingots; Greater = Lesser + gold block + 2 diamonds + 2 blaze
  rods; Master = Greater + netherite ingot + 4 demon crystals (Rahovart/Asmodeus drops or demonic dungeons).
  CraftTweaker can override later.
- **Forge cap on imprints:** the forge stores its level on the part when imprinting (`imprintForgeLevel`); the Infuser
  won't level an imprinted part past it. Extract and re-imprint at a better forge. Loose parts level freely.
- **Passives:** each effect triggers at `imprintEffectChance` (0.5); self buffs don't refresh while >1 s is left.
  Bonus damage, summons (own 5%) and hit procs (own chance) unchanged.
- **Mana:** `imprintPassiveManaCost` 5 per passive hit that does anything, `imprintAbilityManaCost` 20 per ability use.
  Refills lowered: low 25, medium 50, high (charges, XP bottles) 200, nether star full. (Existing configs keep their
  old refill values; edit `lowEquipmentRepairAmount` etc. by hand.)
- **Ability damage NOT changed** (Glenn: no ability nerf); the mana cost is the brake.
