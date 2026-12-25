package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.spider.CaveSpider;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <b>「敌对球」特效</b> —— 某些敌对生物捡球后会携带的特殊机制（作者 2026-10-11 指定）。
 *
 * <p>这个类集中放「球打出去之后会发生什么」，与 {@link BallMobAI}（谁拿得动球、
 * 怎么捡、怎么扔）分开：那边管<b>怎么用球</b>，这边管<b>球打中人之后的效果</b>。</p>
 *
 * <h2>⚠️ 静态初始化</h2>
 * <p>本类带 {@code @EventBusSubscriber}，会在 <b>mod 构造阶段</b>就被加载 ——
 * 所以静态字段里<b>不能</b>构造 {@code ItemStack} / {@code Item} / {@code Block}
 * 这类要查注册表的东西。这里只有基本类型常量与纯 Java 集合，是安全的。</p>
 *
 * <h2>目前的清单</h2>
 * <ul>
 *   <li><b>蜘蛛</b> —— 它扔出的球击中任意生物后，给目标挂<b>缓慢 IV（5 秒）</b></li>
 *   <li><b>洞穴蜘蛛</b> —— 在蜘蛛的基础上再加<b>中毒 II（5 秒）</b></li>
 *   <li><b>史莱姆</b> —— 持球近战全量接入【粘附】口径命中判定（作者 2026-12-17）</li>
 * </ul>
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class MobBallSpecials {

    private MobBallSpecials() {
    }

    /** 蜘蛛系命中效果的时长：<b>5 秒</b>（作者指定 00:05） */
    public static final int SPIDER_EFFECT_TICKS = 100;

    /**
     * 缓慢 <b>IV</b>。
     *
     * <p>⚠️ 两点：① 26.2 里「缓慢」的常量叫 {@code MobEffects.SLOWNESS}（<b>不是</b>
     * {@code MOVEMENT_SLOWDOWN}，那个名字在这个版本不存在）；② 原版
     * {@code MobEffectInstance} 的 amplifier 是 <b>0 起算</b>的 ——
     * 「IV 级」对应 amplifier {@code 3}，不是 4。</p>
     */
    public static final int SPIDER_SLOW_AMPLIFIER = 3;

    /** 中毒 <b>II</b> —— amplifier 同理，II 级对应 {@code 1} */
    public static final int CAVE_SPIDER_POISON_AMPLIFIER = 1;

    /**
     * 球命中生物时调用（由 {@code BallProjectile.onHitEntity} 打过来）。
     *
     * <p>只认「投掷者是蜘蛛系」这一条 —— 玩家自己扔的球、别的怪扔的球都不受影响。</p>
     */
    public static void onBallHitCreature(BallPhysicsCore ball, ServerLevel level, Entity victim) {
        if (!(victim instanceof LivingEntity target)) {
            return;
        }
        if (!(ball.getOwner() instanceof Spider spider)) {
            return;
        }
        // 缓慢 IV（5 秒）
        target.addEffect(new MobEffectInstance(
                MobEffects.SLOWNESS,
                Config.spiderEffectTicks(),
                Config.spiderSlowAmplifier(),
                false,   // ambient
                true     // visible —— 要有粒子，玩家得看得出是中招了
        ), spider);

        // 洞穴蜘蛛：在蜘蛛的基础上再加中毒 II（5 秒）
        if (spider instanceof CaveSpider) {
            target.addEffect(new MobEffectInstance(
                    MobEffects.POISON,
                    Config.spiderEffectTicks(),
                    Config.caveSpiderPoisonAmplifier(),
                    false,
                    true
            ), spider);
        }
    }

    // ===== 二、史莱姆：拿着球时的近战继承（作者 2026-12-17 全量接入）=====


    /** 每只史莱姆下一次允许触发词条的世界游戏刻 */
    private static final Map<UUID, Long> SLIME_TRAIT_COOLDOWN = new ConcurrentHashMap<>();

    /** 防递归：onIncomingDamage 因穿甲/电击取消原伤害并用新 DamageSource 重调 hurtServer 期间为 true */
    private static final ThreadLocal<Boolean> IN_SLIME_REHURT = ThreadLocal.withInitial(() -> false);

    /** 防递归：LivingDamageEvent.Post 里执行全套击中词条期间为 true */
    private static final ThreadLocal<Boolean> IN_SLIME_TRAITS = ThreadLocal.withInitial(() -> false);

    /** 清理运行期缓存（供统一缓存清理入口调用） */
    public static void clearRuntimeCaches() {
        SLIME_TRAIT_COOLDOWN.clear();
    }

    /** 纯逻辑：冷却是否已到 —— now >= readyAt 即放行（作者 2026-12-17） */
    public static boolean slimeTraitReady(long now, long readyAt) {
        return now >= readyAt;
    }

    @SubscribeEvent
    public static void onEntityLeaveLevelCleanup(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Slime slime) {
            SLIME_TRAIT_COOLDOWN.remove(slime.getUUID());
        }
    }

    @SubscribeEvent
    public static void onSlimeDeathCleanup(LivingDeathEvent event) {
        if (event.getEntity() instanceof Slime slime) {
            SLIME_TRAIT_COOLDOWN.remove(slime.getUUID());
        }
    }

    /** 读 LivingEntity 的 protected lastHurt（走 @Accessor Mixin） */
    private static float victimLastHurt(LivingEntity victim) {
        return ((com.mcmodworkspace.rotationcraft.mixin.LivingEntityAccessorMixin) victim).rotationcraft$getLastHurt();
    }

    /**
     * <b>第一段：只做数值叠加与伤害类型切换</b>（作者 2026-12-17）——
     * 严禁在这里生成实体或触发任何词条特效（原版史莱姆每刻 playerTouch 会在无敌帧前狂触发本事件）。
     */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (Boolean.TRUE.equals(IN_SLIME_REHURT.get()) || Boolean.TRUE.equals(IN_SLIME_TRAITS.get())) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof Slime slime)) {
            return;
        }
        if (event.getSource().getDirectEntity() != slime) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (slime == victim) {
            return;
        }
        ItemStack hand = slime.getMainHandItem();
        if (!BallAmmo.isBall(hand)) {
            return;
        }
        BallBehavior.BallProfile profile = BallBehavior.profileFor(hand);

        float totalDamage = event.getAmount() + Math.max(0.0F, profile.damage());

        boolean pierce = profile.hasFlag(BallBehavior.BallProfile.FLAG_PIERCE);
        boolean shock = profile.hasShock();
        if (pierce || shock) {
            // 防无敌帧空刷：正处无敌帧内且打不穿时直接放行，让原版拒绝，绝不每刻重发 hurtServer
            if (com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper.isInInvulnerableFrame(victim)
        && totalDamage <= victimLastHurt(victim)) {
                return;
            }
            if (victim.level() instanceof ServerLevel level) {
                DamageSource newSource = pierce
                        ? BallDamageTypes.truePhysical(level, slime, slime)
                        : level.damageSources().source(DamageTypes.LIGHTNING_BOLT, slime, slime);
                event.setCanceled(true);
                IN_SLIME_REHURT.set(true);
                try {
                    victim.hurtServer(level, newSource, totalDamage);
                } finally {
                    IN_SLIME_REHURT.set(false);
                }
            }
            return;
        }
        if (profile.damage() > 0.0F) {
            event.setAmount(totalDamage);
        }
    }

    /**
     * <b>第二段：有效命中之后</b>（已通过无敌帧、盾牌格挡）按 profile 一次性执行
     * 全部可落近战的击中类词条（作者 2026-12-17）。
     */
    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        if (Boolean.TRUE.equals(IN_SLIME_TRAITS.get()) || Boolean.TRUE.equals(IN_SLIME_REHURT.get())) {
            return;
        }
        if (!(event.getSource().getEntity() instanceof Slime slime)) {
            return;
        }
        if (event.getSource().getDirectEntity() != slime) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (slime == victim) {
            return;
        }
        if (event.getOriginalDamage() <= 0.0F) {
            return;
        }
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack hand = slime.getMainHandItem();
        if (!BallAmmo.isBall(hand)) {
            return;
        }
        // 冷却闸门
        long now = level.getGameTime();
        long readyAt = SLIME_TRAIT_COOLDOWN.getOrDefault(slime.getUUID(), Long.MIN_VALUE);
        if (!slimeTraitReady(now, readyAt)) {
            return;
        }
        SLIME_TRAIT_COOLDOWN.put(slime.getUUID(), now + Config.mobSlimeTraitCooldownTicks());

        BallBehavior.BallProfile profile = BallBehavior.profileFor(hand);
        boolean pierce = profile.hasFlag(BallBehavior.BallProfile.FLAG_PIERCE);
        IN_SLIME_TRAITS.set(true);
        try {
            // 1.【熔融】免攒热量直接挂
            if (profile.hasMolten()) {
                MoltenBurnEffect.applyMoltenBurn(level, victim, slime, Config.moltenBurnTicks());
            }
            // 2.【魔法】
            if (profile.hasFlag(BallBehavior.BallProfile.FLAG_MAGIC)) {
                BallMagic.applyToVictim(level, victim);
            }
                // 【远古 N】近战命中同样叠层                 if (profile.hasAncient()) {                     AncientExecutionTracker.onAncientHit(level, profile.ancientThreshold(), slime, victim);                 }
            // 3.【电击N】
            if (profile.hasShock()) {
                BallShockChain.triggerFromLiving(level, slime, victim, event.getOriginalDamage(),
                        profile.shock(), pierce, profile.kindness());
            }
            // 4.【敛财】
            if (profile.hasFlag(BallBehavior.BallProfile.FLAG_MONEY)) {
                BallExtraTraits.applyMoney(victim, slime);
            }
            // 5.【招蜂引蝶N】
            if (profile.hasBees()) {
                BallExtraTraits.summonBees(level, victim, profile.beeCount(), slime, pierce);
            }
            // 6.【封印】
            if (profile.hasFlag(BallBehavior.BallProfile.FLAG_SEAL)) {
                BallExtraTraits.seal(level, victim, slime);
            }
            // 7.【尖刺】
            if (profile.hasFlag(BallBehavior.BallProfile.FLAG_SPIKE)) {
                Vec3 hitCenter = victim.getBoundingBox().getCenter();
                Vec3 dir = victim.position().subtract(slime.position());
                if (dir.lengthSqr() < 1.0E-6D) {
                    dir = new Vec3(0.0D, 1.0D, 0.0D);
                }
                BallExtraTraits.shootSpikes(level, hitCenter, dir, slime, pierce);
            }
            // 8.【脉冲】
            if (profile.hasFlag(BallBehavior.BallProfile.FLAG_PULSE)) {
                RedstonePulse.detonate(level, victim.getBoundingBox().getCenter());
            }
            // 9.【移形换位】先读全双方坐标再分别写
            if (profile.transpose() && slime.isAlive() && !slime.isRemoved()
                    && victim.isAlive() && slime.level() == victim.level()) {
                double slimeX = slime.getX();
                double slimeY = slime.getY();
                double slimeZ = slime.getZ();
                double victimX = victim.getX();
                double victimY = victim.getY();
                double victimZ = victim.getZ();
                slime.teleportTo(victimX, victimY, victimZ);
                victim.teleportTo(slimeX, slimeY, slimeZ);
            }
        } finally {
            IN_SLIME_TRAITS.set(false);
        }
    }
}
