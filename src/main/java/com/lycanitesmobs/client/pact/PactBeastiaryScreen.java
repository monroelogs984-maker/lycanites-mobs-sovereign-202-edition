package com.lycanitesmobs.client.pact;

import com.lycanitesmobs.client.gui.screen.beastiary.BeastiaryScreen;
import com.lycanitesmobs.core.data.info.creature.CreatureInfo;
import com.lycanitesmobs.core.manager.CreatureManager;
import com.lycanitesmobs.core.pact.PactAbility;
import com.lycanitesmobs.core.pact.PactArmor;
import com.lycanitesmobs.core.pact.PactClass;
import com.lycanitesmobs.core.pact.PactData;
import com.lycanitesmobs.core.pact.PactSigils;
import com.lycanitesmobs.core.pact.Pacts;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Beastiary "Pact" page: the player's class, level and progress, abilities, sigils, set bonus and element matchups. **/
public class PactBeastiaryScreen extends BeastiaryScreen {
    public PactBeastiaryScreen(Player player) {
        super(player);
    }

    @Override
    public void renderForeground(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        super.renderForeground(g, mouseX, mouseY, partialTicks);
        PactData data = PactData.get(this.player);
        PactClass pactClass = data.getPactClass();

        if (pactClass == null) {
            this.drawHelper.drawStringWrapped(g, Component.translatable("gui.beastiary.pact.none").getString(), this.colRightX + 1, this.colRightY + 13, this.colRightWidth, 0xFFFFFF, true);
            return;
        }

        // Left column: class, level, progress, passive, set bonus, sigils.
        int x = this.colLeftX;
        int width = this.colLeftWidth;
        int y = this.colLeftY - 20;
        y = this.text(g, "§l" + Component.translatable(pactClass.nameKey()).getString(), x, y, width, 0xFF000000 | pactClass.color());
        String elements = String.join(", ", pactClass.elements().stream().map(PactBeastiaryScreen::capitalize).toList());
        y = this.text(g, Component.translatable("gui.beastiary.pact.elements", elements).getString(), x, y, width, 0xCC88FF);
        int level = data.getLevel();
        String progress = level >= 3 ? Component.translatable("gui.beastiary.pact.max").getString()
                : data.getExperience() + " / " + (level == 1 ? Pacts.level2Experience() : Pacts.level3Experience());
        y = this.text(g, Component.translatable("gui.beastiary.pact.level", level, progress).getString(), x, y, width, 0xFFFFFF);
        y = this.text(g, Component.translatable("gui.beastiary.pact.experience", elements).getString(), x, y, width, 0xAAAAAA);
        y += 4;
        y = this.text(g, "§6" + Component.translatable("pact.lycanitesmobs.tome.passive").getString() + "§r " + Component.translatable(pactClass.passiveKey()).getString(), x, y, width, 0xFFFFFF);
        y += 4;
        boolean fullSet = PactArmor.hasFullSet(this.player, pactClass);
        y = this.text(g, (fullSet ? "§a" : "§8") + Component.translatable("gui.beastiary.pact.set").getString() + " "
                + Component.translatable("pact.lycanitesmobs.armor.bonus." + pactClass.id()).getString(), x, y, width, 0xFFFFFF);
        y += 4;
        for (PactSigils sigil : PactSigils.values()) {
            float bonus = sigil.bonus(data);
            String line = Component.translatable("item.lycanitesmobs." + sigil.itemName()).getString() + ": "
                    + (bonus > 0 ? "§a" + Component.translatable("pact.lycanitesmobs.sigil." + sigil.id() + ".effect", Math.round(bonus * 100)).getString()
                    : "§8" + Component.translatable("gui.beastiary.pact.sigil_missing").getString());
            y = this.text(g, line, x, y, width, 0xFFFFFF);
        }

        // Right column: abilities, matchups, tameable elementals.
        x = this.colRightX + 1;
        width = this.colRightWidth;
        y = this.colRightY + 13;
        long now = this.player.level().getGameTime();
        for (int slot = 0; slot < 4; slot++) {
            PactAbility ability = pactClass.abilities().get(slot);
            boolean unlocked = data.isUnlocked(ability);
            String state;
            if (!unlocked) {
                state = "§8" + (ability.isUltimate() ? Component.translatable("gui.beastiary.pact.trial").getString()
                        : Component.translatable("gui.beastiary.pact.locked", ability.level()).getString());
            } else if (data.getCooldownEnd(slot) > now) {
                state = "§e" + Component.translatable("gui.beastiary.pact.cooldown", (data.getCooldownEnd(slot) - now + 19) / 20).getString();
            } else {
                state = "§a" + Component.translatable("gui.beastiary.pact.ready").getString();
            }
            String cost = Math.round(ability.spirit() * PactSigils.spiritFactor(data)) + " " + Component.translatable("gui.beastiary.pact.spirit").getString()
                    + ", " + Math.round(ability.cooldown() * PactSigils.cooldownFactor(data) / 20F) + "s";
            y = this.text(g, "§l" + Component.translatable(ability.nameKey()).getString() + "§r (" + cost + ") " + state, x, y, width, 0xFFFFFF);
            y = this.text(g, Component.translatable(ability.descriptionKey()).getString(), x + 6, y, width - 6, 0xAAAAAA);
        }
        y += 4;
        y = this.text(g, Component.translatable("gui.beastiary.pact.empower").getString(), x, y, width, 0xCC88FF);

        List<String> strong = new ArrayList<>();
        for (String element : List.of("order", "chaos", "aether", "shadow", "nether", "void", "fire", "lava", "water", "frost", "earth", "quake", "air", "arcane", "poison")) {
            if (!pactClass.hasElement(element) && Pacts.isOpposed(pactClass, element)) {
                strong.add(capitalize(element));
            }
        }
        y = this.text(g, Component.translatable("gui.beastiary.pact.strong", String.join(", ", strong), elements).getString(), x, y, width, 0xFFFFFF);

        List<String> tameable = new ArrayList<>();
        for (CreatureInfo info : CreatureManager.getInstance().getCreatures()) {
            if (!info.isTameable() && Pacts.canPactTame(this.player, info)) {
                tameable.add(info.getTitle().getString());
            }
        }
        if (!tameable.isEmpty()) {
            this.text(g, Component.translatable("gui.beastiary.pact.tameable", String.join(", ", tameable)).getString(), x, y, width, 0xFFFFFF);
        }
    }

    private int text(GuiGraphics g, String text, int x, int y, int width, int color) {
        this.drawHelper.drawStringWrapped(g, text, x, y, width, color, true);
        return y + this.drawHelper.getWordWrappedHeight(text, width) + 1;
    }

    private static String capitalize(String element) {
        return element.substring(0, 1).toUpperCase(Locale.ROOT) + element.substring(1);
    }

    @Override
    public MutableComponent getTitle() {
        return Component.translatable("gui.beastiary.pact");
    }
}
