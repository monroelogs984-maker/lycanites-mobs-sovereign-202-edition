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
   ('plague_touch', 'Plague Touch', 'For 10 seconds, your melee hits inflict strong poison and decay.')]),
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
lang = json.load(open(LANG), object_pairs_hook=collections.OrderedDict)
for cid, (name, passive, abilities) in C.items():
    lang['pact.lycanitesmobs.class.' + cid] = name
    lang['pact.lycanitesmobs.class.' + cid + '.passive'] = passive
    lang['item.lycanitesmobs.pact_tome_' + cid] = name + ' Pact Tome'
    for aid, aname, adesc in abilities:
        lang['pact.lycanitesmobs.ability.' + aid] = aname
        lang['pact.lycanitesmobs.ability.' + aid + '.description'] = adesc
lang.update(EXTRA)
json.dump(lang, open(LANG, 'w'), indent=2, ensure_ascii=False); open(LANG, 'a').write('\n')
print('ok')
