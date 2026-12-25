package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;

/**
 * FLAG/字段 → TRAIT 位映射纯逻辑（不依赖实体类静态初始化，便于单测防漏）。
 */
public final class BallTraitMapping {

    private BallTraitMapping() {
    }

    public static boolean hasTrait(BallBehavior.BallProfile profile, int traitBit) {
        switch (traitBit) {
            case BallPhysicsCore.TRAIT_KINDNESS:
                return profile.kindness();
            case BallPhysicsCore.TRAIT_MORPH:
                return profile.morphBlock() != null;
            case BallPhysicsCore.TRAIT_CONDUCTION:
                return profile.conduction();
            case BallPhysicsCore.TRAIT_ILLUMINATE:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_ILLUMINATE);
            case BallPhysicsCore.TRAIT_LENS:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_LENS);
            case BallPhysicsCore.TRAIT_MAGIC:
            case BallPhysicsCore.TRAIT_MAGIC_RECOVER:
            case BallPhysicsCore.TRAIT_MAGIC_JACKPOT:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_MAGIC);
            case BallPhysicsCore.TRAIT_GOLD_SHINY:
                return profile.glint();
            case BallPhysicsCore.TRAIT_TRANSMUTE:
                return profile.transmuteChance() > 0.0F;
            case BallPhysicsCore.TRAIT_PULSE:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_PULSE);
            case BallPhysicsCore.TRAIT_MAGNET:
                return profile.hasMagnet();
            case BallPhysicsCore.TRAIT_MAGNETIC:
                return profile.hasMagnetic();
            case BallPhysicsCore.TRAIT_TRANSPOSE:
                return profile.transpose();
            case BallPhysicsCore.TRAIT_MONEY:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_MONEY);
            case BallPhysicsCore.TRAIT_SEAL:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_SEAL);
            case BallPhysicsCore.TRAIT_SPIKE:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_SPIKE);
            case BallPhysicsCore.TRAIT_SHRIEK:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_SHRIEK);
            case BallPhysicsCore.TRAIT_PIERCE:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_PIERCE);
            case BallPhysicsCore.TRAIT_TIDAL:
                return profile.tidalSurge();
            case BallPhysicsCore.TRAIT_LOOSE:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_LOOSE);
            case BallPhysicsCore.TRAIT_EVOCATION:
                return profile.hasEvocation();
            case BallPhysicsCore.TRAIT_DANDRUFF:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_DANDRUFF);
            case BallPhysicsCore.TRAIT_FLUORESCENCE:
                return profile.hasFlag(BallBehavior.BallProfile.FLAG_FLUORESCENCE);
            default:
                return false;
        }
    }
}