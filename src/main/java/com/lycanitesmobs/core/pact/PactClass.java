package com.lycanitesmobs.core.pact;

import com.lycanitesmobs.core.pact.PactAction.*;

import java.util.List;
import java.util.Locale;

import static com.lycanitesmobs.core.pact.PactAction.fx;

/**
 * The eight S202 element classes (Glenn approved the pitch 2026-12-06). Each covers one or two Lycanites elements,
 * has an always-on passive (implemented in Pacts) and three abilities unlocked at class levels 1, 2 and 3.
 * Abilities only use existing Lycanites projectiles and effects. Tune the numbers here.
 */
public enum PactClass {
    PALADIN(0xF2E6A0, List.of("order", "aether"),
            ability("smite", 1, 6, 200, new Projectile("smitefireball", "simple", 1, 4)),
            ability("lay_on_hands", 2, 25, 300, new HealAllies(8, 6, List.of(fx("minecraft:regeneration", 100, 0)))),
            ability("holy_ward", 3, 45, 400,
                    new SelfEffect(List.of(fx("minecraft:absorption", 200, 1), fx("minecraft:resistance", 120, 0))),
                    new AreaEffect(5, 0, 0, List.of(fx("lycanitesmobs:smited", 100, 0)))),
            ability("judgement", 4, 90, 600,
                    new AreaEffect(8, 14, 0.4, List.of(fx("lycanitesmobs:smited", 200, 1), fx("minecraft:glowing", 200, 0))),
                    new HealAllies(10, 10, List.of(fx("minecraft:regeneration", 200, 1))))),
    ROGUE(0x7A3FA0, List.of("chaos", "shadow"),
            ability("shadow_step", 1, 8, 200, new Dash(8, 0, List.of(), 0)),
            ability("vanish", 2, 30, 300,
                    new SelfEffect(List.of(fx("minecraft:invisibility", 120, 0), fx("minecraft:speed", 120, 1))),
                    new DropAggro(16)),
            ability("blood_flurry", 3, 20, 400,
                    new Projectile("bloodleech", "spread", 5, 1),
                    new AreaEffect(4, 0, 0, List.of(fx("lycanitesmobs:bleed", 120, 1), fx("minecraft:weakness", 80, 0)))),
            ability("death_mark", 4, 90, 600,
                    new Projectile("spectralbolt", "ring", 12, 4),
                    new SelfEffect(List.of(fx("minecraft:invisibility", 100, 0), fx("minecraft:strength", 160, 1))),
                    new DropAggro(16))),
    WARLOCK(0x8A1A1A, List.of("nether", "void"),
            ability("hellfire_curse", 1, 6, 200, new Projectile("hellfireball", "simple", 1, 3)),
            ability("devilstar_volley", 2, 12, 300, new Projectile("devilstar", "spread", 5, 2)),
            ability("demon_pact", 3, 60, 400,
                    new HealthCost(6),
                    new SelfEffect(List.of(fx("minecraft:strength", 240, 1), fx("minecraft:speed", 240, 0)))),
            ability("hellgate", 4, 90, 600,
                    new HealthCost(4),
                    new Projectile("devilstar", "ring", 10, 4),
                    new Projectile("hellfireball", "spread", 5, 4),
                    new PetEffect(16, List.of(fx("minecraft:strength", 300, 1), fx("minecraft:regeneration", 300, 0))))),
    PYROMANCER(0xF06A1A, List.of("fire", "lava"),
            ability("scorch", 1, 4, 150, new Projectile("scorchfireball", "simple", 1, 2)),
            ability("magma_burst", 2, 15, 300, new Projectile("magma", "spread", 3, 2)),
            ability("ember_dash", 3, 20, 350, new Dash(8, 3, List.of(), 5)),
            ability("inferno", 4, 90, 600,
                    new AreaEffect(7, 12, 0.3, List.of()),
                    new Ignite(7, 8),
                    new Projectile("scorchfireball", "ring", 10, 3))),
    FROSTCALLER(0x8FD3F0, List.of("water", "frost"),
            ability("frost_bolt", 1, 4, 150, new Projectile("frostbolt", "simple", 1, 2)),
            ability("frost_web", 2, 15, 300, new Projectile("frostweb", "spread", 3, 0)),
            ability("freezing_ring", 3, 30, 400,
                    new AreaEffect(6, 4, 0, List.of(fx("minecraft:slowness", 120, 2), fx("minecraft:mining_fatigue", 120, 0)))),
            ability("blizzard", 4, 90, 600,
                    new AreaEffect(9, 8, 0, List.of(fx("minecraft:slowness", 160, 3), fx("minecraft:weakness", 160, 0))),
                    new Projectile("frostbolt", "ring", 12, 3))),
    WARDEN(0x7A6A4A, List.of("earth", "quake"),
            ability("boulder_throw", 1, 6, 200, new Projectile("boulderblast", "simple", 1, 2)),
            ability("ground_slam", 2, 15, 300, new AreaEffect(5, 6, 0.6, List.of(fx("lycanitesmobs:weight", 60, 0)))),
            ability("earthbind", 3, 45, 400,
                    new AreaEffect(6, 0, 0, List.of(fx("lycanitesmobs:paralysis", 60, 0))),
                    new SelfEffect(List.of(fx("minecraft:resistance", 120, 0)))),
            ability("earthquake", 4, 90, 600,
                    new AreaEffect(8, 12, 0.9, List.of(fx("lycanitesmobs:weight", 120, 1))),
                    new Projectile("boulderblast", "spread", 4, 4),
                    new SelfEffect(List.of(fx("minecraft:resistance", 200, 1))))),
    STORMCALLER(0xA0E0FF, List.of("air", "arcane"),
            ability("crystal_shards", 1, 5, 200, new Projectile("crystalshard", "spread", 3, 2)),
            ability("wind_leap", 2, 10, 200, new Launch(1.6, 0.9), new SelfEffect(List.of(fx("minecraft:slow_falling", 60, 0)))),
            ability("arcane_storm", 3, 40, 450, new Projectile("arcanelaserstorm", "simple", 1, 2)),
            ability("tempest", 4, 90, 600,
                    new Projectile("whirlwind", "ring", 8, 3),
                    new Projectile("crystalshard", "spread", 8, 3),
                    new Launch(0.4, 1.0),
                    new SelfEffect(List.of(fx("minecraft:slow_falling", 100, 0))))),
    VENOMANCER(0x6FC040, List.of("poison"),
            ability("acid_splash", 1, 5, 200, new Projectile("acidglob", "simple", 1, 2)),
            ability("venom_cloud", 2, 20, 300,
                    new AreaEffect(5, 0, 0, List.of(fx("minecraft:poison", 120, 1), fx("minecraft:weakness", 80, 0)))),
            ability("plague_touch", 3, 30, 400,
                    new Empower(200, List.of(fx("minecraft:poison", 100, 2), fx("lycanitesmobs:decay", 100, 0)))),
            ability("pandemic", 4, 90, 600,
                    new AreaEffect(9, 6, 0, List.of(fx("minecraft:poison", 200, 2), fx("minecraft:wither", 100, 1), fx("lycanitesmobs:decay", 200, 0))),
                    new Projectile("acidglob", "ring", 10, 3)));

    private final int color;
    private final List<String> elements;
    private final List<PactAbility> abilities;

    PactClass(int color, List<String> elements, PactAbility... abilities) {
        this.color = color;
        this.elements = elements;
        this.abilities = List.of(abilities);
    }

    private static PactAbility ability(String id, int level, int cooldownSeconds, int spirit, PactAction... actions) {
        return new PactAbility(id, level, cooldownSeconds * 20, spirit, List.of(actions));
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public int color() {
        return this.color;
    }

    public List<String> elements() {
        return this.elements;
    }

    public List<PactAbility> abilities() {
        return this.abilities;
    }

    public boolean hasElement(String element) {
        return this.elements.contains(element.toLowerCase(Locale.ROOT));
    }

    public String nameKey() {
        return "pact.lycanitesmobs.class." + this.id();
    }

    public String passiveKey() {
        return this.nameKey() + ".passive";
    }

    public static PactClass byId(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (PactClass pactClass : values()) {
            if (pactClass.id().equalsIgnoreCase(id)) {
                return pactClass;
            }
        }
        return null;
    }
}
