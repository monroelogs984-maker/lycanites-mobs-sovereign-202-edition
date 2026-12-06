package com.lycanitesmobs.core.pact;

import java.util.List;

/**
 * A Pact ability: unlocked at a class level (level 4 = the ultimate, unlocked by completing a Pact Trial), costs spirit, has a cooldown in ticks, and runs its actions in order.
 * The display name and description are lang keys: pact.lycanitesmobs.ability.<id> and .description.
 */
public record PactAbility(String id, int level, int cooldown, int spirit, List<PactAction> actions) {
    public String nameKey() {
        return "pact.lycanitesmobs.ability." + this.id;
    }

    public boolean isUltimate() {
        return this.level >= 4;
    }

    public String descriptionKey() {
        return this.nameKey() + ".description";
    }
}
