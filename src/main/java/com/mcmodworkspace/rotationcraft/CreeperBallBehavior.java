package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallProjectile;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <b>持球苦力怕</b>（作者 2026-10-07 指定的一整套机制）。
 *
 * <h2>规格</h2>
 * <ol>
 *   <li>苦力怕<b>能接球、能捡球</b>，但<b>不主动扔</b>（投掷流程里已把它排除，见 {@code BallMobAI}）</li>
 *   <li>手上的球<b>显示在头顶</b> —— 它没有手臂，主手物品本来是看不见的</li>
 *   <li><b>原版机制全部保留</b>：索敌、追击、引信、收尾一行不动</li>
 *   <li>索敌后点燃的蓄力<b>不因目标远离而取消</b></li>
 *   <li>爆炸前 <b>1 tick</b>，以 <b>0 级蓄力</b>把球朝目标<b>上三分之一处</b>甩出去</li>
 *   <li>该次爆炸：<b>不破坏方块</b>、伤害 10%、<b>冲击 ×5</b></li>
 *   <li>爆炸<b>能把球打飞</b>（原版爆炸不推投射物）</li>
 * </ol>
 *
 * <h2>爆炸改造为什么用事件而不是 Mixin</h2>
 * <p>一开始我用 {@code CreeperMixin} 的 {@code @Redirect} 去替换 {@code explodeCreeper()} 里那一句
 * {@code explode(...)}，<b>连试三轮都没注进去</b>（owner 写错、handler 参数写错、改对了仍然静默失败）——
 * 有 {@code require = 0} 兜着，连报错都没有。</p>
 *
 * <p>换成 {@link ExplosionEvent.Start} 之后问题消失：这是纯 NeoForge 事件，
 * <b>不走 Mixin、不依赖注入匹配</b>。</p>
 *
 * <p><b>做法</b>：拦下原版那一炸（{@code setCanceled(true)}），再用自己的计算器重放一次。
 * 因为 {@code explodeCreeper()} 里除了这一句还有 {@code spawnLingeringCloud()}、{@code discard()} 等收尾，
 * <b>cancel 事件不影响它们</b> —— 原版流程照样走完，这正是作者要求的「原本逻辑不要变」。</p>
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class CreeperBallBehavior {

    private CreeperBallBehavior() {
    }

    /** 原版自爆蓄满需要 30 刻 */
    private static final int MAX_SWELL = 30;

    /**
     * 爆炸前这么多刻把球甩出去（作者指定 <b>2</b>：5 → 2 → 1 → 又回 2，正在试手感）。
     *
     * <p>这个数直接决定球离爆心多远：1 时球刚出手就炸、与爆心几乎重合，
     * 爆炸推力会把它顶得偏上；改成 2 会让它有 1 刻的飞行距离。</p>
     */
    private static final int THROW_BEFORE_TICKS = 2;

    /** 对应的蓄力比例阈值：28 / 30 */
    private static final float THROW_AT_SWELLING = (MAX_SWELL - THROW_BEFORE_TICKS) / (float) MAX_SWELL;

    /** 头顶图标离苦力怕头顶多高 */
    private static final double HEAD_ICON_LIFT = 0.42D;

    /**
     * 甩球起点往苦力怕身前挪多少格（作者指定：<b>投出的位置在苦力怕面前</b>）。
     *
     * <p>不只是观感问题：球扔出后 1 tick 就爆炸，若起点贴在身体上，
     * 球与爆心几乎重合 —— 爆炸推力会退化成「纯向上」，把球顶上天。</p>
     */
    private static final double THROW_FORWARD_OFFSET = 0.7D;

    /** 头顶图标实体的标记，便于每刻找回自己那一个 */
    private static final String HEAD_ICON_TAG = "rotation_craft:creeper_head_icon";

    /**
     * 苦力怕 UUID → 它的头顶图标实体 id。
     *
     * <p>⚠️ 用记录代替「每 tick 扫 64 格找图标」—— 那个扫描有两个毛病：
     * 一是贵（128³ 的实体查询），二是**区块边界上会漏**，漏了就新建一个，
     * 于是头顶的球一闪一闪、还留下残影（作者 2026-10-09 反馈）。</p>
     */
    private static final java.util.Map<Integer, net.minecraft.resources.ResourceKey<Level>> HEAD_ICON_DIM = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<java.util.UUID, Integer> HEAD_ICON_IDS =
            java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(64, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(java.util.Map.Entry<java.util.UUID, Integer> eldest) {
                    if (size() > 256) {
                        Integer oldId = eldest.getValue();
                        if (oldId != null) {
                            com.mcmodworkspace.rotationcraft.OrphanDisplayCleanup.schedule(HEAD_ICON_DIM.remove(oldId), oldId);
                        }
                        return true;
                    }
                    return false;
                }
            });

    public static void clearRuntimeCaches() {
        HEAD_ICON_IDS.clear();
        PEARL_PENDING.clear();
    }

    /** 图标标签的前缀，后面接苦力怕的 UUID */
    private static final String HEAD_ICON_OWNER_PREFIX = "rotation_craft:head_of:";

    /**
     * 给「持球苦力怕」打的标记 —— 用来认「这一炸该不该换成特制参数」。
     *
     * <p>不能靠「主手有没有球」判断：球在爆炸前 2 刻就已经甩出去了，
     * 等到爆炸那一刻手上是空的。所以状态得提前记在实体上。</p>
     */
    public static final String BALL_BLAST_TAG = "rotation_craft:ball_blast";

    // ===== 末影珍珠苦力怕（作者 2026-10-07 指定；2026-12-16 恢复并优化）=====

    /** 已扔出珍珠、正在冻结等待落地的苦力怕标记 */
    public static final String PEARL_BLAST_TAG = "rotation_craft:pearl_blast";

    /** 苦力怕扔出的那颗末影珍珠的标记 */
    private static final String PEARL_PROJECTILE_TAG = "rotation_craft:pearl_projectile";


    /** 等待珍珠落地的记录：苦力怕 UUID → (珍珠 UUID, 开始等待的世界游戏刻) */
    private record PearlPending(java.util.UUID pearlUuid, long startGameTime) {
    }

    private static final java.util.concurrent.ConcurrentHashMap<java.util.UUID, PearlPending> PEARL_PENDING =
            new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 爆炸推球的力度 —— <b>手扔速度的 5 倍</b>（作者 2026-10-07 指定）。
     *
     * <p>「手扔速度」= 这颗球自己的 {@code profile.physicalVelocity()}（初速度 × 0.15）。
     * 用**球自己的**而不是某个固定值，是为了让不同球的手感一致：
     * 重球手扔本来就慢，被炸飞也该相对慢；轻球两边都快。</p>
     */
    private static final double PUSH_HAND_THROW_MULTIPLIER = 5.0D;

    /** 重放爆炸时的递归保护 —— 自己重放的那一次要放它过去 */
    private static boolean replayingBallBlast = false;

    /** 持球苦力怕的爆炸参数 —— 伤害打一折、冲击乘五 */
    private static final ExplosionDamageCalculator BALL_BLAST_CALCULATOR = new ExplosionDamageCalculator() {

        /** 实体伤害 ×0.1 */
        @Override
        public float getEntityDamageAmount(Explosion explosion, Entity entity, float exposure) {
            return super.getEntityDamageAmount(explosion, entity, exposure) * 0.10F;
        }

        /** 冲击 ×5 */
        @Override
        public float getKnockbackMultiplier(Entity entity) {
            return super.getKnockbackMultiplier(entity) * 5.0F;
        }
    };

    // ===== 每刻：引信维持 / 甩球 / 头顶图标 =====

    @SubscribeEvent
    public static void onCreeperTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Creeper creeper) || creeper.level().isClientSide()) {
            return;
        }
        // 【苦力怕死亡 -> 头顶的球立刻消失】（作者 2026-10-09 反馈）
        if (!creeper.isAlive() || creeper.isRemoved()) {
            removeHeadIcon(creeper);
            cleanupPearlPending(creeper);
            return;   // 作者 2026-12-16：死亡动画期间不再继续甩球
        }

        // ===== 已扔出珍珠、冻结等落地：最先处理（作者 2026-12-16）=====
        if (creeper.entityTags().contains(PEARL_BLAST_TAG)) {
            tickFrozenPearlCreeper(creeper);
            return;
        }
        ItemStack hand = creeper.getMainHandItem();
        boolean holdingBall = BallAmmo.isBall(hand);
        boolean ballBlast = creeper.entityTags().contains(BALL_BLAST_TAG);

        // ===== 末影珍珠苦力怕（作者 2026-10-07 指定；2026-12-16 恢复并优化）=====
        // 当且仅当**手里是原版末影珍珠**时走这一条独立流程（带珍珠组件的组合球走普通持球分支）：
        //   爆炸前 2 刻扔出珍珠 → 定格冻结 → 珍珠命中时瞬移过去 → 立刻爆炸。
        if (isPearlCreeperHold(holdingBall, hand.is(Items.ENDER_PEARL))) {
            pearlCreeperHoldTick(creeper);
            return;
        }

        // ⚠️ 球甩出去之后**不能就此收工**：
        //    主手一空就 return，于是再也不按引信，原版 CreeperSwellGoal
        //    立刻因为目标距离把引信掐了 —— 表现就是「扔出球之后蓄力被取消」。
        //    所以甩完球还要继续按引信，直到它真的炸。
        if (!holdingBall) {
            removeHeadIcon(creeper);
            if (!ballBlast) {
                return;
            }
            // 引信万一被水浇灭之类 → 这一轮作废，把标记清掉
            if (creeper.getSwelling(0.0F) <= 0.0F && creeper.getSwellDir() <= 0) {
                creeper.removeTag(BALL_BLAST_TAG);
                return;
            }
            // 同样要「每刻确认稳定为 1」，别让它抖（原因见下面 ① 的说明）
            if (creeper.getSwellDir() != 1) {
                creeper.setSwellDir(1);
            }
            return;
        }

        // 持球期间打标记：爆炸那一刻要按它走特制爆炸
        if (!ballBlast) {
            creeper.addTag(BALL_BLAST_TAG);
        }

        // ① 引信维持（作者指定：索敌后点燃的蓄力不会因为目标远离而取消）。
        //
        //    ⚠️ 必须是「每刻确认它为 1」，不能写成「跌到 0 才按回」——
        //    后者会让引信在 0/1 之间来回抖，而原版 CreeperSwellGoal 的 canUse() 判据里
        //    带 `getSwellDir() > 0`：一抖就会反复 start/stop，而 start() 里有一句
        //    getNavigation().stop() —— 结果就是苦力怕被钉在原地不动。
        //
        //    只动引信，**绝不碰移动**：追击与寻路全归原版那套 AI。
        LivingEntity target = creeper.getTarget();
        boolean chasing = target != null && target.isAlive();
        if (chasing && creeper.getSwelling(0.0F) > 0.0F && creeper.getSwellDir() != 1) {
            creeper.setSwellDir(1);
        }

        // ② 爆炸前 2 刻，把手里的球朝目标甩出去（作者指定）
        //
        //    ⚠️ 图标只在**确认球真的甩出去了**（throwBallOut 返回 true）之后才收。
        //    原来这里是无条件 removeHeadIcon：可 throwBallOut 在「没目标」时会提前返回、
        //    球仍然在手，于是每刻都把图标删掉 —— 表现就是「手里攥着球、头顶空着」，
        //    而且 ③ 因为 return 永远跑不到，图标再也不会重建。
        if (creeper.getSwelling(0.0F) >= THROW_AT_SWELLING && throwBallOut(creeper)) {
            return;   // 标记留着，下一 tick 走上面那条「甩完继续按引信」的路
        }

        // ③ 头顶那个球图标（苦力怕没手臂，主手物品本来看不见）
        ensureHeadIcon(creeper, hand);
    }

    /**
     * 把手里的球朝目标甩出去。
     *
     * <p>作者指定的规格：爆炸前 2 刻、<b>0 级蓄力</b>、
     * 瞄目标<b>上三分之一处</b>（从眼睛往下压掉身高的 1/3）。</p>
     *
     * <p>直接复用 {@code BallMobAI.throwBall}（怪物投掷那一套）——
     * 初速度、伤害、音效、消耗手上的球全在里面做完了。</p>
     */
    private static boolean throwBallOut(Creeper creeper) {
        ItemStack stack = creeper.getMainHandItem();
        if (!BallAmmo.isBall(stack)) {
            return false;
        }
        LivingEntity target = creeper.getTarget();

        // 没目标就不甩 —— 投掷点在「爆炸中心 → 目标」的连线上，没有目标就没有那条线，
        // 硬朝视线方向扔只会偏掉（作者反馈过「向第一个球发射」：那时它盯着刚要去捡的球）。
        if (target == null || !target.isAlive()) {
            return false;
        }

        // 瞄「上三分之一处」
        double drop = Math.max(0.0D, target.getEyeY()
                - (target.getY() + target.getBbHeight() * 2.0D / 3.0D));

        BallProjectile ball = BallMobAI.throwBall(creeper, stack, target, 0, drop, Config.creeperThrowForwardOffset());
        // 球「真的脱手」之后才收头顶图标 —— 上面两条提前返回时球还在手里，
        // 那时候删图标就成了「手里有球、头顶却是空的」。
        removeHeadIcon(creeper);
        // 这颗球静止后破碎（作者指定）：它是被爆炸「打」出去的，落点随机，
        // 让它躺在地上可捡就成了「炸一次白送一颗球」。碎掉照常掉材料，只是不留原地。
        ball.setShatterOnSettle(true);
        return true;
    }

    // ===== 末影珍珠苦力怕：状态机（作者 2026-10-07 指定；2026-12-16 恢复并优化）=====

    /** 纯逻辑：主手这颗球要不要走「末影珍珠苦力怕」专属分支（只认原版末影珍珠；带珍珠组件的组合球走普通分支） */
    public static boolean isPearlCreeperHold(boolean holdingBall, boolean stackIsVanillaEnderPearl) {
        return holdingBall && stackIsVanillaEnderPearl;
    }

    /** 纯逻辑：冻结等待是否已超时（作者 2026-12-16） */
    public static boolean pearlWaitExpired(long nowGameTime, long startGameTime) {
        return nowGameTime - startGameTime > Config.creeperPearlWaitTimeoutTicks();
    }

    /** 清理这只苦力怕的等待记录 */
    private static void cleanupPearlPending(Creeper creeper) {
        PEARL_PENDING.remove(creeper.getUUID());
    }

    /** 解冻：移除标记与记录，恢复正常引信（超时 / 记录缺失 / 珍珠已不在） */
    private static void unfreezePearlCreeper(Creeper creeper) {
        creeper.removeTag(PEARL_BLAST_TAG);
        cleanupPearlPending(creeper);
        creeper.setNoAi(false);
        creeper.setSwellDir(-1);
    }

    /** 冻结等待珍珠落地的每刻：定格在满白光蓄爆态 + 防永冻兜底（作者 2026-12-16） */
    private static void tickFrozenPearlCreeper(Creeper creeper) {
        creeper.setNoAi(true);
        creeper.setDeltaMovement(Vec3.ZERO);
        if (creeper.getSwellDir() != 0) {
            creeper.setSwellDir(0);   // 原版 Creeper.tick() 的 swell += swellDir：0 = 定格在满白光蓄爆态
        }
        if (!(creeper.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        PearlPending pending = PEARL_PENDING.get(creeper.getUUID());
        if (pending == null || pearlWaitExpired(serverLevel.getGameTime(), pending.startGameTime())) {
            unfreezePearlCreeper(creeper);
            return;
        }
        Entity pearl = serverLevel.getEntity(pending.pearlUuid());
        if (!(pearl instanceof ThrownEnderpearl) || pearl.isRemoved()) {
            unfreezePearlCreeper(creeper);
        }
    }

    /** 手里攥着末影珍珠时的每刻：维持引信 → 爆炸前 2 刻扔出珍珠（作者 2026-12-16） */
    private static void pearlCreeperHoldTick(Creeper creeper) {
        LivingEntity target = creeper.getTarget();
        if (target != null && target.isAlive()
                && creeper.getSwelling(0.0F) > 0.0F && creeper.getSwellDir() != 1) {
            creeper.setSwellDir(1);
        }
        ensureHeadIcon(creeper, creeper.getMainHandItem());
        if (creeper.getSwelling(0.0F) >= THROW_AT_SWELLING) {
            throwPearlOut(creeper);
        }
    }

    /** 把末影珍珠朝目标扔出去，然后定格冻结等珍珠落地（作者 2026-12-16） */
    private static void throwPearlOut(Creeper creeper) {
        LivingEntity target = creeper.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        removeHeadIcon(creeper);
        if (!(creeper.level() instanceof ServerLevel level)) {
            return;
        }
        ThrownEnderpearl pearl = new ThrownEnderpearl(level, creeper, new ItemStack(Items.ENDER_PEARL));
        double startX = creeper.getX();
        double startY = creeper.getEyeY() + 0.1D;
        double startZ = creeper.getZ();
        pearl.setPos(startX, startY, startZ);
        double aimY = target.getY() + target.getBbHeight() * 2.0D / 3.0D;
        pearl.shoot(target.getX() - startX, aimY - startY, target.getZ() - startZ, 1.5F, 1.0F);
        pearl.addTag(PEARL_PROJECTILE_TAG);
        level.addFreshEntity(pearl);

        creeper.getMainHandItem().shrink(1);   // 只消耗 1 颗（避免误吞整组）
        creeper.addTag(PEARL_BLAST_TAG);
        PEARL_PENDING.put(creeper.getUUID(), new PearlPending(pearl.getUUID(), level.getGameTime()));
        creeper.setNoAi(true);
        creeper.setDeltaMovement(Vec3.ZERO);
        creeper.setSwellDir(0);
    }

    /** 珍珠命中（方块或实体）→ 苦力怕瞬移到精准落点并原地引爆（作者 2026-12-16） */
    @SubscribeEvent
    public static void onPearlImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof ThrownEnderpearl pearl)) {
            return;
        }
        if (!pearl.entityTags().contains(PEARL_PROJECTILE_TAG)) {
            return;
        }
        if (!(pearl.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!(pearl.getOwner() instanceof Creeper creeper)) {
            return;
        }
        // 苦力怕已被提前击杀 / 已不在等待态 → 清理记录，让珍珠自然消失（不爆炸）
        if (!creeper.isAlive() || creeper.isRemoved() || !creeper.entityTags().contains(PEARL_BLAST_TAG)) {
            cleanupPearlPending(creeper);
            pearl.removeTag(PEARL_PROJECTILE_TAG);
            return;
        }

        Vec3 hitPos = event.getRayTraceResult().getLocation();
        creeper.removeTag(PEARL_BLAST_TAG);
        cleanupPearlPending(creeper);
        event.setCanceled(true);
        pearl.discard();

        // 原位置 + 落点：传送音效与紫色粒子
        serverLevel.playSound(null, creeper.getX(), creeper.getY(), creeper.getZ(),
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.0F);
        serverLevel.sendParticles(ParticleTypes.PORTAL, creeper.getX(), creeper.getY() + 0.5D, creeper.getZ(),
                24, 0.5D, 0.8D, 0.5D, 0.2D);
        serverLevel.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 1.0F);
        serverLevel.sendParticles(ParticleTypes.PORTAL, hitPos.x, hitPos.y + 0.5D, hitPos.z,
                24, 0.5D, 0.8D, 0.5D, 0.2D);

        creeper.setNoAi(false);
        creeper.teleportTo(hitPos.x, hitPos.y, hitPos.z);
        float radius = Config.creeperExplosionRadius() * (creeper.isPowered() ? 2.0F : 1.0F);
        serverLevel.explode(creeper, hitPos.x, hitPos.y, hitPos.z, radius, Level.ExplosionInteraction.NONE);
        creeper.discard();
    }


    // ===== 爆炸：拦下原版那一炸，换成特制参数重放 =====

    /**
     * 持球苦力怕的那一炸换成：<b>伤害 10%、冲击 5 倍</b>
     * （不破坏方块由下面的 {@link #onExplosionDetonate} 处理）。
     *
     * <p>为什么不用 Mixin 见类注释 —— 简言之：{@code @Redirect} 试了三轮都静默失败，
     * 换事件一次通。</p>
     */
    /**
     * 【苦力怕死亡 -> 头顶的球立刻消失】（作者 2026-10-09 反馈）
     *
     * <p>头顶那个球是个<b>独立的 {@code ItemDisplay} 实体</b> —— 它不会被苦力怕带着一起死，
     * 而维护它的 {@link #onCreeperTick} 在苦力怕死后就不再跑了，于是图标永远留在原地。</p>
     *
     * <p>用死亡事件收掉，比在 tick 里判断更可靠：自杀式爆炸、{@code /kill}、掉虚空
     * 这几种路径都会走到这里。</p>
     */
    @SubscribeEvent
    public static void onCreeperDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Creeper creeper) {
            var icon = findHeadIcon(creeper);
            removeHeadIcon(creeper);
            RotationCraft.LOGGER.debug("[ball] 持球苦力怕死亡 -> 清除头顶图标：找到={}，清除后仍存在={}",
                    String.valueOf(icon), String.valueOf(findHeadIcon(creeper)));
        }
    }

    @SubscribeEvent
    public static void onExplosionStart(ExplosionEvent.Start event) {
        if (replayingBallBlast) {
            return;   // 这是我自己重放的那一次，放它过去
        }
        Explosion explosion = event.getExplosion();
        if (!(explosion.getDirectSourceEntity() instanceof Creeper creeper)) {
            return;
        }
        // 作者 2026-12-16：冻结等待珍珠落地的苦力怕（PEARL_BLAST_TAG）不许被提前原地引爆（打火石等）
        if (creeper.entityTags().contains(PEARL_BLAST_TAG)) {
            event.setCanceled(true);
            return;
        }
        if (!creeper.entityTags().contains(BALL_BLAST_TAG)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        // 把原版那一炸拦下来。注意：这只挡掉「爆炸本身」，
        // explodeCreeper() 后面的 spawnLingeringCloud / discard 等收尾照常走完。
        removeHeadIcon(creeper);   // 作者 2026-12-16：爆炸前先清头顶图标，避免孤儿图标滞留
        event.setCanceled(true);

        float radius = Config.creeperExplosionRadius() * (creeper.isPowered() ? 2.0F : 1.0F);   // 作者 2026-12-16：统一走配置，保留高压 ×2
        replayingBallBlast = true;
        try {
            RotationCraft.LOGGER.debug("[ball] 持球苦力怕特制爆炸：伤害×0.1、冲击×5（半径 {}）", radius);
            level.explode(creeper, null, BALL_BLAST_CALCULATOR,
                    creeper.getX(), creeper.getY(), creeper.getZ(),
                    radius, false, Level.ExplosionInteraction.MOB);
            pushNearbyBalls(level, creeper, radius, creeper.getTarget());
        } finally {
            replayingBallBlast = false;
        }
    }

    /**
     * 持球苦力怕的爆炸<b>不破坏方块</b>（作者指定）。
     *
     * <p>不写在重放的参数里：原版爆炸的粒子与音效都跟 {@code ExplosionInteraction} 绑在一起，
     * 换成 {@code NONE} 会连观感一起没掉（实测「根本没有爆炸效果」）。
     * 所以在爆炸结算前把「要炸掉的方块」清空 —— 方块保住了，粒子音效照旧。</p>
     */
    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        Explosion explosion = event.getExplosion();
        if (!(explosion.getDirectSourceEntity() instanceof Creeper creeper)) {
            return;
        }
        if (!creeper.entityTags().contains(BALL_BLAST_TAG)) {
            return;
        }
        int cleared = event.getAffectedBlocks().size();
        event.getAffectedBlocks().clear();
        if (cleared > 0) {
            RotationCraft.LOGGER.debug("[ball] 持球苦力怕的爆炸已免掉 {} 个方块", cleared);
        }
    }

    // ===== 头顶图标 =====

    /** 找回这只苦力怕头顶那个图标实体（自己打标记，别认错别人的） */
    static Display.ItemDisplay findHeadIcon(Creeper creeper) {
        // 优先按 **UUID 标签**认领（精确）；找不到再退回「就近找」（兼容旧图标）
        String tag = ownerTag(creeper);
        java.util.List<Display.ItemDisplay> nearby = creeper.level()
                .getEntitiesOfClass(Display.ItemDisplay.class, creeper.getBoundingBox().inflate(64.0D));
        for (Display.ItemDisplay icon : nearby) {
            if (icon.entityTags().contains(tag)) {
                return icon;
            }
        }
        return nearby.stream()
                .filter(d -> d.entityTags().contains(HEAD_ICON_TAG))
                .findFirst()
                .orElse(null);
    }

    /**
     * 让苦力怕头顶悬浮一个球图标。
     *
     * <p>用原版的 {@code ItemDisplay}：物品通过公开的 {@code getSlot(0)}（{@link SlotAccess}）塞进去，
     * 位置每刻自己摆 —— 它那些 setter 都是 private，骑乘又只会坐到脚下。</p>
     */
    private static void ensureHeadIcon(Creeper creeper, ItemStack hand) {
        // ⚠️ **死了 / 已被移除就绝不再建**（作者 2026-10-09 反馈「死后还会闪几下」）。
        //
        //    原因：苦力怕死亡有死亡动画，那期间它**仍然是 alive 状态**、
        //    EntityTickEvent 照样触发 → 每刻调到这里 → 图标被删掉又立刻重建 →
        //    看上去就是「闪几下」。死亡事件已经把图标收掉了，这里必须停手。
        if (!creeper.isAlive() || creeper.isRemoved() || creeper.deathTime > 0) {
            return;
        }
        if (!(creeper.level() instanceof ServerLevel level)) {
            return;
        }
        // 先从记录表里拿；拿到就验证还活着、还是不是它
        Display.ItemDisplay icon = headIconFromRecord(creeper);
        if (icon == null) {
            // 26.x 把原版 EntityType 拆成了 EntityTypes（类型）与 EntityTypeIds（id），
            // 常量在 EntityTypes 上，不在 EntityType
            icon = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
            icon.addTag(HEAD_ICON_TAG);
            HEAD_ICON_IDS.put(creeper.getUUID(), icon.getId());
            HEAD_ICON_DIM.put(icon.getId(), level.dimension());
            // ⚠️ 记下它属于哪只苦力怕 —— 死亡时才能**精确**收掉。
            //    只靠「包围盒就近找」是不行的：苦力怕一死包围盒就不可靠了
            //    （死亡动画会改尺寸，之后实体被移除），于是图标留在原地
            //    （作者 2026-10-09 反馈「被击杀的苦力怕头顶的球没有正确消失」）。
            icon.addTag(ownerTag(creeper));
            level.addFreshEntity(icon);
        }

        SlotAccess slot = icon.getSlot(0);
        if (slot != null) {
            slot.set(hand.copyWithCount(1));
        }
        icon.setPos(creeper.getX(),
                creeper.getY() + creeper.getBbHeight() + Config.creeperHeadIconLift(),
                creeper.getZ());
    }

    /** 从记录表里取这只苦力怕的图标；已经没了就返回 null 并清掉记录 */
    private static Display.ItemDisplay headIconFromRecord(Creeper creeper) {
        Integer id = HEAD_ICON_IDS.get(creeper.getUUID());
        if (id == null) {
            return null;
        }
        if (!(creeper.level() instanceof ServerLevel level)) {
            return null;
        }
        net.minecraft.world.entity.Entity e = level.getEntity(id);
        if (e instanceof Display.ItemDisplay display && display.isAlive()) {
            return display;
        }
        HEAD_ICON_IDS.remove(creeper.getUUID());
        return null;
    }

    /** 属于这只苦力怕的图标标签 —— 用 UUID 精确认领，不依赖包围盒 */
    private static String ownerTag(Creeper creeper) {
        return HEAD_ICON_OWNER_PREFIX + creeper.getUUID();
    }

    /** 收掉头顶那个图标（球甩出去了、或者手里不再是球） */
    private static void removeHeadIcon(Creeper creeper) {
        // ⚠️ 两路并进：
        //   1. 按 **UUID 标签精确删** —— 不依赖包围盒，死亡后依然有效
        //   2. 老的「就近删」保留作兜底 —— 覆盖「图标是旧版本建的、没有 owner 标签」的情况
        // ① 走记录表 —— 精确、便宜
        Display.ItemDisplay recorded = headIconFromRecord(creeper);
        if (recorded != null) {
            recorded.discard();
        }
        HEAD_ICON_IDS.remove(creeper.getUUID());

        // ② 兜底：按标签在小范围内找一遍（覆盖「记录表丢了但图标还在」的情况）
        String tag = ownerTag(creeper);
        if (creeper.level() instanceof ServerLevel level) {
            for (Display.ItemDisplay icon : level.getEntitiesOfClass(
                    Display.ItemDisplay.class, creeper.getBoundingBox().inflate(8.0D))) {
                if (icon.entityTags().contains(tag)) {
                    icon.discard();
                }
            }
        }
        // ③ 2 格内的散落图标 —— ⚠️ **必须校验归属**：这里原来只看全局 HEAD_ICON_TAG，
        //    不问是谁的图标就删，两只持球苦力怕挨在一起时会把**别人**头顶那个一起删掉。
        for (Display.ItemDisplay icon : creeper.level()
                .getEntitiesOfClass(Display.ItemDisplay.class, creeper.getBoundingBox().inflate(2.0D))) {
            if (!icon.entityTags().contains(HEAD_ICON_TAG)) {
                continue;
            }
            if (icon.entityTags().contains(tag)) {
                continue;   // 自己的：上面那轮已经精确收过了
            }
            // 带 owner 标签但不是自己 → 妥妥是**别的**苦力怕的图标
            if (icon.entityTags().stream().anyMatch(t -> t.startsWith(HEAD_ICON_OWNER_PREFIX))) {
                continue;
            }
            // 没有 owner 标签的旧图标，再看它有没有被别的持球苦力怕登记在 HEAD_ICON_IDS 里
            if (HEAD_ICON_IDS.containsValue(icon.getId())) {
                continue;
            }
            icon.discard();
        }
    }

    // ===== 爆炸推球 =====

    /**
     * 爆炸把附近的球打飞（作者指定）。
     *
     * <p>原版爆炸会给生物、掉落物施加击退，但<b>不推投射物</b> ——
     * 所以这里自己扫一遍范围内的球，按「离爆心越近推得越狠」给一个冲量。</p>
     */
    public static void pushNearbyBalls(Level level, Creeper source, float radius) {
        pushNearbyBalls(level, source, radius, source.getTarget());
    }

    public static void pushNearbyBalls(Level level, Creeper source, float radius,
                                       @Nullable LivingEntity aimTarget) {
        double cx = source.getX();
        // ⚠️ 爆心高度**必须与投掷起点一致**（作者 2026-10-09 反馈「轻球会从头顶飞过去」）。
        //
        //    `BallMobAI.throwBall` 已经把投掷起点从「脚底」改成「身体中部」
        //    （`getY() + getBbHeight() * 2/3`），但这里还留在 `getY(0.0625)` 的脚底 ——
        //    于是「爆心 → 球」的相对方向偏上，推力把球顶过了头顶。
        double cy = source.getY() + source.getBbHeight() * 2.0D / 3.0D;
        double cz = source.getZ();
        double reach = radius * 2.0D;
        AABB box = new AABB(cx - reach, cy - reach, cz - reach, cx + reach, cy + reach, cz + reach);

        for (BallProjectile ball : level.getEntitiesOfClass(BallProjectile.class, box)) {
            Vec3 delta = new Vec3(ball.getX() - cx, ball.getY() - cy, ball.getZ() - cz);
            double dist = delta.length();
            if (dist >= reach) {
                continue;   // 作者 2026-12-16：超距球直接跳过（绝不定死在半空）
            }
            if (dist < 0.05D) {
                // 球几乎就压在爆心上：这时「从爆心指向球」的方向是没有意义的（长度接近 0），
                // 早先用的是「向上」兜底 —— 结果就是球被顶得垂直冲天（作者反馈的「球上天了」）。
                // 改成沿它自己的飞行方向推；实在没速度才随机一个水平方向。
                Vec3 velocity = ball.getDeltaMovement();
                if (velocity.lengthSqr() > 1.0E-4D) {
                    delta = velocity.normalize();
                } else {
                    double a = ball.getRandom().nextDouble() * (Math.PI * 2.0D);
                    delta = new Vec3(Math.cos(a), 0.0D, Math.sin(a));
                }
                dist = 1.0D;
            }
            // 【爆炸推球】触发概率（当前 100% 必触发；以后调这个常量即可）
            // 力度 = **这颗球手扔速度的 5 倍**（作者指定），再按距爆心线性衰减。
            double handThrow = BallBehavior.profileFor(ball.getItem()).physicalVelocity();
            double strength = Config.creeperPushHandMultiplier() * handThrow
                    * (1.0D - Math.min(1.0D, dist / reach));

            // ⚠️ 这里是 **直接设定速度**，不是 push() 累加 ——
            //    球有自己的重量 / 阻力那套物理，叠加式的冲量会被它们很快吃掉，
            //    表现就是「被炸了却飞不远」。
            Vec3 direction;
            if (aimTarget != null) {
                // ⚠️ 方向用「爆心 → 目标」，不是「爆心 → 球」（作者 2026-10-07 报「特别容易偏」）。
                //
                // 后者的问题：球只要有一点点偏离连线（散布、上一 tick 的位移、重力下坠），
                // 这点偏差就会被当成推力方向，于是**越推越偏**，一路放大。
                // 改用目标方向之后，无论球当前在哪，推力永远朝着目标 ——
                // 等于拿爆炸把球「钉」在连线上打出去。
                Vec3 toTarget = new Vec3(aimTarget.getX() - cx,
                        aimTarget.getY() + aimTarget.getBbHeight() / 3.0D - cy,
                        aimTarget.getZ() - cz);
                direction = toTarget.lengthSqr() < 1.0E-4D ? delta.normalize() : toTarget.normalize();
            } else {
                direction = delta.normalize();
            }

            // 垂直分量按方向给，不再额外压制 —— 方向已经由目标决定，
            // 再压一次只会让球朝地面偏（原来那套 maxVy 是给「爆心→球」兜底时加的）
            double vy = direction.y * strength + strength * 0.10D;

            ball.setSettled(false);   // 作者 2026-12-16：静止在地上的球也要能被炸飞
            double before = ball.getDeltaMovement().length();
            ball.setDeltaMovement(direction.x * strength, vy, direction.z * strength);

            // ===== 标记「这颗球被苦力怕的爆炸加速过」（作者 2026-12-07）=====
            //
            // 三个条件缺一不可：
            //  · 不是流星锤锤头（它不是「子弹」，被炸飞也不该算徒手接弹）；
            //  · owner 就是这只苦力怕（**排除玩家扔在地上被爆炸波及的球** ——
            //    不然玩家自己丢一颗、点燃苦力怕、接住，就能白拿那条挑战成就）；
            //  · strength > 0（离爆心太远、力度衰减到 0 的不算「加速」）。
            if (!(ball instanceof com.mcmodworkspace.rotationcraft.entity.FlailHeadEntity)
                    && ball.getOwner() == source
                    && strength > 0.0D) {
                ball.markCreeperBlastBoosted();
            }
            double after = ball.getDeltaMovement().length();

            // 诊断：速度这块到底有没有被限制，看这两行就知道了。
            // （查过一遍：代码里没有速度钳制，唯一的上限 RETURN_MAX_SPEED 只用于「空气动力球回家」）
            RotationCraft.LOGGER.debug("[ball] 爆炸推球：速度 {} → {}（距爆心 {}，强度 {}，波及半径 {}）",
                    before, after, dist, strength, reach);
        }
    }
}