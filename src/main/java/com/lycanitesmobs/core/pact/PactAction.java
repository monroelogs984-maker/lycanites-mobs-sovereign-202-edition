package com.lycanitesmobs.core.pact;

import java.util.List;

/**
 * One step of a Pact ability. Abilities are short lists of these, run in order on the server (see Pacts.runAction).
 * Everything reuses existing Lycanites projectiles and effects, so classes feel like Lycanites magic.
 */
public sealed interface PactAction {
    /** Fire a Lycanites projectile from the caster: pattern "simple", "spread" or "ring". **/
    record Projectile(String name, String pattern, int count, int bonusDamage) implements PactAction {}

    /** Effects (and optional magic damage / knock-up) on every enemy within radius of the caster. **/
    record AreaEffect(double radius, float damage, double knockUp, List<Effect> effects) implements PactAction {}

    /** Effects on the caster. **/
    record SelfEffect(List<Effect> effects) implements PactAction {}

    /** Heal the caster and their tamed Lycanites creatures within radius, plus effects on all of them. **/
    record HealAllies(double radius, float amount, List<Effect> effects) implements PactAction {}

    /** Blink forward up to distance blocks along the look direction (stops before walls), then effects near the landing spot. **/
    record Dash(double distance, double landingRadius, List<Effect> landingEffects, int landingFireSeconds) implements PactAction {}

    /** Launch the caster forward and up. **/
    record Launch(double forward, double up) implements PactAction {}

    /** Pay health for power (never drops below 1 health). **/
    record HealthCost(float amount) implements PactAction {}

    /** Enemies near the caster forget them (stealth). **/
    record DropAggro(double radius) implements PactAction {}

    /** For ticks, the caster's melee hits apply these effects (see Pacts.onDamagePost). **/
    record Empower(int ticks, List<Effect> effects) implements PactAction {}

    /** Set enemies within radius of the caster on fire. **/
    record Ignite(double radius, int seconds) implements PactAction {}

    /** Effects on the caster's tamed Lycanites creatures within radius (Warlock pacts empower pets too). **/
    record PetEffect(double radius, List<Effect> effects) implements PactAction {}

    /** A mob effect by id ("minecraft:slowness", "lycanitesmobs:bleed"), duration in ticks, amplifier from 0. **/
    record Effect(String id, int ticks, int amplifier) {}

    static Effect fx(String id, int ticks, int amplifier) {
        return new Effect(id, ticks, amplifier);
    }
}
