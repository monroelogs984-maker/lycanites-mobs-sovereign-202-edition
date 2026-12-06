package com.lycanitesmobs.client.pact;

import com.lycanitesmobs.client.manager.KeyManager;
import com.lycanitesmobs.core.item.consumable.entity.ChargeItem;
import com.lycanitesmobs.core.pact.PactAbility;
import com.lycanitesmobs.core.pact.PactClass;
import com.lycanitesmobs.core.pact.PactData;
import com.lycanitesmobs.core.pact.PactSigils;
import com.lycanitesmobs.core.pact.Pacts;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;

/**
 * Pact HUD: four small ability slots right of the hotbar, labelled with their keys. A slot darkens from the top while
 * on cooldown (with seconds left), is grey while locked, and gets a bright class-coloured frame when an element charge
 * in the offhand will empower the next cast. Only shown with a class.
 */
public class PactHud {
    private static final int SIZE = 16;
    private static final int GAP = 2;

    public static void render(GuiGraphics g, Player player, int screenWidth, int screenHeight) {
        PactData data = PactData.get(player);
        PactClass pactClass = data.getPactClass();
        if (pactClass == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        long now = player.level().getGameTime();
        boolean empowered = player.getOffhandItem().getItem() instanceof ChargeItem charge && Pacts.sharesElement(pactClass, charge.getElements());
        int color = 0xFF000000 | pactClass.color();
        KeyMapping[] keys = {KeyManager.pactAbility1, KeyManager.pactAbility2, KeyManager.pactAbility3, KeyManager.pactAbility4};

        int x0 = screenWidth / 2 + 91 + 8;
        int y = screenHeight - SIZE - 3;
        for (int slot = 0; slot < 4; slot++) {
            PactAbility ability = pactClass.abilities().get(slot);
            int x = x0 + slot * (SIZE + GAP);
            boolean unlocked = data.isUnlocked(ability);
            g.fill(x - 1, y - 1, x + SIZE + 1, y + SIZE + 1, empowered && unlocked ? color : 0xFF202020);
            g.fill(x, y, x + SIZE, y + SIZE, unlocked ? (0xC0000000 | (pactClass.color() >> 2 & 0x3F3F3F)) : 0xC0303030);

            long remaining = data.getCooldownEnd(slot) - now;
            if (unlocked && remaining > 0) {
                float total = Math.max(1, ability.cooldown() * PactSigils.cooldownFactor(data));
                int height = Math.round(SIZE * Math.min(1, remaining / total));
                g.fill(x, y, x + SIZE, y + height, 0xB0000000);
                String seconds = String.valueOf((remaining + 19) / 20);
                g.drawString(minecraft.font, seconds, x + (SIZE - minecraft.font.width(seconds)) / 2 + 1, y + 4, 0xFFFFFFFF, true);
            } else {
                String label = keys[slot].getTranslatedKeyMessage().getString();
                if (label.length() > 3) {
                    label = label.substring(0, 3);
                }
                g.pose().pushPose();
                g.pose().translate(x + SIZE / 2F, y + SIZE / 2F - 2.5F, 0);
                g.pose().scale(0.6F, 0.6F, 1);
                g.drawString(minecraft.font, label, -minecraft.font.width(label) / 2, 0, unlocked ? 0xFFFFFFFF : 0xFF707070, true);
                g.pose().popPose();
            }
        }
    }
}
