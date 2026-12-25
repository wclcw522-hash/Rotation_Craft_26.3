package com.mcmodworkspace.rotationcraft;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import java.util.function.Consumer;

/**
 * 球类物品 —— 所有 {@code #rotation_craft:balls} 里的自定义球都用这个类。
 *
 * <h2>「不可回收」是怎么来的</h2>
 * 弩在装填/发射时会往<b>被消耗的弹药</b>上打一个 {@code minecraft:intangible_projectile} 标记，
 * 含义是「这东西是射出去的、别当普通物品回收」，会把物品显示成
 * {@code item.intangible}（中文「不可回收」）。
 *
 * <p>而两个物品要叠成一堆，必须 <b>id 与全部数据组件完全一致</b> ——
 * 多出这一个组件，捡回来的球就再也叠不进普通球堆了。</p>
 *
 * <p>原版箭躲过这一劫是因为 {@code AbstractArrow} 在自己的构造里主动把它移除了。
 * 我们的球<b>可以被捡回来</b>，所以同样必须洗掉，见 {@link #stripIntangible(ItemStack)}。</p>
 *
 * <h2>全局耐久（自定义组件 + 原版 / NeoForge 耐久接口）</h2>
 * 球的耐久是「还能承受几次碰撞」，记在 {@link ModComponents#TOUGHNESS_LEFT} 上，
 * <b>不用</b>原版的 {@code MAX_DAMAGE} / {@code DAMAGE} —— 因为 MC 禁止
 * 「有耐久 + 可堆叠」共存（详见 {@link ModComponents} 的说明）。
 *
 * <p>2026-12-16 起改为覆写 NeoForge 的 {@code Item} 耐久钩子（getMaxDamage / getDamage /
 * setDamage / isDamaged），原版耐久条与 F3+H 由原版 {@code Item} 默认实现自动绘制 ——
 * 不再手绘耐久条（isBarVisible / getBarWidth / getBarColor 已删除）。</p>
 */
public class BallItem extends Item {



    public BallItem(Properties properties) {
        super(properties);
    }

    @Override
public boolean isFoil(ItemStack stack) {
    return BallEvocation.isEnchantedBookMode(stack) || super.isFoil(stack);
}

@Override
public int getMaxStackSize(ItemStack stack) {
        if (BallBehavior.profileFor(stack).hasFlag(BallBehavior.BallProfile.FLAG_INVERT)) {
            return 1;
        }
        return super.getMaxStackSize(stack);
    }

    /**
     * 洗掉弩留下的 {@code intangible_projectile}（「不可回收」）标记。
     *
     * @return 是否确实清掉了东西
     */
    public static boolean stripIntangible(ItemStack stack) {
        if (stack.has(DataComponents.INTANGIBLE_PROJECTILE)) {
            stack.remove(DataComponents.INTANGIBLE_PROJECTILE);
            return true;
        }
        return false;
    }

    /**
     * 从物品读出「还能承受几次碰撞」。
     *
     * <p>有自定义组件就以组件为准（这就是「全局耐久」：扔出去弹掉几点，
     * 捡回来继续用同一份耐久）；<b>没有组件即为满耐久</b>，
     * 回落到 {@link BallBehavior} 里配置的值。</p>
     */
    public static int remainingToughness(ItemStack stack, int fallback) {
        Integer left = stack.get(ModComponents.TOUGHNESS_LEFT.get());
        return left != null ? Math.max(0, left) : fallback;
    }

    /**
     * 把实体的剩余耐久写回物品（捡回时用），直接修改并返回同一份物品堆。
     *
     * <p>写满耐久时会把组件<b>移除</b>，让「刚合成的球」与「捡回来的满耐久球」
     * 保持完全一致的组件、可以叠成一堆。</p>
     */
    /** 切割门槛 —— 耐久必须 ≥ 80%（作者 2026-10-13 指定） */
    public static final float CUT_TOUGHNESS_RATIO = 0.80F;

