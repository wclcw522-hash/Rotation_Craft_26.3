package com.mcmodworkspace.rotationcraft;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 球的词条文本 —— <b>物品提示与径向菜单共用同一份生成逻辑</b>。
 *
 * <h2>两层显示（作者 2026-10-07 定的）</h2>
 * <ul>
 *   <li><b>常显</b>：只给词条名（{@code 【坚固3】}、{@code 【感应】} …）——
 *       提示清爽，一眼扫得完</li>
 *   <li><b>Shift 展开</b>：在词条下面<b>追加一行说明</b>（见 {@link Entry#detail()}）——
 *       机制细节收在这里，不占常显的位置</li>
 * </ul>
 *
 * <p>有些词条的常显文本本身带一句短描述（例如 {@code 【磁性】芜——吸走了}），
 * 那是刻意的：词条名之外只留一句调侃，正经解释仍然收在 Shift 里。</p>
 *
 * <h2>为什么单独抽出来</h2>
 * <p>径向菜单要显示「基础属性」和「特性」，那就不能把这条链抄第二份 ——
 * 抄出来的那份迟早和提示里对不上，而玩家会立刻发现两处说法不一致。</p>
 */
public final class BallTooltip {

    /** 词条归属：基础属性 / 特性 / 蓄力 */
    public enum Kind {
        BASIC,
        TRAIT,
        /**
         * 蓄力 —— 物品提示里照旧显示，但<b>径向菜单里不显示</b>：
         * 轮盘里挑的球都是拿弩打出去的，蓄力那条在那儿没有意义。
         */
        CHARGE
    }

/**
 * 一条词条。
 *
 * @param text       常显部分：词条名（可带数值），例如 {@code 【坚固3】}
 * @param kind       归属类别，径向菜单按它分层
 * @param extraLines 常显附加行（不受 Shift 控制）
 * @param details    只在<b>按住 Shift</b> 时追加显示的说明行；空列表表示这条没有说明
 */
public record Entry(Component text, Kind kind, List<Component> extraLines, List<Component> details) {

    /** 不带说明的词条 */
    public static Entry of(Component text, Kind kind) {
        return new Entry(text, kind, List.of(), List.of());
    }

    /** 带一行 Shift 说明的词条（旧调用兼容） */
    public static Entry of(Component text, Kind kind, Component detail) {
        return new Entry(text, kind, List.of(), detail == null ? List.of() : List.of(detail));
    }

    /** 带多行 Shift 说明的词条（旧调用兼容） */
    public static Entry of(Component text, Kind kind, List<Component> details) {
        return new Entry(text, kind, List.of(), details == null ? List.of() : List.copyOf(details));
    }

    /** 带常显附加行与 Shift 说明的词条 */
    public static Entry of(Component text, Kind kind, List<Component> extraLines, List<Component> details) {
        return new Entry(text, kind,
                extraLines == null ? List.of() : List.copyOf(extraLines),
                details == null ? List.of() : List.copyOf(details));
    }

    /** 向后兼容：首行说明；没有说明时返回 {@code null} */
    public Component detail() {
        return details.isEmpty() ? null : details.get(0);
    }
}

    private BallTooltip() {
    }

    /**
     * 把药水效果名渲染成原版那种颜色。
     *
     * <p>原版物品 tooltip 里，有益效果是蓝的、有害效果是红的 —— 这里照搬，
     * 所以「熔融物烧伤」（{@link net.minecraft.world.effect.MobEffectCategory#HARMFUL}）
     * 会以红色出现，一眼能看出是 debuff。</p>
     */
    private static Component effectName(MobEffect effect) {
        ChatFormatting color = switch (effect.getCategory()) {
            case HARMFUL -> ChatFormatting.RED;
            case BENEFICIAL -> ChatFormatting.BLUE;
            default -> ChatFormatting.GRAY;
        };
        return Component.translatable(effect.getDescriptionId()).withStyle(color);
    }

    /**
     * 效果名 + 时长，带上等级 —— 一级显示「震荡」、二级显示「震荡 II」。
     *
     * <p>名字必须取自 MobEffectInstance#getDisplayName()（它会把放大器渲染成罗马数字），
     * 不能取 effect.value() 的裸名字 —— 那样两级看起来一模一样，高护甲那一档就白写了
     * （作者 2026-10-13 报告）。</p>
     */
    private static Component effectWithDuration(net.minecraft.core.Holder<MobEffect> effect,
            int ticks, int amplifier) {
        MobEffectInstance instance = new MobEffectInstance(effect, ticks, amplifier);
        Component duration = MobEffectUtil.formatDuration(instance, 1.0F, 20.0F);
        return Component.translatable("tooltip.rotation_craft.effect_duration",
                effectNameWithLevel(effect.value(), amplifier), duration);
    }

    /**
     * 效果名 + 等级后缀 —— 一级「震荡」、二级「震荡 II」。
     *
     * <p>用原版现成的两个键拼：{@code potion.withAmplifier}（「%s %s」）与
     * {@code enchantment.level.N}（罗马数字）。这样不必依赖任何会随版本变动的 API。</p>
     */
    private static Component effectNameWithLevel(MobEffect effect, int amplifier) {
        Component name = effectName(effect);
        if (amplifier <= 0) {
            return name;
        }
        return Component.translatable("potion.withAmplifier", name,
                Component.translatable("enchantment.level." + (amplifier + 1)));
    }

    /**
     * 按物品现有的数据生成词条列表。
     *
     * <p>注意返回的是<b>全部</b>词条：常显的那些，以及只有展开时才该出现的机制细节。
     * 调用方负责决定哪些显示 —— {@link BallItem} 用 {@code detailed} 过滤，
     * 径向菜单则统一按「常显」处理。</p>
     *
     * @param stack    要看的球
     * @param detailed 是否展开（对应「按住 Shift」）
     */
    public static List<Entry> entries(ItemStack stack, boolean detailed) {
        // ===== 展示层要看**未裁剪**的 profile（作者 2026-12-05）=====
        //
        // {@code profileFor} 返回的是已经过 {@link BallTraitConflicts} 裁剪的 ——
        // 被互斥压制的词条已经清零，拿它就看不到「本来有这条、只是被划掉了」。
        // 所以这里取 raw，再自己结算一次：既是「单一事实源」（同一个 resolve），
        // 又保证「被划掉的 = 代码里真不生效的」。
        BallBehavior.BallProfile profile = BallBehavior.rawProfileFor(stack);
        boolean isCombo = BallExtraTraits.isComboBall(stack);
        BallTraitConflicts.ConflictResult conflict = BallTraitConflicts.resolve(profile, isCombo);
        java.util.Set<BallTraitConflicts.TraitKey> suppressed = conflict.suppressed();
        // 【粘附】是否真的激活：组合球 + 带标志 + 没被压制
        boolean stickActive = isCombo && profile.hasStick()
                && !suppressed.contains(BallTraitConflicts.TraitKey.STICK);
        List<Entry> out = new ArrayList<>();

        // 【基础伤害】—— 常显
        out.add(Entry.of(line("tooltip.rotation_craft.entry.damage", format(profile.damage())), Kind.BASIC));

        // 【重量】【初速度】【弹性】—— 机制细节，展开时才露出来
        if (detailed) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.weight", String.valueOf(profile.weight())),
                    Kind.BASIC));
            out.add(Entry.of(line("tooltip.rotation_craft.entry.velocity", format(profile.launchSpeed())),
                    Kind.BASIC));
            // 不坚固的球碰上就碎、根本不会反弹，弹性对它没有意义
            if (profile.isTough() && !stickActive) {
                out.add(Entry.of(line("tooltip.rotation_craft.entry.bounce", String.valueOf(profile.bounce())),
                        Kind.BASIC));
            }
        }

        // ===== 【粘附 N】—— 粘液球的**组合类**词条（作者 2026-12-05）=====
        //
        //   · <b>组合球（已激活）</b>：常显，N = 原【弹性】值；此时【弹性】行已隐藏
        //     （上面那个 if 带了 !stickActive）—— 因为球不再弹射，写「弹性 10」是误导
        //   · <b>完整球（未激活）</b>：常显但词条名划掉 —— 携带但不生效
        //
        // 判据与逻辑层同源：{@code BallTraitConflicts.resolve} 的 suppressed 集合。
        if (profile.hasStick()) {
            Component stickLine = line("tooltip.rotation_craft.entry.stick",
                    String.valueOf(Math.max(0, profile.bounce())));
            out.add(Entry.of(
                    stickActive ? stickLine : strikethroughTraitName(stickLine),
                    Kind.TRAIT));
        }

        // 【蓄力x】—— 取默认值时归进折叠组；被改成别的数值就常显。
        // 单独归成 CHARGE 一类：径向菜单会跳过它（球都是用弩打出去的）
        if (detailed || profile.chargeLevels() != BallBehavior.DEFAULT_CHARGE_LEVELS) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.charge", String.valueOf(profile.chargeLevels())),
                    Kind.CHARGE));
        }

        // 【坚固】/【坚固x】—— 有才显示
        if (profile.toughness() == BallBehavior.TOUGH_FOREVER) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.tough_forever"), Kind.TRAIT));
        } else if (profile.toughness() > 0) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.tough", String.valueOf(profile.toughness())),
                    Kind.TRAIT));
        }

        // 【融化x】—— 雪球类默认 200；说明只在 Shift 展开时出现
        if (profile.hasMelt()) {
            out.add(Entry.of(
                    line("tooltip.rotation_craft.entry.melt", String.valueOf(profile.meltThreshold())),
                    Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.melt", String.valueOf(profile.meltThreshold()))));
        }

        // 【磁吸】—— 空心铁球自有词条：飞行时把身边金属拽向自己。
        // ⚠️ 它和【磁性】**不是一回事**，别混、也别互相改名（作者 2026-10-07 纠正过）
        if (profile.hasMagnet()) {
            Component magnetLine = line("tooltip.rotation_craft.entry.magnet");
            out.add(Entry.of(suppressed.contains(BallTraitConflicts.TraitKey.MAGNET)
                    ? strikethroughTraitName(magnetLine) : magnetLine, Kind.TRAIT));
        }

        // 【磁性】—— 从【探寻】改来的词条：飞行途中会朝铁磁性目标偏航。
        // 判据走底层词条 hasMagnetic()，不硬编码物品。说明收在 Shift 里
        if (profile.hasMagnetic()) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.magnetic"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.magnetic")));
        }

        // 【熔融x】—— 空心铁球专属：热量攒够后击中目标会把它烫伤
        if (profile.hasMolten()) {
            out.add(Entry.of(
                    // ⚠️ entry 那一句里有两个占位符：%1$s 是**熔融阈值**（40 这种数字），
            //    %2$s 是**效果名+时长**。描述对调后两者挤到了同一行，
            //    必须分别给 %1$s / %2$s，否则「获得」后面也会显示成阈值数字
            //    （作者 2026-10-18 报的「描述越改越乱」就是这个）。
            line("tooltip.rotation_craft.entry.molten",
                    String.valueOf(profile.moltenThreshold()),
                    effectWithDuration(ModEffects.MOLTEN_BURN, Config.moltenBurnTicks(), 0)),
                    Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.molten")));
        }

        // 【变形】—— 金球
        if (profile.morphBlock() != null) {
            // 作者 2026-10-07 改的文本：常显是那句俏皮话，细则收在 Shift 里
            out.add(Entry.of(line("tooltip.rotation_craft.entry.morph"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.morph")));
        }

        // ===== 2.6.0 新增的五个词条（智慧 / 善良 / 导电 / 引雷 / 电击，作者 2026-10-07 指定）=====

        // 【智慧】—— 紫水晶球：发射后扫描并锁定最近的敌对目标
        // 【智慧N】—— N 是可追踪的次数（没写就是 1）
        if (profile.wisdom() > 0) {
            Component wisdomLine = Component.translatable("tooltip.rotation_craft.entry.wisdom", profile.wisdom());
            out.add(Entry.of(suppressed.contains(BallTraitConflicts.TraitKey.WISDOM)
                    ? strikethroughTraitName(wisdomLine) : wisdomLine,
                    Kind.TRAIT, line("tooltip.rotation_craft.desc.wisdom",
                            String.valueOf(profile.wisdom()))));
        }

        // 【善良】—— 不伤害友好与中立生物，碰到就反弹
        if (profile.kindness()) {
            Component kindnessLine = line("tooltip.rotation_craft.entry.kindness");
            out.add(Entry.of(suppressed.contains(BallTraitConflicts.TraitKey.KINDNESS)
                    ? strikethroughTraitName(kindnessLine) : kindnessLine, Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.kindness")));
        }

        // 【导电】—— 像避雷针一样吸引自然闪电
        if (profile.conduction()) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.conduction"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.conduction")));
        }

        // 【引雷x】—— 热量满后释放雷电
        if (profile.hasThunder()) {
            out.add(Entry.of(
                    line("tooltip.rotation_craft.entry.thunder",
                            String.valueOf(profile.thunderThreshold())),
                    Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.thunder")));
        }

        // 【电击】—— 直接伤害为闪电类型
        // 【电击N】—— 数值类特性（作者 2026-12-20 重做为弹射闪电链）
        if (profile.hasShock()) {
            out.add(Entry.of(
                    line("tooltip.rotation_craft.entry.shock",
                            String.valueOf(profile.shock())),
                    Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.shock",
                            String.valueOf(profile.shock()))));
        }

        // ===== 更早批次：金球 / 雪球-金粒自带的词条（渲染代码排在此处）=====

        // 【金光闪闪】—— 金球专属（这套猪灵行为整套都挂在金球上，所以直接认物品）
        if (BallBehavior.isGoldShiny(stack)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.gold_shiny"), Kind.TRAIT));
        }

        // 【点金】—— 雪球-金粒
        if (profile.transmuteChance() > BallBehavior.NOT_TRANSMUTE) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.transmute"), Kind.TRAIT));
        }

        // ===== 3.0.0（0.3.4.0）新增的六个词条 =====

        // 【穿透x】—— 自带穿透，能连着打穿 x 个目标
        if (profile.hasPenetration()) {
            Component pierceLine = line("tooltip.rotation_craft.entry.penetration",
                    String.valueOf(profile.penetration()));
            out.add(Entry.of(
                    suppressed.contains(BallTraitConflicts.TraitKey.PENETRATION)
                            ? strikethroughTraitName(pierceLine) : pierceLine,
                    Kind.TRAIT));
        }

        // 【脉冲】—— 红石球：命中时让周围金属目标晕头转向。
        //
        // ⚠️ 效果名与时长**走原版药水格式**（作者 2026-10-10 指定）——
        //    和【熔融x】一个做法：名字带效果颜色、时长自动按 tick 速率格式化成 mm:ss，
        //    而不是在 lang 里写死「（00:03）」（那种写法时长一改就对不上）。
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_PULSE)) {
            // ⚠️ 描述对调后，**带效果名/时长的那句现在在常显行**（author 2026-10-18），
            //    所以两个参数也必须跟着搬到 entry 这边 —— 否则占位符没东西可填，
            //    会原样显示成 %1$s / %2$s（作者报的「效果名与时长被百分号取代」就是这个）。
            out.add(Entry.of(
                    Component.translatable("tooltip.rotation_craft.entry.pulse",
                            effectWithDuration(ModEffects.SHOCK, Config.pulseDurationBase(), 0),
                            effectWithDuration(ModEffects.SHOCK, Config.pulseDurationStrong(), RedstonePulse.AMPLIFIER_STRONG)),
                    Kind.TRAIT));
        }

        // 【照明】—— 雪球-红石：下方四棱锥区域内的生物被染色发光
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_ILLUMINATE)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.illuminate"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.illuminate")));
        }

        // 【破坏王x】—— 钻石球：能砸碎 x 个方块
        if (profile.hasBreaker()) {
            out.add(Entry.of(
                    line("tooltip.rotation_craft.entry.breaker", String.valueOf(profile.breaker())),
                    Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.breaker", String.valueOf(profile.breaker()))));
        }

        // 【透镜】—— 钻石球：白天晴天时给下方持续积热
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_LENS)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.lens"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.lens")));
        }

        // 【魔法】—— 青金石球：命中随机 debuff / 回收随机 buff / 0.1% 大奖
        //
        // 大奖的【不灭】走**原版药水格式**（和上面【脉冲】一个做法）——
        // 名字带效果颜色、时长自动按 tick 速率格式化成 mm:ss，
        // 而不是在 lang 里写死「（01:00）」（那样时长一改就对不上）。
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_MAGIC)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.magic"), Kind.TRAIT,
                    Component.translatable("tooltip.rotation_craft.desc.magic",
                            effectWithDuration(ModEffects.IMMORTAL, Config.immortalRewardTicks(), 0))));
        }

        // 【移形换位】—— 末影珍珠（含带它的组合球）：
        // 作为弹药击中其它生物时与它换位。词条名走常显、说明只在 Shift 展开时出现，
        // 和上面【照明】【透镜】一个做法。
        if (profile.transpose()) {
            Component transposeLine = line("tooltip.rotation_craft.entry.transpose");
            out.add(Entry.of(suppressed.contains(BallTraitConflicts.TraitKey.TRANSPOSE)
                    ? strikethroughTraitName(transposeLine) : transposeLine, Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.transpose")));
        }

        // 【潮涌】—— 潮汐球：入水后不受重力、速度 ×3，并环绕激流的纹理特效
        if (profile.tidalSurge()) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.tidal_surge"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.tidal_surge")));
        }

        // 【忠诚】—— 潮汐球：永远带忠诚附魔，且不会被任何生物捡走
        if (profile.loyalty()) {
            // 原常显只有「【忠诚】」⇒ shift 里不再留那一行（作者 2026-10-18）
            out.add(Entry.of(line("tooltip.rotation_craft.entry.loyalty"), Kind.TRAIT));
        }

        // ===== 更早批次：【感应】自 2.0.0 起就有（渲染代码排在此处）=====

        // 【感应】—— 底层词条，不带数字即 1 级（【感应】与【感应1】是一回事）；
        // 说明只在 Shift 展开时出现
        if (profile.hasSense()) {
            Component text = profile.sense() == BallBehavior.DEFAULT_SENSE_LEVEL
                    ? line("tooltip.rotation_craft.entry.sense_plain")
                    : line("tooltip.rotation_craft.entry.sense", String.valueOf(profile.sense()));
            // 原常显只有「【感应x】」⇒ shift 里不再留那一行（作者 2026-10-18）
            out.add(Entry.of(text, Kind.TRAIT));
        }

        // ===== 第十三批重做（作者 2026-10-15）=====

        // 【敛财】—— 绿宝石球（「其它特殊」类）：击中时给被击中者挂【腰缠万贯】。
        // 常显是那句调侃，说明收在 Shift 里；说明里的效果名与时长走**原版药水格式**
        // （名字带效果颜色、时长是「00:10」那种写法）。
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_MONEY)) {
            // 同上：带效果名/时长的那句搬到常显行了，参数也跟着搬。
            out.add(Entry.of(
                    Component.translatable("tooltip.rotation_craft.entry.money",
                            effectWithDuration(ModEffects.MONEY, Config.moneyTicks(),
                                    MoneyEffect.MAX_AMPLIFIER)),
                    Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.money")));
        }

        // 【尖刺】—— 滴水石球（「其它特殊」类）：击中 / 碰撞 / 破碎时射出 8 枚滴水石锥
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_SPIKE)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.spike"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.spike")));
        }

        // 【封印】—— 符箓球（「其它特殊」类）：封玩家快捷栏 / 封怪物攻击并打掉它手里的球
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_SEAL)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.seal"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.seal")));
        }
        // 【尖啸】【穿甲】—— 回响球那两条（作者 2026-10-16）
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_SHRIEK)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.shriek"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.shriek")));
        }
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_PIERCE)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.pierce"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.pierce")));
        }

        // 【逆流】—— 逆流球（作者 2026-12-18）：双行描述，第二行彩虹色倒计时
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_INVERT)) {
            int invertSeconds = Math.max(1, Config.invertDurationTicks() / 20);
            Component mainLine = line("tooltip.rotation_craft.entry.invert");
            Component warningLine = rainbowText(Component.translatable(
                    "tooltip.rotation_craft.entry.invert.warning",
                    String.valueOf(invertSeconds)).getString());
            out.add(Entry.of(mainLine, Kind.TRAIT, List.of(warningLine), List.of()));
        }

        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_LOOSE)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.loose"), Kind.TRAIT));
        }
        if (profile.hasHellfire()) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.hellfire", String.valueOf(profile.hellfireThreshold())), Kind.TRAIT));
        }
        if (profile.hasEvocation()) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.evocation"), Kind.TRAIT));
        }
        if (profile.hasHeatResistant()) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.heat_resistant"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.heat_resistant")));
        }
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_DANDRUFF)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.dandruff"), Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.dandruff")));
        }
        if (profile.hasFlag(BallBehavior.BallProfile.FLAG_FLUORESCENCE)) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.fluorescence"), Kind.TRAIT));
        }

        if (profile.hasAncient()) {
Component text = line("tooltip.rotation_craft.entry.ancient",
String.valueOf(profile.ancientThreshold()),
effectWithDuration(ModEffects.ANCIENT, Config.ancientDurationTicks(), 0));
out.add(Entry.of(text, Kind.TRAIT));
}

