package com.lycanitesmobs.core.item.equipment.features;

import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

public class EffectEquipmentFeature extends EquipmentFeature {
	/** The type of effect to apply. Can be fire or a potion effect name. **/
	protected String effectType;

	/** Controls what this effect targets, Can be: self or target. **/
	protected String effectTarget;

	/** The time (in ticks) that this feature adds to the weapon attack cooldown on use. **/
	protected int effectDuration = 0;

	/** The strength of the effect, 1 = amplifier 0, 2 = amplifier 1, etc. **/
	protected int effectStrength = 0;

	/** S202: if set, each trigger applies one effect picked at random from this list instead of effectType. **/
	protected java.util.List<String> effectPool = new java.util.ArrayList<>();


	@Override
	public void loadFromJSON(JsonObject json) {
		super.loadFromJSON(json);

		this.effectType = json.get("effectType").getAsString();

		this.effectTarget = json.get("effectTarget").getAsString();

		if(json.has("effectDuration"))
			this.effectDuration = json.get("effectDuration").getAsInt();

		if(json.has("effectStrength"))
			this.effectStrength = json.get("effectStrength").getAsInt();

		if(json.has("effectPool"))
			json.getAsJsonArray("effectPool").forEach(element -> this.effectPool.add(element.getAsString()));
	}

	@Override
	public MutableComponent getDescription(ItemStack itemStack, int level) {
		if(!this.isActive(itemStack, level)) {
			return null;
		}

		MutableComponent description = Component.translatable("equipment.feature." + this.featureType).append(" ").append(this.getEffectTypeName());
		if(this.effectStrength > 0) {
			description.append(" ").append(Component.translatable("entity.level")).append(" " + this.effectStrength);
		}
		if(!"self".equals(this.effectTarget) && this.effectDuration > 0) {
			description.append(" " + ((float)this.effectDuration / 20) + "s");
		}

		description.append(" (" + this.effectTarget + ")");

		return description;
	}

	@Override
	public MutableComponent getSummary(ItemStack itemStack, int level) {
		if(!this.isActive(itemStack, level)) {
			return null;
		}

		MutableComponent summary = this.getEffectTypeName();
		if(this.effectStrength > 0) {
			summary.append(" ").append(Component.translatable("entity.level")).append(" " + this.effectStrength);
		}
		if(!"self".equals(this.effectTarget) && this.effectDuration > 0) {
			summary.append(" " + ((float)this.effectDuration / 20) + "s");
		}

		summary.append(" (" + this.effectTarget + ")");

		return summary;
	}

	public MutableComponent getEffectTypeName() {
		if(!this.effectPool.isEmpty()) {
			return Component.translatable("equipment.feature.effect.random");
		}
		if("burning".equals(this.effectType)) {
			return Component.translatable("effect.burning");
		}
		// getOptional: unknown ids stay unknown (the effect registry isn't defaulted, but be explicit).
		MobEffect effect = BuiltInRegistries.MOB_EFFECT.getOptional(ResourceLocation.parse(this.effectType)).orElse(null);
		if(effect == null) {
			return Component.literal(this.effectType);
		}
		return effect.getDisplayName().copy();
	}

	/**
	 * Called when an entity is hit by equipment with this feature.
	 * @param itemStack The ItemStack being hit with.
	 * @param target The target entity being hit.
	 * @param attacker The entity using this item to hit.
	 */
	/** True if this effect buffs the attacker instead of the target. **/
	public boolean isSelfEffect() {
		return "self".equalsIgnoreCase(this.effectTarget);
	}

	/**
	 * True if a self buff is still running with more than a second left, so imprints don't keep it up permanently.
	 * Burning and unknown effects never count as active.
	 */
	public boolean isSelfEffectActive(LivingEntity attacker) {
		if (!this.isSelfEffect() || "burning".equalsIgnoreCase(this.effectType)) {
			return false;
		}
		var effect = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(this.effectType));
		if (effect.isEmpty()) {
			return false;
		}
		MobEffectInstance active = attacker.getEffect(effect.get());
		return active != null && active.getDuration() > 20;
	}

	public void onHitEntity(ItemStack itemStack, LivingEntity target, LivingEntity attacker) {
		if(target == null || attacker == null) {
			return;
		}

		LivingEntity effectTarget = target;
		if("self".equalsIgnoreCase(this.effectTarget)) {
			effectTarget = attacker;
		}

		String effectType = this.effectType;
		if(!this.effectPool.isEmpty()) {
			effectType = this.effectPool.get(attacker.getRandom().nextInt(this.effectPool.size()));
		}

		// Burning:
		if("burning".equalsIgnoreCase(effectType)) {
			effectTarget.igniteForSeconds(Math.round(((float)this.effectDuration) / 20));
			return;
		}

		// Potion Effects:
		// 1.21: registry holders, never Holder.direct (unregistered holders can't be saved - see PORT_PLAN 2026-09-27).
		var effect = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(effectType));
		if(effect.isPresent() && this.effectStrength > 0) {
			effectTarget.addEffect(new MobEffectInstance(effect.get(), this.effectDuration, this.effectStrength - 1));
		}
	}
}