    /**
     * 这颗球现在能不能被切石机切开。
     *
     * <p><b>规则</b>（作者 2026-10-13）：<b>任何球只有耐久 ≥ 80% 才能切割</b>。</p>
     *
     * <p>口径与耐久条的百分比完全一致（见 {@code getDurabilityBar}）：
     * 上限取 {@code profile.toughness()}，剩余取 {@code TOUGHNESS_LEFT} 组件。</p>
     *
     * <p>⚠️ <b>「不坚固」的球（{@code toughness <= 0}）视为满耐久，可以切</b> ——
     * 作者 2026-10-15 明确：「这种碰到就碎也能切啊，视为满耐久，你像末影珍珠不就是吗」。
     * 它们压根没有耐久条可掉，80% 那条约束对它们没有意义。
     * 这里原先直接返回 {@code false} 是写错了：末影珍珠、蜜饯球、符箓球这些
     * 明明在 {@link BallFragments#sources()} 里、本该切得动，却被这道门槛挡在切石机外
     * （蜜饯球的【滋养】是**组合类**词条，切不动就等于整条机制拿不到）。</p>
     *
     * <p>{@code TOUGH_FOREVER}（{@code -1}，「坚固」无后缀那种永不碎裂）经
     * {@code Math.max(0, …)} 抬平后同样落进这一档 —— 永不碎自然也是满耐久。</p>
     */
    public static boolean canBeCut(ItemStack stack) {
        int max = Math.max(0, BallBehavior.profileFor(stack).toughness());
        if (max <= 0) {
            return true;   // 不坚固（含 TOUGH_FOREVER）：视为满耐久
        }
        int left = Math.min(remainingToughness(stack, max), max);
        return left >= Math.ceil(max * Config.cutToughnessRatio());
    }

    public static ItemStack applyToughness(ItemStack stack, int remaining) {
        int max = maxToughness(stack);
        if (max <= 0 || remaining >= max) {
            stack.remove(ModComponents.TOUGHNESS_LEFT.get());
            return stack;
        }
        // 作者 2026-12-16：坚固球（max > 0）的受损值最低钳到 1 —— 写 0 会被下次投掷当成
        // NOT_TOUGH（「不坚固」哨兵）⇒ 一碰就碎且不结算伤害。真正耗尽由调用方销毁物品。
        int value = Math.max(1, remaining);
        stack.set(ModComponents.TOUGHNESS_LEFT.get(), value);
        return stack;
    }

    /** 坚固值即耐久上限；永久坚固（-1）与不坚固（0）都返回 0，表示没有耐久条 */
    private static int maxToughness(ItemStack stack) {
        return Math.max(0, BallBehavior.profileFor(stack).toughness());
    }

    // ===== 名称与物品介绍 =====

    /**
     * 雪球命名格式开关（保留旧格式以便随时切回）。
     *
     * <p>{@code true}（默认）= <b>新格式「雪球-材料」</b>：生存与创造都显示完整名字。<br>
     * {@code false} = <b>旧格式「雪球？（材料）」</b>：创造模式显示全名，生存只显示「雪球？」。</p>
     *
     * <p>两套翻译键都留在语言文件里（新格式用基础键，旧格式用 {@code .old} 与
     * {@code .old.short}），翻这个开关就能来回切。</p>
     */
    public static boolean snowballNewNaming = true;

    /**
     * 物品名称。
     *
     * <p>新格式直接走基础翻译键（<b>「雪球-碎石」</b>），所以生存与创造完全一致；
     * 旧格式则沿用「创造看全名、生存看短线」的老规矩。</p>
     *
     * <p>只在客户端能查创造模式状态 —— 服务端没有 {@code Minecraft} 类，
     * 用 try/catch 兜住，取不到就当生存模式。</p>
     */
    @Override
    public Component getName(ItemStack stack) {
        String base = this.getDescriptionId();

        if (!snowballNewNaming) {
            String key = base + (isClientCreative() ? ".old" : ".old.short");
            Component legacy = Component.translatable(key);
            // 没配旧命名的球（木球之类）会回落到普通名字，不会显示成裸翻译键
            if (!legacy.getString().equals(key)) {
                return legacy;
            }
        }
        return super.getName(stack);
    }