// 【招蜂引蝶N】—— 蜜饯球（**数值类特性**）：击中时召唤 N 只蜜蜂
        // （血量走常量 BallExtraTraits.BEE_HEALTH，别在文案里写死）
        if (profile.hasBees()) {
            out.add(Entry.of(
                    line("tooltip.rotation_craft.entry.bees", String.valueOf(profile.beeCount())),
                    Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.bees", String.valueOf(profile.beeCount()),
                            BallExtraTraits.beeHealthText())));
        }

        // 【滚雪球N】—— 冰球（**数值类特性**）：掷出后生成 N 颗雪球类子球绕母球转
        if (profile.snowballRolls() > 0) {
            out.add(Entry.of(
                    line("tooltip.rotation_craft.entry.snowball_rolls", String.valueOf(profile.snowballRolls())),
                    Kind.TRAIT,
                    line("tooltip.rotation_craft.desc.snowball_rolls", String.valueOf(profile.snowballRolls()))));
        }

        // 【滋养】—— 蜜饯球的**组合类**特性词条（作者 2026-10-15 定稿的新类别）：
        //
        //   · <b>完整球</b>：携带但**不生效** —— 只在 Shift 折叠信息里露一行「（当前未生效）…」
        //   · <b>组合球</b>：它才是生效的那一份 —— 常显出现
        //
        // 注意这里的显示门槛与「生效门槛」用的是同一个判据（是不是组合球），
        // 所以不会出现「显示了却不生效」或反过来的情况。
        // 【滋养】—— 蜜饯球的**组合类**特性词条（作者 2026-10-15 定稿，2026-12-05 改展示规范）
        //
        // ⚠️ <b>组合类词条一律「常显」</b>：不再藏进 Shift 折叠里。
        //   · 未激活（完整球 / 没进组合球）—— 词条名加删除线，表示「携带但不生效」
        //   · 已激活（组合球上且没被互斥压制）—— 正常显示
        //
        // 判据与逻辑层同源（{@code BallTraitConflicts.resolve} ＋ isComboBall），
        // 所以不会出现「划掉了却在生效」或反过来。
        if (profile.hasNurture()) {
            Component nurtureLine = line("tooltip.rotation_craft.entry.nurture",
                    effectWithDuration(net.minecraft.world.effect.MobEffects.REGENERATION,
                            Config.nurtureTicks(), 0));
            out.add(Entry.of(
                    isCombo ? nurtureLine : strikethroughTraitName(nurtureLine),
                    Kind.TRAIT));
        }

        if (profile.hasTrample()) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.trample"), Kind.TRAIT));
        }
        if (profile.hasHeavy()) {
            out.add(Entry.of(line("tooltip.rotation_craft.entry.heavy"), Kind.TRAIT));
        }

        return out;
    }

    /**
     * 单条词条的完整渲染行：词条名 → 常显附加行（extraLines）→ 按住 Shift 时的缩进说明行（details）。
     */
    public static List<Component> renderLines(Entry entry, boolean shift) {
        List<Component> lines = new ArrayList<>();
        lines.add(entry.text());
        lines.addAll(entry.extraLines());
        if (shift) {
            for (Component detailLine : entry.details()) {
                lines.add(Component.literal("  ").append(detailLine));
            }
        }
        return lines;
    }
    /**
     * 取词条的「名字部分」—— 也就是<b>译文里第一个 {@code 】} 之前（含它）</b>的那一段。
     *
     * <p>径向菜单里一排格子放不下整句说明，用这个办法把「只显示中括号」做成一件事 ——
     * 以后加新词条也不用回来改这里。</p>
     */
    public static String nameOf(Component entry) {
        String text = entry.getString();
        // ⚠️ 中英双语的括号不一样（作者 2026-12-07 修）：中文是【…】，英文是 […]。
        //    只找 】 的话，英文端返回整个字符串 —— 径向菜单里塞不下、删除线也会划掉整句。
        int end = text.indexOf('】');
        if (end < 0) {
            end = text.indexOf(']');   // 英文端兜底
        }
        return end >= 0 ? text.substring(0, end + 1) : text;
    }

    /**
     * <b>给词条名加删除线</b> —— 表示「这条词条携带但不生效」（作者 2026-12-05）。
     *
     * <p>只划 {@code 【…】} 那一段，后面的说明文字保持可读 —— 整条划掉会看不清是什么词条。</p>
     *
     * <p>两个调用场景，共用同一份实现：</p>
     * <ul>
     *   <li>组合类词条<b>未激活</b>（完整粘液球的【粘附】、完整蜜饯球的【滋养】）；</li>
     *   <li>被 {@link BallTraitConflicts} <b>互斥压制</b>的词条（Tooltip 要如实反映代码里不生效）。</li>
     * </ul>
     */
    public static Component strikethroughTraitName(Component entry) {
        String text = entry.getString();
        // 同 nameOf：英文端用 ]（作者 2026-12-07 修）
        int end = text.indexOf('】');
        if (end < 0) {
            end = text.indexOf(']');
        }
        if (end < 0) {
            return entry.copy().withStyle(ChatFormatting.STRIKETHROUGH, ChatFormatting.DARK_GRAY);
        }
        Component name = Component.literal(text.substring(0, end + 1))
                .withStyle(ChatFormatting.STRIKETHROUGH, ChatFormatting.DARK_GRAY);
        String rest = text.substring(end + 1);
        if (rest.isEmpty()) {
            return name;
        }
        return name.copy().append(Component.literal(rest).withStyle(ChatFormatting.DARK_GRAY));
    }

    /** 统一词条外观：浅灰小字 */
    public static Component line(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.GRAY);
    }

    /** 动态彩虹色文本（取当前时间） */
    public static Component rainbowText(String text) {
        return rainbowText(text, System.currentTimeMillis());
    }

    /**
     * 动态彩虹色文本：按 Unicode 码点逐字符计算 HSV→RGB 颜色，随 {@code millis} 平滑滚动。
     * 不依赖任何客户端类，专用服可安全调用。
     */
    public static Component rainbowText(String text, long millis) {
        MutableComponent result = Component.empty();
        if (text == null || text.isEmpty()) {
            return result;
        }
        int index = 0;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            double hue = positiveMod((millis / 1500.0D) - index * 0.11D, 1.0D);
            int rgb = Mth.hsvToRgb((float) hue, 0.85F, 1.0F);
            result.append(Component.literal(new String(Character.toChars(cp)))
                    .withStyle(Style.EMPTY.withColor(rgb)));
            index++;
        }
        return result;
    }

    private static double positiveMod(double value, double mod) {
        double r = value % mod;
        return r < 0.0D ? r + mod : r;
    }

    /** 数值显示：整数就不带小数点（3.0 → "3"，2.5 → "2.5"） */
    public static String format(float value) {
        if (value == Math.round(value)) {
            return String.valueOf((int) value);
        }
        return String.valueOf(value);
    }
}
