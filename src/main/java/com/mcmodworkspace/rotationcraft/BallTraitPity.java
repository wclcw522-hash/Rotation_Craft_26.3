package com.mcmodworkspace.rotationcraft;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/**
 * <b>通用的伪随机保底</b>（作者 2026-12-06 指定的可扩展架构）。
 *
 * <h2>它取代了什么</h2>
 * <p>原来保底记账是 {@code Map<UUID, int[]>}，数组<b>固定 32 格</b> ——
 * 词条一多就撞上限，而且「第几位代表哪个词条」这件事只能靠 {@code TRAIT_*} 位掩码隐式约定，
 * 加一条超出 32 的词条就会静默失效。</p>
 *
 * <p>现在键换成 <b>{@code String traitKey}</b>：想加多少词条就加多少，
 * 每个词条各自一条独立计数，互不影响。</p>
 *
 * <h2>规则（与原有口径完全一致，不许改）</h2>
 * <ul>
 *   <li>{@code chance <= 0} → 直接 {@code false}，<b>不碰计数</b>（没这条词条就不该污染它）；</li>
 *   <li>{@code chance >= 1} → 必中，<b>清空该 key 的计数</b>（必中不参与保底）；</li>
 *   <li>{@code 0 < chance < 1} → 若「连未中次数 + 1 >= 保底次数」则必中，否则按概率掷；</li>
 *   <li>命中清零、未中 +1；某实体所有计数都归零时整个 UUID 条目移除，避免长跑后无限增长。</li>
 * </ul>
 *
 * <p><b>保底次数</b>：{@code round(1 / p × 1.5)}，最小 1。
 * 例：25% → 6（连续 5 次没中就第 6 次必中）；50% → 3；75% → 2。</p>
 *
 * <p>⚠️ <b>只在服务端调用</b> —— 客户端球实体也会 tick，但它不是权威；
 * 两端各掷会把同一个计数器互相冲掉（2026-10-13 实测过：判定全跑在 Render thread、
 * 保底却永远攒不满）。</p>
 */
public final class BallTraitPity {

    /**
     * 键是「扔出这颗球的实体」的 UUID（玩家与怪物一视同仁），
     * 值是「词条 key → 连续未中次数」。
     */
    private static final Map<UUID, Map<String, Integer>> MISSES = new ConcurrentHashMap<>();

    private BallTraitPity() {
    }

    /** 保底次数：{@code round(1 / p × 1.5)}，最小 1。 */
    public static int pityLimit(double chance) {
        if (chance <= 0.0D) {
            return 1;
        }
        return Math.max(1, (int) Math.round(1.0D / chance * 1.5D));
    }

    /**
     * 掷一次「这条词条本趟生不生效」，并维护它自己的保底计数。
     *
     * @param owner    掷球的实体（用它做记账主键）；{@code null} 时走纯随机不记账
     * @param random   随机源（用实体自己的，保证可复现）
     * @param traitKey 词条唯一 id，见 {@link BallChanceTrait#id()}
     * @param chance   本次的实际概率
     * @return 本趟是否生效
     */
    public static boolean roll(Entity owner, RandomSource random, String traitKey, double chance) {
        chance = RotationCraftDebug.effectiveTraitChance(chance, RotationCraftDebug.isDebugMode());
        if (chance <= 0.0D) {
            return false;   // 没这条词条 / 被互斥压掉了 —— 连计数都不该碰
        }
        if (chance >= 1.0D) {
            // 必中：不参与保底，顺手把之前攒的未中计数清掉
            clearKey(owner, traitKey);
            return true;
        }

        Map<String, Integer> counters = owner == null
                ? null
                : MISSES.computeIfAbsent(owner.getUUID(), key -> new ConcurrentHashMap<>());
        int misses = counters == null ? 0 : counters.getOrDefault(traitKey, 0);

        boolean hit;
        if (counters != null && misses + 1 >= pityLimit(chance)) {
            hit = true;   // 保底：连续没够次数 → 这次必中
        } else {
            hit = random.nextDouble() < chance;
        }

        if (counters != null) {
            if (hit) {
                counters.remove(traitKey);
                if (counters.isEmpty()) {
                    MISSES.remove(owner.getUUID());
                }
            } else {
                counters.put(traitKey, misses + 1);
            }
        }
        RotationCraft.LOGGER.debug("[ball][保底] {} 概率={} 保底={} 连未中={} 本次={}",
                traitKey, chance, pityLimit(chance), misses, hit ? "触发" : "未中");
        return hit;
    }

    /** 清掉某实体在某个词条上的未中计数（命中 / 必中时用）。 */
    private static void clearKey(Entity owner, String traitKey) {
        if (owner == null) {
            return;
        }
        Map<String, Integer> counters = MISSES.get(owner.getUUID());
        if (counters == null) {
            return;
        }
        counters.remove(traitKey);
        if (counters.isEmpty()) {
            MISSES.remove(owner.getUUID());
        }
    }

    /** 资源重载 / 服务器切换时清空（由 {@code BallPhysicsCore.clearRuntimeCaches()} 统一调）。 */
    public static void clearRuntimeCaches() {
        MISSES.clear();
    }
}
