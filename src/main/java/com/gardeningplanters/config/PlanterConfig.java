package com.gardeningplanters.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class PlanterConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue BASE_GROWTH_TICKS;
    public static final ModConfigSpec.BooleanValue DAMAGE_TOOLS;
    public static final ModConfigSpec.DoubleValue MODDED_SEED_DROP_CHANCE;

    public static final ModConfigSpec.IntValue BASIC_MAX_ENERGY;
    public static final ModConfigSpec.DoubleValue BASIC_SPEED_MULT;
    public static final ModConfigSpec.IntValue BASIC_RF_PER_TICK;

    public static final ModConfigSpec.IntValue HARDENED_MAX_ENERGY;
    public static final ModConfigSpec.DoubleValue HARDENED_SPEED_MULT;
    public static final ModConfigSpec.IntValue HARDENED_RF_PER_TICK;

    public static final ModConfigSpec.IntValue REINFORCED_MAX_ENERGY;
    public static final ModConfigSpec.DoubleValue REINFORCED_SPEED_MULT;
    public static final ModConfigSpec.IntValue REINFORCED_RF_PER_TICK;

    public static final ModConfigSpec.IntValue RESONANT_MAX_ENERGY;
    public static final ModConfigSpec.DoubleValue RESONANT_SPEED_MULT;
    public static final ModConfigSpec.IntValue RESONANT_RF_PER_TICK;

    public static final ModConfigSpec.IntValue MEGA_MAX_ENERGY;
    public static final ModConfigSpec.DoubleValue MEGA_SPEED_MULT;
    public static final ModConfigSpec.IntValue MEGA_RF_PER_TICK;
    public static final ModConfigSpec.IntValue MEGA_CROP_CAPACITY;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.push("general");
        BASE_GROWTH_TICKS = b.comment("Base growth duration in ticks before tier/upgrade multipliers (20 ticks = 1 second)")
                .defineInRange("baseGrowthTicks", 1600, 40, 72000);
        DAMAGE_TOOLS = b.comment("Whether harvest tools take 1 durability damage per harvest cycle")
                .define("damageTools", true);
        MODDED_SEED_DROP_CHANCE = b.comment("Chance (0.0 to 1.0) for modded seed crops to drop an extra seed on harvest (default 0.01 = 1%)")
                .defineInRange("moddedSeedDropChance", 0.01, 0.0, 1.0);
        b.pop();

        b.push("tiers");
        BASIC_MAX_ENERGY = b.defineInRange("basicMaxEnergy", 10000, 1000, 10000000);
        BASIC_SPEED_MULT = b.defineInRange("basicSpeedMultiplier", 1.0, 0.1, 50.0);
        BASIC_RF_PER_TICK = b.defineInRange("basicEnergyPerTick", 50, 1, 100000);

        HARDENED_MAX_ENERGY = b.defineInRange("hardenedMaxEnergy", 25000, 1000, 10000000);
        HARDENED_SPEED_MULT = b.defineInRange("hardenedSpeedMultiplier", 1.5, 0.1, 50.0);
        HARDENED_RF_PER_TICK = b.defineInRange("hardenedEnergyPerTick", 75, 1, 100000);

        REINFORCED_MAX_ENERGY = b.defineInRange("reinforcedMaxEnergy", 60000, 1000, 10000000);
        REINFORCED_SPEED_MULT = b.defineInRange("reinforcedSpeedMultiplier", 2.25, 0.1, 50.0);
        REINFORCED_RF_PER_TICK = b.defineInRange("reinforcedEnergyPerTick", 110, 1, 100000);

        RESONANT_MAX_ENERGY = b.defineInRange("resonantMaxEnergy", 150000, 1000, 10000000);
        RESONANT_SPEED_MULT = b.defineInRange("resonantSpeedMultiplier", 3.5, 0.1, 50.0);
        RESONANT_RF_PER_TICK = b.defineInRange("resonantEnergyPerTick", 160, 1, 100000);
        b.pop();

        b.push("mega_planter");
        MEGA_MAX_ENERGY = b.comment("Maximum RF energy stored by the Mega Planter multiblock")
                .defineInRange("megaMaxEnergy", 10000000, 10000, 1000000000);
        MEGA_SPEED_MULT = b.comment("Base growth speed multiplier of the Mega Planter before upgrades (default 10.5 = 3x Resonant)")
                .defineInRange("megaSpeedMultiplier", 10.5, 0.1, 100.0);
        MEGA_RF_PER_TICK = b.comment("Base RF/t consumed per active crop slot in the Mega Planter before upgrades")
                .defineInRange("megaEnergyPerTick", 160, 1, 100000);
        MEGA_CROP_CAPACITY = b.comment("Maximum number of crop slots (1 to 27) that can actively grow simultaneously in the Mega Planter")
                .defineInRange("megaCropCapacity", 27, 1, 27);
        b.pop();

        SPEC = b.build();
    }
}