    /** 客户端是否为创造模式；服务端或取不到玩家时一律返回 false */
    private static boolean isClientCreative() {
        if (FMLEnvironment.getDist() != Dist.CLIENT) {
            return false;
        }
        try {
            return com.mcmodworkspace.rotationcraft.client.ClientInputHelper.isClientCreative();
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * 物品介绍 —— 全部走「【词条】说明」的格式。
     *
     * <h2>显示规则（作者指定）</h2>
     * <ul>
     *   <li><b>常显</b>：【基础伤害】、【坚固x】、【感应】、【磁性】这些——伤害是玩家关心的
     *       核心数值，坚固 / 感应 / 磁性是特殊词条，一律不藏</li>
     *   <li><b>按住 Shift 才显示</b>：【重量】、【弹性】这类机制细节</li>
     *   <li>没有的性质直接不显示（例如不坚固的球不会出现【坚固】行）</li>
     * </ul>
     *
     * <p>词条全部由 {@link BallBehavior.BallProfile} 驱动 —— 以后给某个球加上
     * {@code .withSense(n)} 或 {@code .withToughness(n)}，介绍会自动跟着长出来，
     * 不需要在每个球上单独写文案。</p>
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
    if (BallEvocation.isEnchantedBookMode(stack)) {
        BallEvocation.appendBookTooltip(stack, tooltip);
        return;
    }
    appendBallTooltip(stack, tooltip);
}

    /**
     * <b>把球的词条写进 tooltip</b> —— 抽成 {@code public static} 是为了让
     * <b>不是 BallItem 子类</b>的球也能用同一份输出（作者 2026-12-05）。
     *
     * <p>目前的两个外部调用方：</p>
     * <ul>
     *   <li>{@code RotationCraftClient} 的 {@code ItemTooltipEvent} ——
     *       原版<b>粘液球</b>（{@code minecraft:slime_ball}）在 {@code BallBehavior}
     *       里有完整球属性（伤害 0 / 重量 3 / 坚固 10 / 弹射 10 / 蓄力 6），
     *       碰撞后也会写入 {@code TOUGHNESS_LEFT}，但它不是 {@code BallItem}，
     *       所以原来悬停什么词条都没有；</li>
     *   <li>{@code BallClusterItem} —— 球堆显示「堆内最低耐久那颗」的词条。</li>
     * </ul>
     *
     * <p><b>⚠️ 单一事实源</b>：这里就是 {@code appendHoverText} 的全部内容，
     * 不要再在别处复制一遍。</p>
     *
     * @param stack   要描述的球（任何带球属性的物品栈，不要求是 {@code BallItem}）
     * @param tooltip 接收 tooltip 行的消费者
     */
    public static void appendBallTooltip(ItemStack stack, Consumer<Component> tooltip) {
    if (BallEvocation.isEnchantedBookMode(stack)) {
        BallEvocation.appendBookTooltip(stack, tooltip);
        return;
    }
    boolean shift = isShiftDown();

        // 词条本身在 BallTooltip 里生成 —— 径向菜单读的是同一份，两处不会说法不一致
        for (BallTooltip.Entry entry : BallTooltip.entries(stack, shift)) {
            for (Component rendered : BallTooltip.renderLines(entry, shift)) {
                tooltip.accept(rendered);
            }
        }

        // 末尾提示一句怎么展开被折叠的数值（用更暗的灰跟词条区分开）。
        // 只要没按 Shift 就提示 —— 重量与初速度是每个球都有的，一定有东西被折叠着。
        if (!shift) {
            tooltip.accept(Component.translatable("tooltip.rotation_craft.hint.shift")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /**
     * 是否按住 Shift。
     *
     * <p>26.x 里 {@code Screen} 已经不带 {@code hasShiftDown()} 了，改问 {@link Minecraft}
     * 本身。只在客户端有 {@code Minecraft} 类，所以用 try/catch 兜住 —— 取不到就当没按。</p>
     */
    private static boolean isShiftDown() {
        if (FMLEnvironment.getDist() != Dist.CLIENT) {
            return false;
        }
        try {
            return com.mcmodworkspace.rotationcraft.client.ClientInputHelper.isShiftDown();
        } catch (Throwable ignored) {
            return false;
        }
    }

    // ===== 右键蓄力动画（作者 2026-12-06）=====
    //
    // 与 {@link BallClusterItem} 完全同一套：可蓄力的球返回 BOW（拉弓那种弧线 + HUD 蓄力条），
    // 不可蓄力的球返回 NONE / 0（它们点一下就直接出手，没有蓄力这回事）。
    //
    // ⚠️ 长度必须取 {@link BallCharge#USE_DURATION} —— 与 BallThrowHandler.onStartUsing
    //    给球设的完全一致，否则条画满了但等级还没到。
    //
    // 原版粘液球不是 BallItem，它走 ItemStackDurabilityMixin 那条（同样的判据）。

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return BallBehavior.profileFor(stack).chargeLevels() > 0 ? BallCharge.USE_DURATION : 0;
    }

    @Override
    public net.minecraft.world.item.ItemUseAnimation getUseAnimation(ItemStack stack) {
        return BallBehavior.profileFor(stack).chargeLevels() > 0
                ? net.minecraft.world.item.ItemUseAnimation.BOW
                : net.minecraft.world.item.ItemUseAnimation.NONE;
    }


    // ===== 原版 / NeoForge 标准耐久接口（作者 2026-12-16）=====
    //
    // 球类（BallItem / ComboBallItem）在 MC 26.3 仍是 64 堆叠 ⇒ 不能写原版 MAX_DAMAGE / DAMAGE
    // （引擎硬校验：可堆叠不能带最大耐久），所以底层继续用 TOUGHNESS_LEFT 存。
    // 把「读 / 写 / 是否可损 / 是否已损」四件事接到 NeoForge 的 Item 耐久钩子上 ——
    // 原版耐久条、F3+H、其它读标准 ItemStack 耐久 API 的模组就能自动识别。

    /** 球的耐久上限（0 = 无耐久条：不坚固 / 永久坚固）—— 供原版接口与混入复用 */
    public static int ballMaxDamage(ItemStack stack) {
        return maxToughness(stack);
    }

    /** 这颗球是不是「可损的」（有耐久上限，且没被 UNBREAKABLE 封掉） */
    public static boolean isBallDamageable(ItemStack stack) {
        return !stack.isEmpty() && maxToughness(stack) > 0
                && !stack.has(DataComponents.UNBREAKABLE);
    }

    /** 已损失的耐久值（0 = 满） */
    public static int ballDamageValue(ItemStack stack) {
        int max = maxToughness(stack);
        if (max <= 0) {
            return 0;
        }
        int left = Math.min(remainingToughness(stack, max), max);
        return Math.max(0, max - left);
    }

    /**
     * 设置损失耐久值（写回 {@link ModComponents#TOUGHNESS_LEFT}）。
     * <p>⚠️ 整组防白嫖：{@code count > 1} 的球禁止直接改耐久（防一次修整组）。</p>
     */
    public static void setBallDamageValue(ItemStack stack, int damage) {
        if (stack.isEmpty() || stack.getCount() != 1) {
            return;   // 防呆：count > 1 的整组球禁止直接修改耐久（防一次修整组）
        }
        int max = maxToughness(stack);
        if (max <= 0) {
            return;
        }
        int clampedDamage = net.minecraft.util.Mth.clamp(damage, 0, max);
        applyToughness(stack, max - clampedDamage);
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return ballMaxDamage(stack);
    }

    @Override
    public int getDamage(ItemStack stack) {
        return ballDamageValue(stack);
    }

    @Override
    public void setDamage(ItemStack stack, int damage) {
        setBallDamageValue(stack, damage);
    }

    @Override
    public boolean isDamaged(ItemStack stack) {
        return isBallDamageable(stack) && ballDamageValue(stack) > 0;
    }
}
