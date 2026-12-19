package com.lycanitesmobs.core.entity.spawner;

import com.lycanitesmobs.LycanitesMobs;
import com.lycanitesmobs.core.data.config.ConfigCreatureSpawning;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * S202: the spawn budget follows Scaling Health's area difficulty, so a new world starts with fewer wild
 * Lycanites and the full "few of everything" density arrives as difficulty climbs (and a little more at max).
 *
 * Multiplier: spawnBudgetDifficultyStart at difficulty 0, straight up to 1 at spawnBudgetDifficultyFull, then
 * straight on to spawnBudgetDifficultyTop at Scaling Health's max difficulty. 1 when the option is off, when
 * Scaling Health isn't installed, or if its API can't be found (logged once).
 *
 * Scaling Health is optional, so it is reached through method handles instead of a compile dependency.
 */
public final class DifficultyBudgetScale {

    private static boolean looked;
    private static MethodHandle areaDifficulty;   // SHDifficulty.areaDifficulty(Level, BlockPos) -> double
    private static MethodHandle maxValue;         // SHDifficulty.maxValue() -> double

    public static double factor(Level world, BlockPos pos) {
        ConfigCreatureSpawning config = ConfigCreatureSpawning.INSTANCE;
        if (config == null || !config.spawnBudgetDifficultyScaling.get() || !lookup()) {
            return 1;
        }
        double difficulty;
        double max;
        try {
            difficulty = (double) areaDifficulty.invokeExact(world, pos);
            max = (double) maxValue.invokeExact();
        } catch (Throwable t) {
            LycanitesMobs.LOGGER.warn("Spawn budget: Scaling Health difficulty lookup failed, budget not scaled: " + t);
            areaDifficulty = null;
            return 1;
        }
        double start = config.spawnBudgetDifficultyStart.get();
        double full = config.spawnBudgetDifficultyFull.get();
        double top = config.spawnBudgetDifficultyTop.get();
        if (difficulty <= full) {
            return Mth.lerp(Mth.clamp(difficulty / full, 0, 1), start, 1);
        }
        if (max <= full) {
            return top;
        }
        return Mth.lerp(Mth.clamp((difficulty - full) / (max - full), 0, 1), 1, top);
    }

    private static boolean lookup() {
        if (!looked) {
            looked = true;
            if (ModList.get().isLoaded("scalinghealth")) {
                try {
                    Class<?> sh = Class.forName("net.silentchaos512.scalinghealth.utils.config.SHDifficulty");
                    MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                    areaDifficulty = lookup.findStatic(sh, "areaDifficulty", MethodType.methodType(double.class, Level.class, BlockPos.class));
                    maxValue = lookup.findStatic(sh, "maxValue", MethodType.methodType(double.class));
                } catch (ReflectiveOperationException e) {
                    LycanitesMobs.LOGGER.warn("Spawn budget: Scaling Health API not found, budget not scaled: " + e);
                    areaDifficulty = null;
                }
            }
        }
        return areaDifficulty != null && maxValue != null;
    }

    private DifficultyBudgetScale() {
    }
}
