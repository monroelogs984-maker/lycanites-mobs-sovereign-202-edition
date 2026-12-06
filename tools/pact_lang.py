"""English text for S202 Pacts (element classes). Re-runnable; writes into en_us.json."""
import json, collections, os
LANG = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'lycanitesmobs', 'lang', 'en_us.json')
C = {
 'paladin': ('Paladin', 'Deals 25% more damage to undead and demons.', [
   ('smite', 'Smite', 'Hurls a smiting fireball.'),
   ('lay_on_hands', 'Lay on Hands', 'Heals you and your pets within 8 blocks, with brief regeneration.'),
   ('holy_ward', 'Holy Ward', 'Grants absorption and resistance, and smites enemies within 5 blocks.')]),
 'rogue': ('Rogue', 'Melee hits from behind deal 40% more damage.', [
   ('shadow_step', 'Shadow Step', 'Blinks up to 8 blocks forward.'),
   ('vanish', 'Vanish', 'Turns you invisible and fast for 6 seconds; nearby enemies lose track of you.'),
   ('blood_flurry', 'Blood Flurry', 'Sprays blood leeches and makes enemies within 4 blocks bleed.')]),
 'warlock': ('Warlock', 'Melee hits heal you for 10% of the damage dealt.', [
   ('hellfire_curse', 'Hellfire Curse', 'Hurls a hellfire ball.'),
   ('devilstar_volley', 'Devilstar Volley', 'Fires a spread of five devilstars.'),
   ('demon_pact', 'Demon Pact', 'Costs 3 hearts: Strength II and Speed for 12 seconds.')]),
 'pyromancer': ('Pyromancer', 'Immune to fire and lava damage.', [
   ('scorch', 'Scorch', 'Hurls a scorching fireball.'),
   ('magma_burst', 'Magma Burst', 'Throws three magma globs.'),
   ('ember_dash', 'Ember Dash', 'Dashes up to 8 blocks forward and sets enemies near the landing spot on fire.')]),
 'frostcaller': ('Frostcaller', 'Enemies that hit you are slowed.', [
   ('frost_bolt', 'Frost Bolt', 'Fires a frost bolt.'),
   ('frost_web', 'Frost Web', 'Casts three frost webs.'),
   ('freezing_ring', 'Freezing Ring', 'Freezes enemies within 6 blocks, slowing them heavily.')]),
 'warden': ('Warden', '+2 armour and 30% knockback resistance.', [
   ('boulder_throw', 'Boulder Throw', 'Hurls a boulder.'),
   ('ground_slam', 'Ground Slam', 'Damages and throws back enemies within 5 blocks, weighing them down.'),
   ('earthbind', 'Earthbind', 'Roots enemies within 6 blocks in place and grants you resistance.')]),
 'stormcaller': ('Stormcaller', 'No fall damage and 10% faster movement.', [
   ('crystal_shards', 'Crystal Shards', 'Fires three arcane crystal shards.'),
   ('wind_leap', 'Wind Leap', 'Leaps forward on the wind, then drifts down slowly.'),
   ('arcane_storm', 'Arcane Storm', 'Unleashes an arcane laser storm.')]),
 'venomancer': ('Venomancer', 'Immune to poison.', [
   ('acid_splash', 'Acid Splash', 'Hurls a glob of acid.'),
   ('venom_cloud', 'Venom Cloud', 'Poisons and weakens enemies within 5 blocks.'),
   ('plague_touch', 'Plague Touch', 'For 10 seconds, melee hits by you and your pets inflict strong poison and decay.')]),
}
EXTRA = {
 'key.pact.ability1': 'Pact Ability 1',
 'key.pact.ability2': 'Pact Ability 2',
 'key.pact.ability3': 'Pact Ability 3',
 'pact.lycanitesmobs.tome.use': 'Use on a Summoning Pedestal to form this Pact.',
 'pact.lycanitesmobs.tome.elements': 'Elements: %s',
 'pact.lycanitesmobs.tome.passive': 'Passive:',
 'pact.lycanitesmobs.tome.switch': 'Switching from another Pact also uses up a typed Soulstone and restarts your Pact level.',
 'pact.lycanitesmobs.message.no_class': 'You have not formed a Pact. Use a Pact Tome on a Summoning Pedestal.',
 'pact.lycanitesmobs.message.locked': '%s unlocks at Pact level %s.',
 'pact.lycanitesmobs.message.cooldown': '%s is ready in %ss.',
 'pact.lycanitesmobs.message.spirit': '%s needs %s spirit. Dismiss summoned pets to free some.',
 'pact.lycanitesmobs.message.already': 'You are already a %s.',
 'pact.lycanitesmobs.message.need_soulstone': 'Breaking your %s Pact costs a typed Soulstone (Demon, Undead, and so on).',
 'pact.lycanitesmobs.message.joined': 'You formed the %s Pact. %s is ready (Pact Ability 1, default H). Kill creatures of your elements to grow it.',
 'pact.lycanitesmobs.message.level_up': 'Your %s Pact reached level %s: %s unlocked.',
}
ULTIMATES = {
 'judgement': ('Judgement', 'Ultimate: smites and blasts enemies within 8 blocks, and heals you and your pets.'),
 'death_mark': ('Death Mark', 'Ultimate: a ring of twelve spectral bolts, then you vanish with Strength II while enemies lose track of you.'),
 'hellgate': ('Hellgate', 'Ultimate: costs 2 hearts. A ring of devilstars and a spread of hellfire, and your pets nearby gain Strength II and regeneration.'),
 'inferno': ('Inferno', 'Ultimate: blasts and burns enemies within 7 blocks and fires a ring of scorching fireballs.'),
 'blizzard': ('Blizzard', 'Ultimate: freezes, slows and weakens enemies within 9 blocks and fires a ring of frost bolts.'),
 'earthquake': ('Earthquake', 'Ultimate: hurls enemies within 8 blocks into the air, weighs them down, throws boulders, and grants you Resistance II.'),
 'tempest': ('Tempest', 'Ultimate: a ring of whirlwinds and a burst of crystal shards as you ride the wind upward.'),
 'pandemic': ('Pandemic', 'Ultimate: strong poison, wither and decay on enemies within 9 blocks, plus a ring of acid.'),
}
EXTRA2 = {
 'key.pact.ability4': 'Pact Ultimate',
 'gui.beastiary.pact': 'Pact',
 'gui.beastiary.pact.none': 'You have not formed a Pact. Craft a Pact Tome for one of the eight element classes and use it on a Summoning Pedestal.',
 'gui.beastiary.pact.elements': 'Elements: %s',
 'gui.beastiary.pact.level': 'Pact level %s (%s)',
 'gui.beastiary.pact.max': 'max',
 'gui.beastiary.pact.experience': 'Grows by killing %s creatures, by you or your pets.',
 'gui.beastiary.pact.set': 'Class armour set bonus:',
 'gui.beastiary.pact.sigil_missing': 'not bound',
 'gui.beastiary.pact.trial': 'needs a Pact Trial',
 'gui.beastiary.pact.locked': 'unlocks at level %s',
 'gui.beastiary.pact.cooldown': 'ready in %ss',
 'gui.beastiary.pact.ready': 'ready',
 'gui.beastiary.pact.spirit': 'spirit',
 'gui.beastiary.pact.empower': 'Hold a charge of your element in your offhand to empower a cast: 50% stronger, longer effects and one extra projectile. The charge is used up.',
 'gui.beastiary.pact.strong': 'Your abilities deal 25% more damage to %s creatures and 25% less to %s creatures.',
 'gui.beastiary.pact.tameable': 'Your Pact lets you tame these elementals with Elemental Treats: %s.',
 'pact.lycanitesmobs.tome.ultimate': 'Ultimate.',
 'pact.lycanitesmobs.tome.trial': 'At Pact level 3, use your own Pact Tome on a Summoning Pedestal to take the Pact Trial and unlock the Ultimate.',
 'pact.lycanitesmobs.tome.empower': 'Hold a charge of your element in your offhand to empower casts.',
 'pact.lycanitesmobs.message.trial_needed': '%s unlocks by completing your Pact Trial.',
 'pact.lycanitesmobs.message.trial_ready': 'Your Pact Trial awaits: use your Pact Tome on a Summoning Pedestal to unlock %s.',
 'pact.lycanitesmobs.message.empowered': 'Empowered %s',
 'pact.lycanitesmobs.trial.level': 'The %s Pact Trial needs Pact level 3.',
 'pact.lycanitesmobs.trial.done': 'You have already unlocked %s.',
 'pact.lycanitesmobs.trial.running': 'Your Pact Trial is already under way.',
 'pact.lycanitesmobs.trial.no_creatures': 'No creatures of your elements are enabled, so the Pact Trial cannot begin.',
 'pact.lycanitesmobs.trial.start': 'The %s Pact Trial begins: survive %s waves within 5 minutes and stay near the pedestal.',
 'pact.lycanitesmobs.trial.bar': '%s Pact Trial: wave %s of %s',
 'pact.lycanitesmobs.trial.wave': 'Wave %s of %s',
 'pact.lycanitesmobs.trial.victory': 'You passed the %s Pact Trial. %s is unlocked (Pact Ultimate, default Shift+H).',
 'pact.lycanitesmobs.trial.failed.death': 'You fell, and the Pact Trial is lost.',
 'pact.lycanitesmobs.trial.failed.left': 'You left the trial grounds, and the Pact Trial is lost.',
 'pact.lycanitesmobs.trial.failed.time': 'Time ran out, and the Pact Trial is lost.',
 'item.lycanitesmobs.pact_sigil_rahovart': "Rahovart's Sigil",
 'item.lycanitesmobs.pact_sigil_asmodeus': "Asmodeus's Sigil",
 'item.lycanitesmobs.pact_sigil_amalgalich': "Amalgalich's Sigil",
 'pact.lycanitesmobs.sigil.rahovart.effect': 'Pact cooldowns %s%% shorter',
 'pact.lycanitesmobs.sigil.asmodeus.effect': 'Pact spirit costs %s%% lower',
 'pact.lycanitesmobs.sigil.amalgalich.effect': 'Pact ability damage and healing %s%% higher',
 'pact.lycanitesmobs.sigil.matched': 'Doubled to %2$s%% for: %1$s',
 'pact.lycanitesmobs.sigil.use': 'Use to bind it to yourself. Bound sigils stay through Pact changes.',
 'pact.lycanitesmobs.sigil.bound': '%s is bound to you.',
 'pact.lycanitesmobs.sigil.already': 'That sigil is already bound to you.',
 'pact.lycanitesmobs.armor.set': '%s class armour',
 'pact.lycanitesmobs.armor.bonus.paladin': 'Full set: heals you 1 health every 5 seconds.',
 'pact.lycanitesmobs.armor.bonus.rogue': 'Full set: hits from behind deal 70% more damage.',
 'pact.lycanitesmobs.armor.bonus.warlock': 'Full set: melee hits heal you for 20% of the damage dealt.',
 'pact.lycanitesmobs.armor.bonus.pyromancer': 'Full set: enemies that hit you catch fire.',
 'pact.lycanitesmobs.armor.bonus.frostcaller': 'Full set: enemies that hit you are slowed more and start to freeze.',
 'pact.lycanitesmobs.armor.bonus.warden': 'Full set: +4 armour and 60% knockback resistance in total.',
 'pact.lycanitesmobs.armor.bonus.stormcaller': 'Full set: 20% faster movement and higher jumps.',
 'pact.lycanitesmobs.armor.bonus.venomancer': 'Full set: also immune to wither, and enemies that hit you are poisoned.',
}
ARMOR = {
 "item.lycanitesmobs.roc_feather": "Roc Feather",
 "item.lycanitesmobs.roc_feather_helmet": "Roc Feather Crown",
 "item.lycanitesmobs.roc_feather_chestplate": "Roc Feather Vest",
 "item.lycanitesmobs.roc_feather_leggings": "Roc Feather Leggings",
 "item.lycanitesmobs.roc_feather_boots": "Roc Feather Treads",
 "item.lycanitesmobs.argus_scale": "Argus Scale",
 "item.lycanitesmobs.argus_scale_helmet": "Argus Chaos Vizor",
 "item.lycanitesmobs.argus_scale_chestplate": "Argus Chaos Hauberk",
 "item.lycanitesmobs.argus_scale_leggings": "Argus Chaos Tassets",
 "item.lycanitesmobs.argus_scale_boots": "Argus Chaos Sabatons",
 "item.lycanitesmobs.reaper_bone": "Reaper Bone",
 "item.lycanitesmobs.reaper_bone_helmet": "Reaper Bone Skull",
 "item.lycanitesmobs.reaper_bone_chestplate": "Reaper Bone Ribcage",
 "item.lycanitesmobs.reaper_bone_leggings": "Reaper Bone Leggings",
 "item.lycanitesmobs.reaper_bone_boots": "Reaper Bone Greaves",
 "item.lycanitesmobs.salamander_scale": "Salamander Scale",
 "item.lycanitesmobs.salamander_scale_helmet": "Salamander Scale Coif",
 "item.lycanitesmobs.salamander_scale_chestplate": "Salamander Scale Hauberk",
 "item.lycanitesmobs.salamander_scale_leggings": "Salamander Scale Cuisses",
 "item.lycanitesmobs.salamander_scale_boots": "Salamander Scale Sabatons",
 "item.lycanitesmobs.frostweaver_silk": "Frostweaver Silk",
 "item.lycanitesmobs.frostweaver_silk_helmet": "Frostweaver Silk Hood",
 "item.lycanitesmobs.frostweaver_silk_chestplate": "Frostweaver Silk Tunic",
 "item.lycanitesmobs.frostweaver_silk_leggings": "Frostweaver Silk Leggings",
 "item.lycanitesmobs.frostweaver_silk_boots": "Frostweaver Silk Wraps",
 "item.lycanitesmobs.jouste_shell": "Jouste Shell",
 "item.lycanitesmobs.jouste_shell_helmet": "Jouste Shell Cap",
 "item.lycanitesmobs.jouste_shell_chestplate": "Jouste Shell Jerkin",
 "item.lycanitesmobs.jouste_shell_leggings": "Jouste Shell Greaves",
 "item.lycanitesmobs.jouste_shell_boots": "Jouste Shell Sandals",
 "item.lycanitesmobs.ioray_membrane": "Ioray Membrane",
 "item.lycanitesmobs.ioray_membrane_helmet": "Ioray Membrane Helm",
 "item.lycanitesmobs.ioray_membrane_chestplate": "Ioray Membrane Suit",
 "item.lycanitesmobs.ioray_membrane_leggings": "Ioray Membrane Leggings",
 "item.lycanitesmobs.ioray_membrane_boots": "Ioray Membrane Fins",
 "item.lycanitesmobs.vespid_chitin": "Vespid Chitin",
 "item.lycanitesmobs.vespid_chitin_helmet": "Vespid Chitin Helm",
 "item.lycanitesmobs.vespid_chitin_chestplate": "Vespid Chitin Chestguard",
 "item.lycanitesmobs.vespid_chitin_leggings": "Vespid Chitin Leggings",
 "item.lycanitesmobs.vespid_chitin_boots": "Vespid Chitin Greaves"
}
STAVES = {
 'pact.lycanitesmobs.staff.class': '%s staff',
 'pact.lycanitesmobs.staff.effect': 'For its class: summons of your elements cost half the focus and gain Strength and Resistance, and holding it empowers your Pact casts without using charges.',
}
lang = json.load(open(LANG), object_pairs_hook=collections.OrderedDict)
for cid, (name, passive, abilities) in C.items():
    lang['pact.lycanitesmobs.class.' + cid] = name
    lang['pact.lycanitesmobs.class.' + cid + '.passive'] = passive
    lang['item.lycanitesmobs.pact_tome_' + cid] = name + ' Pact Tome'
    for aid, aname, adesc in abilities:
        lang['pact.lycanitesmobs.ability.' + aid] = aname
        lang['pact.lycanitesmobs.ability.' + aid + '.description'] = adesc
lang.update(EXTRA)
lang.update(EXTRA2)
lang.update(STAVES)
for cid, (name, _p, _a) in C.items():
    lang['item.lycanitesmobs.pact_staff_' + cid] = name + ' Summoning Staff'
lang.update(ARMOR)
for aid, (aname, adesc) in ULTIMATES.items():
    lang['pact.lycanitesmobs.ability.' + aid] = aname
    lang['pact.lycanitesmobs.ability.' + aid + '.description'] = adesc
json.dump(lang, open(LANG, 'w'), indent=2, ensure_ascii=False); open(LANG, 'a').write('\n')
print('ok')
