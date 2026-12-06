package com.lycanitesmobs.core.pact;

import java.util.List;

/**
 * A Pact ability: unlocked at a class level, costs spirit, has a cooldown in ticks, and runs its actions in order.
 * The display name and description are lang keys: pact.lycanitesmobs.ability.<id> and .description.
 */
public record PactAbility(String id, int level, int cooldown, int spirit, List<PactAction> actions) {
    public String nameKey() {
        return "pact.lycanitesmobs.ability." + this.id;
    }

    public String descriptionKey() {
        return this.nameKey() + ".description";
    }
}
