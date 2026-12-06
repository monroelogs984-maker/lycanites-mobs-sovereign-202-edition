#!/usr/bin/env python3
"""Redux-style icons for the 8 Pact class armour sets (replaces the Kin icons; the Kin worn layers stay).
Body ramp from the creature, trim in the class colour (PactClass colours)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import armor_icons
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', 'assets', 'lycanitesmobs', 'textures', 'item', 'pact_armor')
SETS = {  # material: (creature, class colour, template)
    'roc_feather': ('roc', '#f2e6a0', 'feather'), 'argus_scale': ('argus', '#a060d0', 'scale'),
    'reaper_bone': ('reaper', '#c02020', 'bone'), 'salamander_scale': ('salamander', '#f06a1a', 'scale'),
    'frostweaver_silk': ('frostweaver', '#8fd3f0', 'pelt'), 'jouste_shell': ('jouste', '#b09a6a', 'chitin'),
    'ioray_membrane': ('ioray', '#a0e0ff', 'pelt'), 'vespid_chitin': ('vespid', '#6fc040', 'chitin'),
}
for material, (creature, colour, template) in SETS.items():
    print(material, armor_icons.icons(material, creature, colour, template, OUT))
