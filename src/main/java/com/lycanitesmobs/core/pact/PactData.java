package com.lycanitesmobs.core.pact;

import com.lycanitesmobs.LycanitesMobs;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * A player's Pact: their class, class experience (creature kills), ability cooldowns, whether the ultimate is unlocked
 * (Pact Trial) and the boss sigils they've bound. Saved with the player and kept on death. Cooldowns are stored as the
 * game time they end, so relogging doesn't reset them. Synced to the owning client for the HUD and Beastiary page.
 */
public class PactData {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, LycanitesMobs.MODID);
    public static final Supplier<AttachmentType<PactData>> PACT = ATTACHMENT_TYPES.register("pact", () -> AttachmentType.builder(holder -> new PactData())
            .serialize(new IAttachmentSerializer<CompoundTag, PactData>() {
                @Override
                public PactData read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
                    PactData data = new PactData();
                    data.read(tag);
                    return data;
                }

                @Override
                public CompoundTag write(PactData data, HolderLookup.Provider provider) {
                    return data.write();
                }
            })
            .copyOnDeath()
            .build());

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }

    public static PactData get(Player player) {
        return player.getData(PACT);
    }

    protected String classId = "";
    protected int experience = 0;
    protected final long[] cooldownEnds = new long[4];
    protected boolean ultimate = false;
    /** Bound boss sigils (boss names); these stay through class switches. **/
    protected final java.util.Set<String> sigils = new java.util.TreeSet<>();
    protected long empowerEnd = 0;
    protected int empowerAbility = -1;

    public PactClass getPactClass() {
        return PactClass.byId(this.classId);
    }

    /** Joins (or switches to) a class: experience, cooldowns and the ultimate start over. Sigils are kept. **/
    public void setPactClass(PactClass pactClass) {
        this.classId = pactClass == null ? "" : pactClass.id();
        this.experience = 0;
        this.ultimate = false;
        java.util.Arrays.fill(this.cooldownEnds, 0);
        this.empowerEnd = 0;
        this.empowerAbility = -1;
    }

    public int getExperience() {
        return this.experience;
    }

    public void setExperience(int experience) {
        this.experience = Math.max(0, experience);
    }

    /** Class level 1-3 from experience (0 without a class). **/
    public int getLevel() {
        if (this.getPactClass() == null) {
            return 0;
        }
        if (this.experience >= Pacts.level3Experience()) return 3;
        if (this.experience >= Pacts.level2Experience()) return 2;
        return 1;
    }

    public boolean hasUltimate() {
        return this.ultimate;
    }

    public void setUltimate(boolean ultimate) {
        this.ultimate = ultimate;
    }

    public boolean hasSigil(String boss) {
        return this.sigils.contains(boss);
    }

    public boolean addSigil(String boss) {
        return this.sigils.add(boss);
    }

    public java.util.Set<String> getSigils() {
        return java.util.Collections.unmodifiableSet(this.sigils);
    }

    /** True if the ability in this slot is unlocked: class level for slots 0-2, a completed Pact Trial for the ultimate. **/
    public boolean isUnlocked(PactAbility ability) {
        return ability.isUltimate() ? this.ultimate && this.getLevel() >= 3 : this.getLevel() >= ability.level();
    }

    public long getCooldownEnd(int slot) {
        return this.cooldownEnds[slot];
    }

    public void setCooldownEnd(int slot, long gameTime) {
        this.cooldownEnds[slot] = gameTime;
    }

    public void setEmpower(int abilitySlot, long endGameTime) {
        this.empowerAbility = abilitySlot;
        this.empowerEnd = endGameTime;
    }

    public long getEmpowerEnd() {
        return this.empowerEnd;
    }

    public int getEmpowerAbility() {
        return this.empowerAbility;
    }

    public void read(CompoundTag tag) {
        this.classId = tag.getString("Class");
        this.experience = tag.getInt("Experience");
        long[] cooldowns = tag.getLongArray("Cooldowns");
        for (int i = 0; i < Math.min(cooldowns.length, this.cooldownEnds.length); i++) {
            this.cooldownEnds[i] = cooldowns[i];
        }
        this.empowerEnd = tag.getLong("EmpowerEnd");
        this.empowerAbility = tag.contains("EmpowerAbility") ? tag.getInt("EmpowerAbility") : -1;
        this.ultimate = tag.getBoolean("Ultimate");
        this.sigils.clear();
        net.minecraft.nbt.ListTag sigilList = tag.getList("Sigils", net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < sigilList.size(); i++) {
            this.sigils.add(sigilList.getString(i));
        }
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Class", this.classId);
        tag.putInt("Experience", this.experience);
        tag.putLongArray("Cooldowns", this.cooldownEnds.clone());
        tag.putLong("EmpowerEnd", this.empowerEnd);
        tag.putInt("EmpowerAbility", this.empowerAbility);
        tag.putBoolean("Ultimate", this.ultimate);
        net.minecraft.nbt.ListTag sigilList = new net.minecraft.nbt.ListTag();
        for (String sigil : this.sigils) {
            sigilList.add(net.minecraft.nbt.StringTag.valueOf(sigil));
        }
        tag.put("Sigils", sigilList);
        return tag;
    }
}
