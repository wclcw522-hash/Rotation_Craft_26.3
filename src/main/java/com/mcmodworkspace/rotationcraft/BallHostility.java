package com.mcmodworkspace.rotationcraft;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;

/**
 * 统一敌对判定（1.2.3.88）：原版/模组的 {@link Enemy} 之外，
 * 把测试假人模组 damage_tester 的 4 种假人也视为敌对生物。
 * 零硬依赖：绝不 import net.star1mp.damagetester.*，只按注册表 ID 匹配。
 */
public final class BallHostility {

    private BallHostility() {
    }

    /** 纯逻辑：是否为 damage_tester 命名空间下的假人实体 ID */
    public static boolean isDummyHostileId(Identifier id) {
        if (id == null) {
            return false;
        }
        if (!"damage_tester".equals(id.getNamespace())) {
            return false;
        }
        String path = id.getPath();
        return "damage_tester".equals(path)
                || "small_damage_tester".equals(path)
                || "hanging_damage_tester".equals(path)
                || "minecart_damage_tester".equals(path)
                || path.endsWith("damage_tester");
    }

    /** 实体是否算敌对：原版/模组 Enemy 接口，或 damage_tester 假人 */
    public static boolean isHostile(Entity entity) {
        if (entity == null) {
            return false;
        }
        if (entity instanceof Enemy) {
            return true;
        }
        return isDummyHostileId(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }
}