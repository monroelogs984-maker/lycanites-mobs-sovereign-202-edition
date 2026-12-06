package com.lycanitesmobs.core.pact;

import java.util.List;
import java.util.Locale;

/**
 * Boss sigils: Rahovart, Asmodeus and Amalgalich each drop a sigil. Using one binds it to the player for good (kept
 * through class switches). Every class gets its bonus; the classes it matches get double.
 * <ul>
 *     <li>Rahovart (hellfire): ability cooldowns -15% (Pyromancer, Warlock, Paladin -30%)</li>
 *     <li>Asmodeus (the machine demon): spirit costs -15% (Stormcaller, Rogue, Warden -30%)</li>
 *     <li>Amalgalich (the lich): ability damage +15% (Frostcaller, Venomancer, Warlock +30%)</li>
 * </ul>
 */
public enum PactSigils {
    RAHOVART(List.of(PactClass.PYROMANCER, PactClass.WARLOCK, PactClass.PALADIN)),
    ASMODEUS(List.of(PactClass.STORMCALLER, PactClass.ROGUE, PactClass.WARDEN)),
    AMALGALICH(List.of(PactClass.FROSTCALLER, PactClass.VENOMANCER, PactClass.WARLOCK));

    public static final float BONUS = 0.15F;
    public static final float MATCHED_BONUS = 0.30F;

    private final List<PactClass> matched;

    PactSigils(List<PactClass> matched) {
        this.matched = matched;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public List<PactClass> matched() {
        return this.matched;
    }

    public String itemName() {
        return "pact_sigil_" + this.id();
    }

    /** The bonus this sigil gives a player with this class, if bound (0 if not). **/
    public float bonus(PactData data) {
        if (!data.hasSigil(this.id())) {
            return 0;
        }
        return this.matched.contains(data.getPactClass()) ? MATCHED_BONUS : BONUS;
    }

    public static float cooldownFactor(PactData data) {
        return 1 - RAHOVART.bonus(data);
    }

    public static float spiritFactor(PactData data) {
        return 1 - ASMODEUS.bonus(data);
    }

    public static float damageFactor(PactData data) {
        return 1 + AMALGALICH.bonus(data);
    }
}
