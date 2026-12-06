package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.BallBehavior.BallProfile;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * <b>词条互斥表</b>（作者 2026-12-05 指定）。
 *
 * <h2>要解决什么</h2>
 * <p>有些词条放在一起会互相打架 —— 最典型的是【粘附】：它一吸附就不再飞行，
 * 那么「追踪目标」的【智慧】、「同阵营不伤」的【善良】、「拐弯追铁」的【磁吸】、
 * 「命中后换位」的【移形换位】全都失去了发生的前提。
 * 让它们继续在 tooltip 上写着「生效中」而代码根本不跑，是骗人。</p>
 *
 * <h2>这一层的职责</h2>
 * <p>把「谁压谁」集中成一张<b>声明式表</b>，并给出两个结果：</p>
 * <ul>
 *   <li>{@link ConflictResult#effective()} —— 所有被压制词条已经清零的 profile，
 *       <b>逻辑层用它</b>，于是「被划掉的词条」在代码里真的不会生效；</li>
 *   <li>{@link ConflictResult#suppressed()} —— 被压制的词条集合，
 *       <b>展示层用它</b>给对应词条名加删除线。</li>
 * </ul>
 *
 * <h2>⚠️ 单一事实源</h2>
 * <p>两边读的是同一次 {@link #resolve} 的返回值，所以不可能出现
 * 「Tooltip 划掉了但代码还在跑」或反过来。加新互斥只要往 {@link #RULES} 里加一行。</p>
 */
public final class BallTraitConflicts {

    private BallTraitConflicts() {
    }

    /** 参与互斥判断的词条。加新词条时在这里补一项即可。 */
    public enum TraitKey {
        /** 【粘附】—— 粘液球的组合类词条（本次新增） */
        STICK,
        /** 【智慧x】 */
        WISDOM,
        /** 【善良】 */
        KINDNESS,
        /** 【磁吸】 */
        MAGNET,
        /** 【移形换位】 */
        TRANSPOSE,
        /** 【穿透x】—— 回响球的尖啸用它决定「能穿过几个生物」 */
        PENETRATION
    }

    /**
     * 一条互斥规则：{@code winner} 生效时，{@code suppressed} 不生效。
     *
     * <p>⚠️ <b>顺序有意义</b>：规则按列表顺序结算，一旦某个 key 被更早的规则压制，
     * 它自己就<b>不能再压制别人</b>（被压制的词条本来就等于不存在）。</p>
     */
    public record ConflictRule(TraitKey winner, TraitKey suppressed) {
    }

    /**
     * 互斥表 —— 按顺序结算。
     *
     * <p>现行 5 条：</p>
     * <ul>
     *   <li>【粘附】压【智慧x】</li>
     *   <li>【粘附】压【善良】</li>
     *   <li>【粘附】压【磁吸】</li>
     *   <li>【粘附】压【移形换位】</li>
     *   <li>【智慧x】压【移形换位】</li>
     * </ul>
     */
    private static final List<ConflictRule> RULES = List.of(
            new ConflictRule(TraitKey.STICK, TraitKey.WISDOM),
            new ConflictRule(TraitKey.STICK, TraitKey.KINDNESS),
            new ConflictRule(TraitKey.STICK, TraitKey.MAGNET),
            new ConflictRule(TraitKey.STICK, TraitKey.TRANSPOSE),
            new ConflictRule(TraitKey.WISDOM, TraitKey.TRANSPOSE),
            // 【粘附】吸附后不再飞行，穿透自然失去意义（作者 2026-12-06）
            new ConflictRule(TraitKey.STICK, TraitKey.PENETRATION)
    );

    /**
     * 结算结果。
     *
     * @param effective  被压制词条已清零的 profile（逻辑层用这个）
     * @param suppressed 被压制的词条集合（展示层给它们加删除线）
     */
    public record ConflictResult(BallProfile effective, Set<TraitKey> suppressed) {
    }

    /**
     * 按互斥表结算一份 profile。
     *
     * @param rawProfile 未裁剪的原始 profile
     * @param isComboBall 这颗球是不是组合球 —— 组合类词条（如【粘附】）
     *                    只有在组合球上才算「已激活」
     * @return 裁剪后的 profile + 被压制的词条集合；没有任何互斥时原样返回
     */
    public static ConflictResult resolve(BallProfile rawProfile, boolean isComboBall) {
        if (rawProfile == null) {
            return new ConflictResult(null, Collections.emptySet());
        }

        Set<TraitKey> active = EnumSet.noneOf(TraitKey.class);
        Set<TraitKey> suppressed = EnumSet.noneOf(TraitKey.class);

        // ① 先算出「本来有哪些词条是激活的」
        if (isTraitActive(rawProfile, TraitKey.STICK, isComboBall)) {
            active.add(TraitKey.STICK);
        }
        if (isTraitActive(rawProfile, TraitKey.WISDOM, isComboBall)) {
            active.add(TraitKey.WISDOM);
        }
        if (isTraitActive(rawProfile, TraitKey.KINDNESS, isComboBall)) {
            active.add(TraitKey.KINDNESS);
        }
        if (isTraitActive(rawProfile, TraitKey.MAGNET, isComboBall)) {
            active.add(TraitKey.MAGNET);
        }
        if (isTraitActive(rawProfile, TraitKey.TRANSPOSE, isComboBall)) {
            active.add(TraitKey.TRANSPOSE);
        }
        if (isTraitActive(rawProfile, TraitKey.PENETRATION, isComboBall)) {
            active.add(TraitKey.PENETRATION);
        }

        // ② 按声明顺序结算 —— winner 必须「还活着」才谈得上压制别人
        for (ConflictRule rule : RULES) {
            if (!active.contains(rule.winner())) {
                continue;   // winner 没激活（或已被更早的规则压掉）
            }
            if (!active.contains(rule.suppressed())) {
                continue;   // 压根没这条词条
            }
            active.remove(rule.suppressed());
            suppressed.add(rule.suppressed());
        }

        if (suppressed.isEmpty()) {
            return new ConflictResult(rawProfile, Collections.emptySet());
        }

        // ③ 把被压制的词条在 profile 里清零
        BallProfile eff = rawProfile;
        for (TraitKey key : suppressed) {
            eff = clear(eff, key);
        }
        return new ConflictResult(eff, Collections.unmodifiableSet(suppressed));
    }

    /** 这条词条在这颗球上「算不算激活」。组合类词条要求是组合球。 */
    private static boolean isTraitActive(BallProfile profile, TraitKey key, boolean isComboBall) {
        return switch (key) {
            // ⚠️ 【粘附】是组合类词条 —— 完整粘液球上带着但未激活
            case STICK -> isComboBall && profile.hasStick();
            case WISDOM -> profile.wisdom() > 0;
            case KINDNESS -> profile.kindness();
            case MAGNET -> profile.magnetRadius() > 0.0D;
            case TRANSPOSE -> profile.transpose();
            case PENETRATION -> profile.hasPenetration();
        };
    }

    /** 把一条词条清零（BallProfile 只提供 withXxx，没有 withoutXxx）。 */
    private static BallProfile clear(BallProfile profile, TraitKey key) {
        return switch (key) {
            case STICK -> profile.withStickChance(BallBehavior.NOT_STICK);
            case WISDOM -> profile.withWisdom(0);
            case KINDNESS -> profile.withKindness(false);
            case MAGNET -> profile.withMagnet(BallBehavior.NOT_MAGNET);
            case TRANSPOSE -> profile.withTranspose(false);
            case PENETRATION -> profile.withPenetration(0);
        };
    }
}
