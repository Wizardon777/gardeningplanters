package com.gardeningplanters.block;

import com.gardeningplanters.config.PlanterConfig;

public enum PlanterTier {
    BASIC("basic", 10000, 1.0, 50),
    HARDENED("hardened", 25000, 1.5, 75),
    REINFORCED("reinforced", 60000, 2.25, 110),
    RESONANT("resonant", 150000, 3.5, 160);

    public final String id;
    public final int maxEnergy;
    public final double speedMultiplier;
    public final int baseEnergyPerTick;

    PlanterTier(String id, int maxEnergy, double speedMultiplier, int baseEnergyPerTick) {
        this.id = id;
        this.maxEnergy = maxEnergy;
        this.speedMultiplier = speedMultiplier;
        this.baseEnergyPerTick = baseEnergyPerTick;
    }

    public int getMaxEnergy() {
        try {
            return switch (this) {
                case BASIC -> PlanterConfig.BASIC_MAX_ENERGY.get();
                case HARDENED -> PlanterConfig.HARDENED_MAX_ENERGY.get();
                case REINFORCED -> PlanterConfig.REINFORCED_MAX_ENERGY.get();
                case RESONANT -> PlanterConfig.RESONANT_MAX_ENERGY.get();
            };
        } catch (IllegalStateException e) {
            return maxEnergy;
        }
    }

    public double getSpeedMultiplier() {
        try {
            return switch (this) {
                case BASIC -> PlanterConfig.BASIC_SPEED_MULT.get();
                case HARDENED -> PlanterConfig.HARDENED_SPEED_MULT.get();
                case REINFORCED -> PlanterConfig.REINFORCED_SPEED_MULT.get();
                case RESONANT -> PlanterConfig.RESONANT_SPEED_MULT.get();
            };
        } catch (IllegalStateException e) {
            return speedMultiplier;
        }
    }

    public int getBaseEnergyPerTick() {
        try {
            return switch (this) {
                case BASIC -> PlanterConfig.BASIC_RF_PER_TICK.get();
                case HARDENED -> PlanterConfig.HARDENED_RF_PER_TICK.get();
                case REINFORCED -> PlanterConfig.REINFORCED_RF_PER_TICK.get();
                case RESONANT -> PlanterConfig.RESONANT_RF_PER_TICK.get();
            };
        } catch (IllegalStateException e) {
            return baseEnergyPerTick;
        }
    }
}
