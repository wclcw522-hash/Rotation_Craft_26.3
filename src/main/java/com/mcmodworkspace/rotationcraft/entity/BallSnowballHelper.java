package com.mcmodworkspace.rotationcraft.entity;

import com.mcmodworkspace.rotationcraft.BallBehavior;
import com.mcmodworkspace.rotationcraft.BallExtraTraits;
import com.mcmodworkspace.rotationcraft.BallSnowballRoller;
import com.mcmodworkspace.rotationcraft.BallTraitConflicts;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * <b>【滚雪球 N】</b>（作者 2026-12-20 从 {@link BallPhysicsCore} 抽出，纯搬家）。
 *
 * <p>负责三件事：</p>
 * <ol>
 *   <li>子球显示成哪颗「随机雪球类球」（{@link #orbiterStack}）—— 随机但要稳定；</li>
 *   <li>子球伤害叠加到母球（{@link #bonusDamage}）；</li>
 *   <li>子球词条并入母球 profile（{@link #mergedProfile}），合并后再裁一次互斥。</li>
 * </ol>
 *
 * <p>状态（{@code snowballMerged} 缓存、{@code snowballRollEpoch}）仍留在
 * {@link BallPhysicsCore} 里 —— 本类是纯函数工具，不持有任何状态。</p>
 */
public final class BallSnowballHelper {

    private BallSnowballHelper() {
    }

    /**
     * 第 {@code index} 颗子球显示成哪颗「随机雪球类球」。
     *
     * <p>作者规格：「生成 4 个随机的雪球类球」。—— 随机，但要<b>稳定</b>：
     * 每刻重算都换一颗的话视觉上会闪烁，所以种子取母球的 UUID，
     * 同一颗母球的同一位置永远是同一颗子球。</p>
     *
     * @return 空栈 = 取不到雪球类球（这时该位置不显示）
     */
    static ItemStack orbiterStack(BallPhysicsCore ball, int index) {
        List<Item> pool = BallSnowballRoller.snowballBallPool();
        if (pool.isEmpty()) {
            return ItemStack.EMPTY;
        }
        // 用「母球 UUID + 序号」做种子，保证稳定不闪
        long seed = ball.getUUID().getMostSignificantBits()
                ^ (ball.getUUID().getLeastSignificantBits() * 31L)
                ^ (index * 0x9E3779B97F4A7C15L)
                ^ ((long) ball.snowballRollEpoch * 0xD6E8FEB86659FD93L);   // 【粘附】每刻重抽一轮（作者 2026-12-05）
        int pick = (int) Math.floorMod(seed, pool.size());
        return new ItemStack(pool.get(pick));
    }

    /** 4 颗子球的伤害总和（作者 2026-11-27：「子球的伤害值叠加到母球」） */
    static float bonusDamage(BallPhysicsCore ball) {
        int rolls = ball.snowballRolls();
        if (rolls <= 0) {
            return 0.0F;
        }
        float sum = 0.0F;
        for (int i = 0; i < rolls; i++) {
            ItemStack orb = orbiterStack(ball, i);
            if (!orb.isEmpty()) {
                sum += BallBehavior.profileFor(orb).damage();
            }
        }
        return sum;
    }

    /**
     * <b>叠加了子球词条的 profile</b>（作者 2026-11-27：「子球的……所有特殊词条
     * （【融化x】除外）叠加到母球」）。
     *
     * <p>合并口径沿用项目既有的六类规则：</p>
     * <ul>
     *   <li><b>数值类特性</b>（智慧 / 穿透 / 破坏王 / 招蜂引蝶 / 滚雪球）—— <b>相加</b></li>
     *   <li><b>其它特殊</b>（布尔 / 位开关）—— <b>取或</b></li>
     *   <li><b>阈值类</b>（引雷 / 熔融）—— <b>取最高</b>（不是叠加）</li>
     *   <li><b>【融化x】—— 按作者要求<b>不叠加</b>，保留母球自己的值</b></li>
     *   <li><b>伤害</b> —— 相加，由 {@link #bonusDamage} 在 {@code impactDamage} 里加</li>
     * </ul>
     *
     * <p>结果缓存在 {@code ball.snowballMerged} —— 子球是 UUID 稳定选定的，算一次就够。</p>
     */
    public static boolean hasMergeableSpecialTraits(BallBehavior.BallProfile sub) {
        return sub.flags() != 0 || sub.sense() != 0 || sub.wisdom() != 0 || sub.penetration() != 0
                || sub.breaker() != 0 || sub.beeCount() != 0 || sub.snowballRolls() != 0
                || sub.magnetic() || sub.kindness() || sub.conduction()
                || sub.shock() != 0 || sub.transpose() || sub.tidalSurge()
                || sub.loyalty() || sub.magnetRadius() > 0.0D
                || sub.transmuteChance() > 0.0F || sub.morphBlock() != null
                || sub.nurture() > 0.0D || sub.stickChance() > 0.0D
                || sub.thunderThreshold() > 0 || sub.moltenThreshold() > 0
                || sub.hellfireThreshold() > 0 || sub.ancientThreshold() > 0;
    }

    public static int mergeHellfire(int base, int sub) {
        return Math.max(0, base) + Math.max(0, sub);
    }

    public static int mergeAncientThreshold(int base, int sub) {
        return Math.max(Math.max(0, base), Math.max(0, sub));
    }

    static BallBehavior.BallProfile mergedProfile(BallPhysicsCore ball) {
        int rolls = ball.snowballRolls();
        if (rolls <= 0) {
            return ball.rawProfile();
        }
        if (ball.snowballMerged != null) {
            return ball.snowballMerged;
        }
        BallBehavior.BallProfile base = ball.rawProfile();
        for (int i = 0; i < rolls; i++) {
            ItemStack orb = orbiterStack(ball, i);
            if (orb.isEmpty()) {
                continue;
            }
            BallBehavior.BallProfile sub = BallBehavior.profileFor(orb);
if (!hasMergeableSpecialTraits(sub)) {
    continue;
}
            base = base
                    .withSense(base.sense() + sub.sense())
                    .withWisdom(base.wisdom() + sub.wisdom())
                    .withPenetration(base.penetration() + sub.penetration())
                    .withBreaker(base.breaker() + sub.breaker())
                    .withBeeCount(base.beeCount() + sub.beeCount())
                    .withSnowballRolls(base.snowballRolls() + sub.snowballRolls())
                    .withMagnet(base.magnetRadius() + sub.magnetRadius())
                    .withTransmute(base.transmuteChance() + sub.transmuteChance())
                    .withMagnetic(base.magnetic() || sub.magnetic())
                    .withKindness(base.kindness() || sub.kindness())
                    .withConduction(base.conduction() || sub.conduction())
                    .withShock(base.shock() + sub.shock())
                    .withTranspose(base.transpose() || sub.transpose())
                    .withTidalSurge(base.tidalSurge() || sub.tidalSurge())
                    // ⚠️ 发射器来源的球由 ball.isLoyaltyActive() 统一屏蔽【忠诚】（作者 2026-12-17）
                    .withLoyalty(base.loyalty() || sub.loyalty())
                    .withNurture(base.nurture() + sub.nurture())
                    // 【粘附】组合类：子球的概率也叠上来，封顶 1.0（与【滋养】同一口径）
                    .withStickChance(Math.min(1.0D, base.stickChance() + sub.stickChance()))
                    // 位开关：按位或
                    .withFlags(base.flags() | sub.flags())
                    // 阈值类取最高
                    .withThunder(Math.max(base.thunderThreshold(), sub.thunderThreshold()))
                    .withMolten(Math.max(base.moltenThreshold(), sub.moltenThreshold()))
                    .withHellfire(mergeHellfire(base.hellfireThreshold(), sub.hellfireThreshold()))
                    .withAncient(mergeAncientThreshold(base.ancientThreshold(), sub.ancientThreshold()));
            // 变形：母球没有才取子球的
            if (base.morphBlock() == null && sub.morphBlock() != null) {
                base = base.withMorph(sub.morphBlock());
            }
            // ⚠️ 【融化x】有意不合并 —— 作者明确「融化x 除外」
        }
        // ===== 合并完子球词条后再裁一次互斥（作者 2026-12-05）=====
        //
        // ⚠️ 必须在这里做，而不只是依赖 BallFragments.comboProfile 那一次 ——
        //    【滚雪球】的子球是**临时合并**进来的，它们可能带【智慧】【善良】
        //    【磁吸】【移形换位】，而这些本来会被母球的【粘附】压制。
        //    只在组合球那边裁一次，子球合并进来的就又漏回去了。
        BallBehavior.BallProfile effective = BallTraitConflicts
                .resolve(base, BallExtraTraits.isComboBall(ball.getItem()))
                .effective();
        if (effective != null) {
            base = effective;
        }
        ball.snowballMerged = base;
        return base;
    }
}
