package com.mcmodworkspace.rotationcraft;

import org.jetbrains.annotations.Nullable;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import com.mcmodworkspace.rotationcraft.entity.BallWisdomHelper;
import com.mcmodworkspace.rotationcraft.entity.DripstoneShard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <b>第十三批的击中类 / 组合类词条</b>（作者 2026-10-15 定稿）。
 *
 * <h2>里面有什么</h2>
 * <ul>
 *   <li><b>【敛财】</b> 绿宝石球（「其它特殊」类）—— 击中生物时给它挂【腰缠万贯】（10 秒）。
 *       效果本体在 {@link MoneyEffect}，这里只负责施加。</li>
 *   <li><b>【尖刺】</b> 滴水石球（「其它特殊」类）—— 击中 / 碰撞 / 破碎时，以垂直于速度的面为基准面，
 *       朝 8 个方向、与速度反向成 60° 角、最高点 2 格，射出 8 枚滴水石锥
 *       （{@link DripstoneShard}，基础伤害 3）。</li>
 *   <li><b>【招蜂引蝶 N】</b> 蜜饯球（<b>数值类特性</b>）—— 击中时召唤 N 只仇恨目标的蜜蜂（血量 5），
 *       并把目标的仇恨强制转移到它们身上。</li>
 *   <li><b>【封印】</b> 符箓球（「其它特殊」类）—— 封玩家快捷栏一件 3 秒 / 封怪物 10 秒
 *       （不能攻击、也不能捡球，手里的球全掉出来）。</li>
 *   <li><b>【滋养】</b> 蜜饯球的<b>组合类</b>特性词条 —— 回收成功那一刻按概率给主人 3 秒生命恢复。</li>
 * </ul>
 *
 * <h2>26.2 的包名差异（踩过，记下来）</h2>
 * <ul>
 *   <li>蜜蜂是 {@code net.minecraft.world.entity.animal.bee.Bee}（不在 {@code animal} 根下）</li>
 *   <li>{@code ItemCooldowns.addCooldown} 收的是 <b>ItemStack</b>，不是 Item</li>
 *   <li>实体定位用 {@code snapTo}，没有 {@code moveTo}</li>
 * </ul>
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallExtraTraits {

    private BallExtraTraits() {
    }

    // ===== 常量（作者指定的数值）=====

    /** 【敛财】：【腰缠万贯】的时长 —— 200 刻 = 10 秒 */
    public static final int MONEY_TICKS = 200;

    /** 【滋养】：生命恢复的时长 —— 60 刻 = 3 秒 */
    public static final int NURTURE_TICKS = 60;

    /** 【招蜂引蝶】：蜜蜂的血量 —— 单一真源在 {@code SummonedBee.HEALTH}（作者 2026-10-15 下调：5 → 3） */
    public static final float BEE_HEALTH = (float) com.mcmodworkspace.rotationcraft.entity.SummonedBee.HEALTH;

    /** 【招蜂引蝶】：蜜蜂的召唤半径 */
    private static final double BEE_SPAWN_RADIUS = 1.6D;

    /**
     * 这只蜜蜂是不是【招蜂引蝶】召唤出来的。
     *
     * <p>⚠️ 作者 2026-10-16 把它<b>做成了独立生物</b>（{@code rotation_craft:summoned_bee}，
     * 见 {@link com.mcmodworkspace.rotationcraft.entity.SummonedBee}）—— 所以判据从原来的
     * 「记分板标签」换成了<b>实体类型</b>，一劳永逸：不用再在生成时打标签、
     * 也不用担心标签丢失。{@code BallProjectile.canHitEntity} 靠它做到「球不打自己召唤的蜂」。</p>
     */
    public static boolean isSummonedBee(Entity entity) {
        return entity instanceof com.mcmodworkspace.rotationcraft.entity.SummonedBee;
    }

    /** 蜜蜂血量在 tooltip 里的显示文本（3.0 → "3"） */
    public static String beeHealthText() {
        return Config.beeHealth() == Math.round(Config.beeHealth())
                ? String.valueOf((int) Config.beeHealth())
                : String.valueOf(Config.beeHealth());
    }

    /** 【尖刺】：滴水石锥的数量 —— 8 个方向 */
    public static final int SPIKE_COUNT = 8;

    /** 【尖刺】：与「速度反方向」的夹角（作者指定 60°） */
    public static final double SPIKE_ANGLE_DEG = 60.0D;

    /** 【尖刺】：最高点高度（作者指定 2 格） */
    public static final double SPIKE_APEX = 2.0D;

    /**
     * 原版投掷物的默认重力（{@code ThrowableProjectile.getDefaultGravity()} = 0.03）。
     *
     * <p>「最高点 2 格」要反推竖直初速度，用的就是这个数：
     * {@code v = sqrt(2 * g * h)}。</p>
     */
    private static final double THROWN_GRAVITY = 0.03D;

    /** 【尖刺】：初速度的夹取区间 —— 免得某些朝向算出让锥子瞬移的极端值 */
    private static final double SPIKE_MIN_SPEED = 0.15D;
    private static final double SPIKE_MAX_SPEED = 1.10D;

    /** 【封印】：封玩家快捷栏的时长 —— 60 刻 = 3 秒 */
    public static final int SEAL_PLAYER_TICKS = 60;

    /** 【封印】：封怪物攻击的时长 —— 200 刻 = 10 秒 */
    public static final int SEAL_MOB_TICKS = 200;

    /** 这颗球是不是「组合球」（组合类词条只在它身上生效） */
    public static boolean isComboBall(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == ModItems.COMBO_BALL.get();
    }

    // ===== 【敛财】=====

    /**
     * 给被击中者挂【腰缠万贯】。
     *
     * <p>作者指定「最大 1 级」⇒ 一律 {@code amplifier = 0}；
     * 已经有更长的同效果时不缩短它（重复命中只延不缩）。</p>
     */
    public static void applyMoney(LivingEntity victim, LivingEntity source) {
        MobEffectInstance now = victim.getEffect(ModEffects.MONEY);
        if (now != null && now.getDuration() >= Config.moneyTicks()) {
            return;
        }
        victim.addEffect(new MobEffectInstance(ModEffects.MONEY, Config.moneyTicks(),
                MoneyEffect.MAX_AMPLIFIER, false, true, true), source);
    }

    // ===== 【招蜂引蝶 N】=====

    /**
     * 召唤 {@code count} 只「被召唤的蜜蜂」，全部锁定 {@code victim}。
     *
     * <p>作者要求「这些蜜蜂会强制转移目标的仇恨到他们身上」——
     * 所以既让蜜蜂锁定目标，也主动把目标当前的攻击目标设成蜜蜂，
     * 保证仇恨立刻转移过去，而不是等它挨一下才反应。</p>
     *
     * <h2>2026-10-16 起改用独立生物</h2>
     * <p>作者要求把它做成独立生物 {@code rotation_craft:summoned_bee}
     * （见 {@link com.mcmodworkspace.rotationcraft.entity.SummonedBee}）——
     * 于是这里<b>不需要</b>再维护任何静态状态：</p>
     * <ul>
     *   <li>名字：实体类型自带（{@code entity.rotation_craft.summoned_bee}）</li>
     *   <li>8 秒寿命 + 烟雾 + 无掉落：实体自己的 {@code tick()}</li>
     *   <li>无限攻击：实体覆写的 {@code doHurtTarget}</li>
     *   <li>不仇恨召唤者：实体覆写的 {@code canAttack}</li>
     * </ul>
     * <p>这里只剩「摆位置、设召唤者、设目标」三件事。</p>
     */
    /** 局部并发安全帽：召唤蜜蜂时半径内最多允许存在的数量 */
    private static final int MAX_NEARBY_SUMMONED_BEES = 64;
    public static void summonBees(ServerLevel level, LivingEntity victim, int count,
                                  net.minecraft.world.entity.Entity summoner, boolean truePhysical) {
        if (count <= 0) {
            return;
        }
        int existing = level.getEntitiesOfClass(com.mcmodworkspace.rotationcraft.entity.SummonedBee.class,
                victim.getBoundingBox().inflate(24.0D), e -> e.isAlive() && !e.isRemoved()).size();
        int allowed = Math.min(count, Math.max(0, MAX_NEARBY_SUMMONED_BEES - existing));
        if (allowed <= 0) {
            return;
        }
        for (int i = 0; i < allowed; i++) {
            var bee = ModEntities.SUMMONED_BEE.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (bee == null) {
                continue;
            }
            double angle = (Math.PI * 2.0D / allowed) * i;
            bee.snapTo(victim.getX() + Math.cos(angle) * Config.beeSpawnRadius(),
                    victim.getY() + 1.0D,
                    victim.getZ() + Math.sin(angle) * Config.beeSpawnRadius(),
                    victim.getYRot(), 0.0F);
            // ⚠️ 必须先改属性里的 MAX_HEALTH 再 setHealth（作者 2026-12-07 修）——
            //    原版蜜蜂的属性上限是 10，配置默认 3 恰好没暴露问题；
            //    一旦把 traits.bees.health 调高（比如 20），setHealth(20) 会被属性上限
            //    夹回 10 —— 那条配置等于没用。
            bee.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                    .setBaseValue(Config.beeHealth());
            bee.setHealth(Config.beeHealth());
            bee.setSummoner(summoner);          // 召唤者 = 球的主人（它绝不打他）
            // 【穿甲】联动：源球带【穿甲】时，蜜蜂咬的这一口也走「真实物理伤害」
            bee.setTruePhysical(truePhysical);
            bee.resetLife();                    // 8 秒寿命从头算
            bee.setTarget(victim);
            level.addFreshEntity(bee);
            // 仇恨反向转移的**第一次**设置；之后由 SummonedBee.tick() 每刻维持 ——
            // 只设一次是不够的：怪的目标会被它自己的 AI 很快改掉（作者 2026-10-16 指出）。
            if (victim instanceof Mob mob) {
                mob.setTarget(bee);
            }
        }
        level.playSound(null, victim.blockPosition(), SoundEvents.BEE_LOOP,
                SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    // ===== 【尖啸】（回响球专属，作者 2026-10-16 指定）=====

    /**
     * 【尖啸】：<b>路径上的伤害与击飞</b>生效半径 —— 作者 2026-10-16 改为 <b>3 格</b>
     * （原先是 7，与落点同值）。
     */
    public static final double SHRIEK_PATH_RADIUS = 3.0D;

    /**
     * 【尖啸】：<b>落点的效果与特效</b>半径 —— 作者 2026-10-16 改为 <b>10 格</b>。
     */
    public static final double SHRIEK_IMPACT_RADIUS = 10.0D;

    /**
     * 【尖啸】：射线的<b>距离上限</b> —— <b>64 格</b>（受 Config.shriekMaxRange 控制，默认 64）。
     *
     * <p>一路没撞到方块时，就把「起点沿速度方向 64 格」那一点当成终点：
     * 在那里触发落点判定（落点效果、音波、球停下），而不是继续往前飞。</p>
     *
     * <p>⚠️ 这条是为<b>末地</b>准备的 —— 末地有大量没有方块的虚空，
     * 射线会一路 MISS。若不设上限，球会被直接放到极远处（甚至飞出世界边界），
     * 那就是作者要防的 bug。</p>
     */
    private static final double SHRIEK_MAX_RANGE = 64.0D;

    /** 【尖啸】：路径伤害（作者指定 5） */
    public static final float SHRIEK_PATH_DAMAGE = 10.0F;   // 作者 2026-10-18：5 -> 10

    /** 【尖啸】：落点范围伤害 —— 作者 2026-10-16 改为 <b>15</b>（原先是 10） */
    public static final float SHRIEK_IMPACT_DAMAGE = 20.0F;   // 作者 2026-10-18：15 -> 20

    /**
     * 【尖啸】：击飞力度 —— 作者 2026-10-16 要求「<b>稍微增大</b>」。
     * 水平分量与竖直分量分开放，方便单独调。
     */
    private static final double SHRIEK_KNOCK_HORIZONTAL = 1.35D;
    private static final double SHRIEK_KNOCK_VERTICAL = 0.70D;

    /** 【尖啸】：落点音波扩散的帧数 —— 球每刻推进一帧，走完就停 */
    public static final int SHRIEK_WAVE_FRAMES = 10;

    /**
     * 【尖啸】期间给球用的<b>极高速度</b> —— 目的是让「按速度缩放」的词条吃到高倍率
     * （作者 2026-10-16 要求「把路径与数值的计算一并纳入」）。
     *
     * <p>最直接的一个是【感应】：积热效率 = {@code 速度 / physicalVelocity()}
     * （见 {@code BallProjectile.heatEfficiency()}，出手速度约 1.5 格/刻），
     * 取 <b>32</b> 就是约 <b>21 倍</b>效率 —— 一步就把范围内目标的温度顶到阈值以上。</p>
     *
     * <p>⚠️ 它必须与 {@link #SHRIEK_SUBSTEPS} 一起看：<b>一步的位移 = 速度 × 1 刻</b>，
     * 两者相乘才是这一趟飞出的距离。<b>32 × 8 = 256 格</b>，正好等于
     * {@link #SHRIEK_MAX_RANGE} —— 也就是「一 tick 内飞满射程」，视觉上仍是「瞬间抵达」，
     * 但又不会一步跨出世界、也不会跳过薄墙。</p>
     *
     * <p>⚠️ 它<b>只活在这一趟尖啸里</b>：球落地后由正常的落定体系接管，不会留下「极速球」。</p>
     */
    private static final double SHRIEK_SPEED_FOR_TRAITS = 32.0D;

    /**
     * <b>【尖啸】</b> —— 回响球投出后的那一下。
     *
     * <h2>规格（作者 2026-10-16 二次修订后的定稿）</h2>
     * <ul>
     *   <li><b>无飞行过程</b>：投出的第一刻就把整条轨迹算完，玩家看到的是「瞬间抵达」；</li>
     *   <li><b>路径上的生物</b>：只吃 <b>5</b> 点伤害 + 被<b>击飞</b>（力度比原先稍大），
     *       生效半径 <b>3 格</b>；<b>不再施加任何 debuff</b>
     *       （作者 2026-10-16：「对路径上的生物不再造成 debuff」）；</li>
     *   <li><b>每个碰撞点</b>（含最终落点）：半径 <b>10 格</b>内吃 <b>15</b> 点范围伤害，
     *       并施加这一整套效果 ——
     *       黑暗 20s、失明2 20s、震荡3 20s、发光 2:00、缓慢3 40s、虚弱4 1:00、漂浮 5s；
     *       同时播放音效并产生音爆范围；</li>
     *   <li><b>弹射</b>：球的弹射不为 0 时，撞墙后按弹射反射<b>继续飞</b>，
     *       整条反弹轨迹<b>一并算完</b>，每一段都走上面那套路径 / 落点判定。</li>
     * </ul>
     *
     * <h2>实现要点</h2>
     * <ol>
     *   <li><b>迭代射线</b>：一段一段地 {@code clip}，撞到方块就按面法线做镜面反射、
     *       速度按 {@code bounce / 10} 衰减，继续下一段；反弹次数上限就是弹射档位。</li>
     *   <li><b>绝不误伤主人</b>：两条判定都剔除球的 owner ——
     *       球是在主人身边出手的，他本人必然落在起点那一段的范围里。</li>
     *   <li>路径判定用<b>点到线段的距离</b>，不是包围盒 —— 路径可以是斜的。</li>
     * </ol>
     *
     * @return 落点扩散动画还需要走几帧（0 表示不播）
     */
    public static Vec3 computeShriekPostBounceDir(
        Vec3 incomingDir, Vec3 faceNormal, @Nullable Vec3 steeredDir) {
    Vec3 n = faceNormal.lengthSqr() > 1.0E-9D ? faceNormal.normalize() : new Vec3(0.0D, 1.0D, 0.0D);
    double dot = incomingDir.dot(n);
    Vec3 reflected = incomingDir.subtract(n.scale(2.0D * dot));
    if (reflected.lengthSqr() < 1.0E-9D) {
        return Vec3.ZERO;
    }
    Vec3 reflectedUnit = reflected.normalize();
    if (steeredDir != null && steeredDir.lengthSqr() > 1.0E-9D) {
        Vec3 steeredUnit = steeredDir.normalize();
        if (steeredUnit.dot(n) > 0.05D) {
            return steeredUnit;
        }
    }
    return reflectedUnit;
}

public static double projectOntoSegment(Vec3 point, Vec3 segStart, Vec3 segDir, double segLen) {
    if (segLen <= 0.0D || segDir.lengthSqr() < 1.0E-9D) {
        return 0.0D;
    }
    double t = point.subtract(segStart).dot(segDir.normalize());
    return Math.max(0.0D, Math.min(segLen, t));
}

public static int shriek(BallPhysicsCore ball, ServerLevel level, boolean armorPiercing) {
        Vec3 velocity = ball.getDeltaMovement();
        if (velocity.lengthSqr() < 1.0E-6D) {
            return 0;   // 没速度就不知道该往哪飞
        }

        // ===== 【尖啸】= 几何射线算完整条轨迹（作者 2026-10-17 定的方案）=====
        //
        // ⚠️⚠️ **这一版把「让球真的按极速飞」整个回退了**，原因很具体：
        //    那套做法让球在一 tick 内飞完 256 格，于是**路径音波只在同一帧出现**
        //    （玩家看不到那一道光），而落点判定又跟着每 tick 乱跑。
        //
        //    作者给的方案是**两边分开算**：
        //      · **轨迹**走回这里的几何射线 —— 一 tick 内迭代算出整条路径
        //        （含反弹），每一段都当场画音波、结算路径伤害，末端结算落点音爆。
        //        这样「一道音波」是确定的、看得见的。
        //      · **词条的数值相互作用**不靠真速度，改由 `BallProjectile.shriekSpeedBoost()`
        //        给一个「等效 1 刻 256 格」的速度倍率，凡是按速度缩放的词条
        //        （最典型【感应】的积热效率）都按那个算。
        //
        //    两边互不牵制：球的实际弹道一点没变，词条该吃满的还是吃满。
        Vec3 from = ball.position();

        // ===== 本趟的【穿透】额度（作者 2026-12-06）=====
        //
        // 决定「尖啸路径上的生物能不能穿过去」。
        //   · 完整回响球 / 回响流星锤：profile 里是【穿透 999】→ 畅通无阻
        //   · 回响-粘液组合球：被互斥表把 penetration 清零 → 0 → 第一个生物就被挡住
        //
        // ⚠️ 取 max 是因为两条来源都可能给值：发射时算好的同步位、以及球自带的词条。
        // ⚠️ 只用 getPierceLevel()：它内部已经做了「同步位优先、否则回退 profile().penetration()」，
        //    效果等价于取 max，而且不用把 BallPhysicsCore 的 profile() 开成 public。
        int pierceBudget = Math.max(0, ball.getPierceLevel());

        Entity owner = ball.getOwner();
        // 段数上限 = max(弹射档位, 带【智慧】时的最少段数)。
        //
        // ⚠️ 原来只取弹射档位 —— 而回响球本体是**弹射 0**，于是循环只跑一段，
        //    【智慧】就算被算进来也只能拐一次，做不到主人要的
        //    「直线飞出一段 → 索敌转向 → 延伸一段后拐回 → 再重复一次」。
        //    带【智慧】时至少给 SHRIEK_WISDOM_MIN_SEGMENTS 段，才有拐回来的余地。
        int wisdomSegments = ball.hasWisdom() ? SHRIEK_WISDOM_MIN_SEGMENTS : 0;
        int maxBounces = Math.max(Math.max(0, ball.getBounce()), wisdomSegments);
        Vec3 cursor = from;
        Vec3 dir = velocity.normalize();

        // ===== 【尖啸】射程上限：默认 64 格（Config.shriekMaxRange），**有绳长约束的锤头到线长就收尾** =====
        //
        // ⚠️⚠️ 作者 2026-11-18 报「打空气时回归会慢」。
        //
        //   根因：射程上限原为 256 格。一路没撞到方块时，终点就取射程末端那个点，
        //   而循环末尾的 `shriekLand(lastPoint, null)` 会把锤头**直接钉在那儿**。
        //   锤头是被绳子拴着的 —— 被扔到射程末端之后线长判定必然被越过，
        //   接下来全靠绳子把它一路拽回 30 格球面，那一段就是玩家感觉到的「回归非常慢」。
        //   撞到方块时没这个问题：射线先撞墙，落点本来就在 30 格内。
        //
        //   修法：把「线长上限」当成一道**一次性屏障** —— 射线走到那儿就收尾，
        //   等价于撞到东西，`shriekLand` 照常结算落点，之后锤头就停在 30 格内、回归正常。
        //   屏障只活这一趟：`range` 是本次调用里的局部量，算完即弃，
        //   不需要往世界里生成任何实体，也就没有「撞完要清掉」的收尾问题。
        //
        //   **球本体（没有绳子）完全不受影响** —— 它没有「线长」这回事，
        //   下面这个 instanceof 不进，`range` 仍是 Config.shriekMaxRange()（默认 64）。
        double range = Config.shriekMaxRange();
        if (ball instanceof com.mcmodworkspace.rotationcraft.entity.FlailHeadEntity ropeHead) {
            // 屏障立在「以主人为圆心、半径 = 线长」的那个球面上 —— 所以量的是**剩余绳长**：
            // 锤头此刻离主人 d 格，它最多还能往外飞 (线长 - d) 格，而不是固定 30 格。
            // （固定 30 会算错：出手点本身就在主人前方几格，射满 30 会落到 35 格上，照样超线长。）
            double rope = Math.max(1.0D, ropeHead.maxRopeLength());
            double used = owner != null
                    ? owner.getEyePosition().distanceTo(from)
                    : from.distanceTo(ball.position());
            range = Math.max(0.0D, Math.min(range, rope - used));
        }

        // ★ 每步开头检查【智慧】追踪/折射；撞墙后先反射再考虑转向
        Vec3 lastPoint = from;
        ball.recordShriekPathPoint(from);
        Vec3 lastRecorded = from;
        double remainingRange = range;
        @Nullable Direction lastFace = null;
        Vec3 lastDir = dir;
        java.util.Set<java.util.UUID> shriekVisited = new java.util.HashSet<>();
        int wisdomRefractTotal = ball.hasWisdom()
                ? Math.max(SHRIEK_WISDOM_MIN_SEGMENTS, ball.getWisdomRemainingForShriek()) : 0;
        int wisdomRefractLeft = wisdomRefractTotal;
        int maxSteps = maxBounces + wisdomRefractTotal * 2 + 2;
        int wallBounceUsed = 0;

        for (int step = 0; step < maxSteps && remainingRange > 1.0E-3D; step++) {
            Vec3 naturalTo = clipToLoadedOnly(level, cursor, cursor.add(dir.scale(remainingRange)));
            BlockHitResult naturalHit = level.clip(new ClipContext(cursor, naturalTo,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            boolean miss = naturalHit.getType() == HitResult.Type.MISS;
            BlockHitResult hit = naturalHit;
            Vec3 end = miss ? naturalTo : naturalHit.getLocation();
            Entity blockedEntity = null;
            boolean directSegmentDone = false;
            boolean chainContinued = false;

            if (wisdomRefractLeft > 0 && !ball.isStickReadyForAttach()) {
                LivingEntity directTarget = BallWisdomHelper.findShriekWisdomTarget(ball, level, cursor, shriekVisited);
                if (directTarget != null) {
                    Vec3 targetCenter = directTarget.getBoundingBox().getCenter();
                    Vec3 toTarget = targetCenter.subtract(cursor);
                    if (toTarget.lengthSqr() > 1.0E-9D) {
                        dir = toTarget.normalize();
                    }
                    BlockHitResult targetHit = level.clip(new ClipContext(cursor, targetCenter,
                            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
                    boolean targetMiss = targetHit.getType() == HitResult.Type.MISS;
                    Vec3 targetEnd = targetMiss ? targetCenter : targetHit.getLocation();
                    double targetLen = cursor.distanceTo(targetEnd);
                    boolean canChain = targetMiss && remainingRange - targetLen > 1.0E-3D && pierceBudget > 0;
                    boolean hitWallOrFinal = !targetMiss || !canChain;
                    shriekSegment(ball, level, cursor, targetEnd, armorPiercing, owner, targetMiss, hitWallOrFinal);
                    ball.recordShriekPathPoint(targetEnd);
                    lastRecorded = targetEnd;
                    shriekVisited.add(directTarget.getUUID());
                    wisdomRefractLeft--;
                    if (canChain) {
                        pierceBudget--;
                        remainingRange -= targetLen;
                        cursor = targetEnd;
                        lastPoint = targetEnd;
                        lastFace = null;
                        lastDir = dir;
                        chainContinued = true;
                    } else {
                        directSegmentDone = true;
                        end = targetEnd;
                        hit = targetHit;
                        miss = targetMiss;
                        blockedEntity = targetMiss ? directTarget : null;
                    }
                }
                if (chainContinued) {
                    continue;
                }
                if (!directSegmentDone) {
                    double wisdomRadius = Config.wisdomRadius();
                    LivingEntity midTarget = null;
                    double bestT = Double.MAX_VALUE;
                    Vec3 bestTurn = null;
                    double naturalLen = cursor.distanceTo(end);
                    if (naturalLen > 0.35D) {
                        AABB capsule = new AABB(cursor, end).inflate(wisdomRadius);
                        for (LivingEntity cand : level.getEntitiesOfClass(LivingEntity.class, capsule)) {
                            Vec3 candCenter = cand.getBoundingBox().getCenter();
                            double t = projectOntoSegment(candCenter, cursor, dir, naturalLen);
                            if (t <= 0.25D || t >= naturalLen - 0.1D) {
                                continue;
                            }
                            Vec3 turnPoint = cursor.add(dir.scale(t));
                            if (candCenter.distanceTo(turnPoint) > wisdomRadius) {
                                continue;
                            }
                            if (!BallWisdomHelper.isShriekWisdomCandidate(ball, level, cand, turnPoint, shriekVisited)) {
                                continue;
                            }
                            if (BallWisdomHelper.isBetterShriekCandidate(ball, cand, t, midTarget, bestT)) {
                                midTarget = cand;
                                bestT = t;
                                bestTurn = turnPoint;
                            }
                        }
                    }
                    if (midTarget != null && bestTurn != null) {
                        shriekSegment(ball, level, cursor, bestTurn, armorPiercing, owner, true, false);
                        ball.recordShriekPathPoint(bestTurn);
                        lastRecorded = bestTurn;
                        remainingRange -= bestT;
                        cursor = bestTurn;
                        lastPoint = bestTurn;
                        lastFace = null;
                        lastDir = dir;
                        continue;
                    }
                }
            }

            if (!directSegmentDone) {
                Vec3 segEnd = end;
                {
                    final Vec3 segStart = cursor;
                    net.minecraft.world.phys.AABB sweep = new net.minecraft.world.phys.AABB(segStart, end).inflate(0.3D);
                    final Vec3 segEndRef = end;
                    List<net.minecraft.world.phys.EntityHitResult> entityHits = new ArrayList<>();
                    for (Entity candidate : level.getEntities(ball, sweep,
                            e -> e.isAlive() && !e.isRemoved() && e.isPickable() && e != owner
                            && (!(e instanceof BallPhysicsCore otherBall)
                            || (!otherBall.isDandruffSpraying() && !otherBall.isStickActive()
                            && !ProjectileDamageLogic.sameVolleyGraceBlocksHit(ball.tickCount, otherBall.tickCount,
                            owner != null && owner == otherBall.getOwner()))))) {
                        java.util.Optional<Vec3> clip = candidate.getBoundingBox().inflate(0.3D).clip(segStart, segEndRef);
                        clip.ifPresent(point -> entityHits.add(new net.minecraft.world.phys.EntityHitResult(candidate, point)));
                    }
                    entityHits.sort(java.util.Comparator.comparingDouble(h -> segStart.distanceToSqr(h.getLocation())));
                    for (net.minecraft.world.phys.EntityHitResult eh : entityHits) {
                        if (pierceBudget > 0) {
                            pierceBudget--;
                            continue;
                        }
                        blockedEntity = eh.getEntity();
                        segEnd = eh.getLocation();
                        break;
                    }
                }
                shriekSegment(ball, level, cursor, segEnd, armorPiercing, owner, miss && blockedEntity == null, true);
                ball.recordShriekPathPoint(segEnd);
                lastRecorded = segEnd;
                if (ball.isStickReadyForAttach() && (blockedEntity != null || !miss)) {
                    Vec3 attachPoint = blockedEntity != null ? segEnd : end;
                    if (ball.tryStickAt(level, attachPoint, blockedEntity, blockedEntity != null ? null : hit)) {
                        return 1;
                    }
                }
                if (blockedEntity != null) {
                    lastFace = null;
                    lastDir = dir;
                    lastPoint = segEnd;
                    remainingRange = 0.0D;
                    break;
                }
            } else {
                if (ball.isStickReadyForAttach() && (blockedEntity != null || !miss)) {
                    BlockHitResult stickHit = blockedEntity != null ? null : hit;
                    if (ball.tryStickAt(level, end, blockedEntity, stickHit)) {
                        return 1;
                    }
                }
                if (blockedEntity != null) {
                    lastFace = null;
                    lastDir = dir;
                    lastPoint = end;
                    remainingRange = 0.0D;
                    break;
                }
            }
            lastPoint = end;
            double segLength = cursor.distanceTo(end);
            remainingRange -= segLength;

            if (miss) {
                lastFace = null;
                lastDir = dir;
                if (segLength <= 1.0E-6D || remainingRange <= 1.0E-3D) {
                    break;
                }
                cursor = end;
                continue;
            }

            lastFace = hit.getDirection();
            lastDir = dir;
            double nx = hit.getDirection().getStepX();
            double ny = hit.getDirection().getStepY();
            double nz = hit.getDirection().getStepZ();
            Vec3 faceNormal = new Vec3(nx, ny, nz);
            Vec3 nextCursor = end.add(nx * 0.05D, ny * 0.05D, nz * 0.05D);
            Vec3 steered = null;
            if (wisdomRefractLeft > 0) {
                steered = steerPathWithExclude(ball, level, nextCursor, shriekVisited);
            }
            Vec3 bouncedDir = computeShriekPostBounceDir(dir, faceNormal, steered);
            if (bouncedDir.lengthSqr() < 1.0E-9D) {
                break;
            }
            if (wallBounceUsed >= maxBounces) {
                break;
            }
            wallBounceUsed++;
            dir = bouncedDir;
            cursor = nextCursor;
        }
        // ④ 整条轨迹已算完 ⇒ 球停在最后落点
        if (lastPoint.distanceToSqr(lastRecorded) > 1.0E-4D) {
            ball.recordShriekPathPoint(lastPoint);
        }
        ball.shriekLand(lastPoint, lastFace, lastDir);
        return SHRIEK_WAVE_FRAMES;
    }

    /**
     * 【尖啸】一 tick 内多跑的步数。
     *
     * <p>⚠️ 与 {@link #SHRIEK_SPEED_FOR_TRAITS} 相乘 = 这一趟飞出的距离：
     * 32 × 8 是词条增益的基准位移，实际射程由 {@link Config#shriekMaxRange()} 控制（默认 64）。
     * 步数不能再小（一步会跨过薄墙），速度也不能再大（会越过射程）。</p>
     */
    private static final int SHRIEK_SUBSTEPS = 8;

    /**
     * 带【智慧】的尖啸球<b>至少走几段射线</b>。
     *
     * <p>每段之后都会问一次 {@code shriekSteer} 要不要改方向（见 {@code shriek()}）。
     * 取 3 = 「直线飞出一段 → 拐一次 → 再拐一次」，对应作者要的
     * 「延伸一段后拐回 → 再重复一次」。</p>
     */
    private static final int SHRIEK_WISDOM_MIN_SEGMENTS = 3;

    /**
     * 【尖啸】轨迹的<b>修正器接口</b>（作者 2026-10-17 指定：要接口，不要专用钩子）。
     *
     * <h2>怎么用</h2>
     * <p>几何射线每算完一段，就按 {@link #PATH_MODIFIERS} 的顺序问每一位「下一段朝哪走」。
     * 想让某个词条影响轨迹时，<b>只需要写一个实现 + 在清单里加一行</b> ——
     * 不用再改 {@code shriek()} 里的循环，也不用担心和别人的改动打架。</p>
     *
     * <h2>契约</h2>
     * <ul>
     *   <li>返回<b>单位向量</b>表示「改成这个方向」；</li>
     *   <li>返回 {@code null} 表示「我不干预」，链条继续问下一位；</li>
     *   <li>链条按顺序执行，前一位的结果会作为后一位的输入方向 ——
     *       所以多个词条可以叠着改（比如先被【磁性】偏一点、再被【智慧】拉向目标）。</li>
     * </ul>
     */
    @FunctionalInterface
    public interface ShriekPathModifier {
        /**
         * @param ball  这颗球（可读它的词条、次数、配置）
         * @param point 这一段射线的终点（= 下一段的起点）
         * @param dir   当前方向（单位向量，可能已被前一位修正器改过）
         * @return 新方向（单位向量），或 {@code null} 表示不干预
         */
        @Nullable Vec3 steer(BallPhysicsCore ball, Vec3 point, Vec3 dir);
    }

    /**
     * <b>轨迹修正器清单</b> —— 顺序执行，前面的输出是后面的输入。
     *
     * <pre>
     * ╔════════════════════════════════════════════════════════════════════╗
     * ║  📌 扩展点在这里（作者 2026-10-17 提醒）                            ║
     * ╠════════════════════════════════════════════════════════════════════╣
     * ║ 以后要加「会改【尖啸】轨迹的词条」，就三步：                        ║
     * ║   ① 在 BallProjectile 里写一个「给点 + 方向、返回新方向」的查询方法；║
     * ║   ② 在这下面写一个 ShriekPathModifier 实现（返回 null = 不干预）；  ║
     * ║   ③ 把实现追加到本清单。                                            ║
     * ║                                                                    ║
     * ║ **不要再动 shriek() 里的射线循环** —— 它只负责「每段之后跑一遍这条  ║
     * ║ 链」，谁想改轨迹都挂到清单里，互不干扰。                            ║
     * ║                                                                    ║
     * ║ 目前清单里只有【智慧】一位，这是**有意为之**，不是漏了：            ║
     * ║ 按 30 条词条表过了一遍，真正会改「球自身轨迹」的只有【智慧】；      ║
     * ║ 【磁吸】牵引的是周围物体、【潮涌】靠入水触发（射线里没有浸水概念）、 ║
     * ║ 【尖刺】【导电】【脉冲】【电击】等都是命中后结算 —— 都不在「改轨迹」║
     * ║ 之列。                                                              ║
     * ╚════════════════════════════════════════════════════════════════════╝
     * </pre>
     */
    private static final List<ShriekPathModifier> PATH_MODIFIERS = List.of(
            BallExtraTraits::steerWisdom);

    /**
     * 让整条修正器链跑一遍，得到下一段的方向。
     *
     * @return 修正后的单位方向；没有修正器接手时原样返回 {@code dir}
     */
    public static Vec3 steerPath(BallPhysicsCore ball, Vec3 point, Vec3 dir) {
        Vec3 current = dir;
        for (ShriekPathModifier modifier : PATH_MODIFIERS) {
            Vec3 next = modifier.steer(ball, point, current);
            if (next != null && next.lengthSqr() > 1.0E-9D) {
                current = next.normalize();
            }
        }
        return current;
    }

    /**
     * 【智慧】修正器：10 格内最近的敌人 ⇒ 把方向改朝它。
     *
     * <p>这就是作者要的「直线飞出一段 → 空中索敌转向 → 延伸一段后拐回」。</p>
     */
    @Nullable
    private static Vec3 steerPathWithExclude(BallPhysicsCore ball, ServerLevel level, Vec3 point,
            java.util.Set<java.util.UUID> excludeIds) {
        LivingEntity target = BallWisdomHelper.findShriekWisdomTarget(ball, level, point, excludeIds);
        if (target == null) {
            return null;
        }
        Vec3 to = target.getBoundingBox().getCenter().subtract(point);
        return to.lengthSqr() < 1.0E-6D ? null : to.normalize();
    }

    @Nullable
    private static Vec3 steerWisdom(BallPhysicsCore ball, Vec3 point, Vec3 dir) {
        Vec3 steered = ball.wisdomSteerToward(point);
        return steered;   // null = 没锁到目标，不干预
    }

    /**
     * 【尖啸】飞行中的<b>每一步</b>：把「这一步走过的位移」当成一段路径做判定。
     *
     * <p>由球在极速飞行的每个子步里调用（见 {@code BallProjectile.shriekFlightStep}）。
     * 直接复用 {@link #shriekSegment}：中途音波特效、路径半径 3 的伤害与击飞、
     * 终点半径 10 的范围伤害与那一套效果、以及音效 + 音爆范围，
     * 于是<b>每个碰撞点都像正常发射一样</b>（作者 2026-10-16 的要求）。</p>
     */
    public static void shriekFlightTick(BallPhysicsCore ball, ServerLevel level, boolean armorPiercing,
                                        Vec3 from, Vec3 end) {
        // ⚠️⚠️ **只做「路径音波 + 路径伤害判定」，绝不做落点音爆**（作者 2026-10-17 报的回归）。
        //
        //    这个方法是**每 tick / 每子步**都调的。而 `shriekSegment` 的第三段是
        //    「落点音效 + shriekBurst 球爆」—— 挂在每 tick 上，就等于**每一 tick 都在球的
        //    当前位置丢一次球爆**：表现就是「打出去的路劲没特效，回来的时候却一直挂着特效，
        //    还连着终点的球形特效一起回来」。
        //
        //    落点那一套改由 `BallProjectile.onHit` 在**真正撞到东西时**调 {@link #shriekImpact} 一次。
        shriekSegment(ball, level, from, end, armorPiercing, ball.getOwner(), false, true);
    }

    /**
     * 把一个**排好队**的路径点生成成音波粒子（由球每 tick 分批调用，见 {@code emitShriekTrail}）。
     *
     * <p>这就是那条「一道音波」的基本单位 —— 与 {@link #shriekImpact} 的落点球爆是两回事：
     * 这个沿轨迹连续生成、铺出光束；那个只在撞到东西时炸一圈。</p>
     */
    public static void shriekTrailPoint(ServerLevel level, Vec3 point) {
        level.sendParticles(ParticleTypes.SONIC_BOOM,
                point.x, point.y + 0.5D, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    /**
     * 【尖啸】的<b>落点</b>：音效 + 音爆范围，<b>只在真正撞上东西时调用一次</b>。
     *
     * <p>与 {@link #shriekFlightTick} 分工明确：那个每 tick 都在跑、只负责沿路径画音波；
     * 这个是「撞上去的那一下」，由 {@code BallProjectile.onHit} 触发。</p>
     */
    public static void shriekImpact(ServerLevel level, Vec3 end) {
        level.playSound(null, BlockPos.containing(end), SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.HOSTILE, 4.0F, 1.0F);
        shriekBurst(level, end);
    }

    /**
     * 【尖啸】的<b>一段</b>：起点 → 终点之间的路径判定 + 终点那一整套落点效果。
     *
     * <p>弹射不为 0 时会被逐段调用，所以「音效 + 音爆」在每个碰撞点都会出现
     * —— 这正是作者 2026-10-16 要求的「像正常发射一样有音波和落点产生音爆范围」。</p>
     */
    private static void shriekSegment(BallPhysicsCore ball, ServerLevel level, Vec3 from, Vec3 end,
                                      boolean armorPiercing, Entity owner, boolean miss, boolean triggerImpact) {
        // ===== ① 这一段路径上的监守者音波（纯特效）=====
        //
        // 几何射线版：整条路径在**这一 tick** 里就算完并全部生成。
        // 之所以现在能看见了 —— 因为球本身不再「一 tick 飞 256 格」，
        // `shriek()` 是当场把整条轨迹算完、球直接停到落点，
        // 所以这些粒子是沿着一条**确定的、静止的**路径铺开的，不会被高速实体甩在后面。
        int steps = ball.isMultishotSide()
                ? Math.max(3, (int) (from.distanceTo(end) / 1.5D))
                : Math.max(1, (int) (from.distanceTo(end) * 2.0D));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.lerp(end, (double) i / steps);
            level.sendParticles(ParticleTypes.SONIC_BOOM,
                    point.x, point.y + 0.5D, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }

        // ===== ② 路径 + 落点：两种半径、两套待遇 =====
        double reach = from.distanceTo(end) / 2.0D + Config.shriekImpactRadius() + 2.0D;
        Vec3 middle = from.add(end).scale(0.5D);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(middle, middle).inflate(reach));
        boolean pathSpawnUsed = false;         boolean impactSpawnUsed = false;
        for (LivingEntity living : nearby) {
            if (!living.isAlive() || living == owner) {
                continue;   // 主人豁免
            }
            if (isProtectedByKindness(ball, living)) {                 continue;             }
            if (shouldSkipShriekTargetByPvp(living instanceof Player,                     ServerProtectionGuard.canHarmOrAffectLiving(level, ball, living, false))) {                 continue;             }
            // ⚠️ **判定要把实体体积算进去**（作者 2026-10-17 报的「尖啸对末影龙不生效」的另一半原因）。
            //
            //    原来只拿 `living.position()`（= 脚底那个点）算距离：末影龙包围盒有 16 格宽、
            //    位置点在身体根部，于是「音波从它身体中间穿过」也判不到。
            //    这里加一个半体积的余量 —— 小龙/普通生物约 0.3~0.9 格，几乎无影响；
            //    大体型生物（龙、凋灵、巨人）则按真实体积算，符合「音波扫过它就该吃伤害」的直觉。
            final double bodyPad = Math.max(living.getBbWidth(), living.getBbHeight()) * 0.5D;
            Vec3 nearest = nearestPointOnSegment(living.position(), from, end);
            boolean inPath = living.position().distanceTo(nearest) <= Config.shriekPathRadius() + bodyPad;
            boolean inImpact = living.position().distanceTo(end) <= Config.shriekImpactRadius() + bodyPad;

            if (inPath) {
                // 路径上：只有伤害 + 击飞，**不上任何 debuff**（作者 2026-10-16）
                if (shriekHurtWithTraits(level, ball, living, shriekDamage(ball, level, armorPiercing), Config.shriekPathDamage(), !pathSpawnUsed)) {                     pathSpawnUsed = true;                 }                 if (ball.isRemoved()) return;
                // ⚠️ **boss 类不吃击飞**（作者 2026-10-17 指定）—— 伤害照常，只是不推。
                //    理由很直接：末影龙/凋灵被音波推着乱飞会打崩整个战斗设计。
                //    判据见 {@link #isBossLike(LivingEntity)}（走 bossbar）。
                if (!isBossLike(living)) {
                    Vec3 away = living.position().subtract(nearest);
                    away = away.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : away.normalize();
                    living.push(away.x * SHRIEK_KNOCK_HORIZONTAL, SHRIEK_KNOCK_VERTICAL,
                            away.z * SHRIEK_KNOCK_HORIZONTAL);
                }
            }
            if (triggerImpact && inImpact) {
                if (shriekHurtWithTraits(level, ball, living, shriekDamage(ball, level, armorPiercing), Config.shriekImpactDamage(), !impactSpawnUsed)) {                     impactSpawnUsed = true;                 }                 if (ball.isRemoved()) return;
                applyShriekEffects(living, ball);
            }
        }

        // ===== ③ 落点音效 + 音爆范围 =====
        //
        // ⚠️ 这一段**恢复成几何射线版就该在这里做**：轨迹走回几何射线之后，
        //    `shriekSegment` 只在「一段算完」时被调一次（不是每 tick），
        //    所以落点音爆在每个真正的碰撞点各出一次，正是作者要的「每个碰撞点都像正常发射一样」。
        //    （中间那几版因为把整条路径挂到每 tick，才不得不把它拆出去。）
        if (triggerImpact) {
            level.playSound(null, BlockPos.containing(end), SoundEvents.WARDEN_SONIC_BOOM,
                    SoundSource.HOSTILE, 4.0F, 1.0F);
            shriekBurst(level, end, ball.isMultishotSide());
        }
    }

    /**
     * 落点那一圈<b>立刻可见</b>的音爆范围（球壳撒点，半径取 {@link #SHRIEK_IMPACT_RADIUS}）。
     *
     * <p>与 {@link #shriekWaves}（球每刻推进的扩散动画）分工不同：这个是「碰撞点当场炸开」，
     * 每个碰撞点都放一次；那个是最终落点的扩散余韵。</p>
     */
    private static void shriekBurst(ServerLevel level, Vec3 center) {
        shriekBurst(level, center, false);
    }

    private static void shriekBurst(ServerLevel level, Vec3 center, boolean lightweight) {
        double golden = Math.PI * (3.0D - Math.sqrt(5.0D));
        int points = lightweight ? 8 : 24;
        for (int i = 0; i < points; i++) {
            double y = 1.0D - (i + 0.5D) * 2.0D / points;
            double ring = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
            double theta = golden * i;
            level.sendParticles(ParticleTypes.SONIC_BOOM,
                    center.x + Math.cos(theta) * ring * Config.shriekImpactRadius(),
                    center.y + 0.5D + y * Config.shriekImpactRadius(),
                    center.z + Math.sin(theta) * ring * Config.shriekImpactRadius(),
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    /**
     * <b>只做「落点球形冲击波」</b>（作者 2026-12-06）—— 【粘附】每刻触发【尖啸】时走这条。
     *
     * <h2>为什么不能直接复用 {@link #shriek}</h2>
     * <p>那是<b>直线几何射线</b>：它会沿飞行方向铺一整条音波、还会在末尾调
     * {@code shriekLand} 把球挪到落点 —— 而【粘附】中的球必须钉在目标上，
     * 被挪走就等于自动脱离。所以这里只保留「落点那一圈」，不发射直线音波、不移动球。</p>
     *
     * <h2>也不施加任何击飞</h2>
     * <p>{@code shriekSegment} 里对路径上的生物有 {@code living.push(...)} —— 那是直线音波的
     * 击退。粘附每刻都会触发一次，带击飞的话目标立刻被顶出吸附半径、球又被拉扯回去，
     * 表现就是「粘上了但一直抖」。所以这里<b>只结算伤害与效果，不推任何人</b>。</p>
     *
     * <p>额外保护：即使原版受伤会带来击退，也在 {@code shriekHurt} 前后把
     * {@code pinnedEntityId} 的速度原样写回，彻底杜绝「被受伤击退顶飞导致脱离」。</p>
     *
     * @param center        冲击波中心（粘附时传球当前位置）
     * @param pinnedEntityId 当前被吸附的实体；{@code null} 表示吸的是方块
     */
    public static void shriekImpactOnly(BallPhysicsCore ball, ServerLevel level, Vec3 center,
                                        boolean armorPiercing, @Nullable UUID pinnedEntityId) {
        // ① 落点音效 + 球形冲击波粒子（与直线版落点完全同一份表现）
        level.playSound(null, BlockPos.containing(center), SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.HOSTILE, 4.0F, 1.0F);
        shriekBurst(level, center, ball.isMultishotSide());

        // ② 半径内的存活生物：只结算伤害 + 效果，**不推**
        Entity owner = ball.getOwner();
        double reach = Config.shriekImpactRadius() + 2.0D;
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(reach));
        for (LivingEntity living : nearby) {
            if (!living.isAlive() || living == owner) {
                continue;   // 主人豁免
            }
            if (isProtectedByKindness(ball, living)) {                 continue;             }
            if (shouldSkipShriekTargetByPvp(living instanceof Player,                     ServerProtectionGuard.canHarmOrAffectLiving(level, ball, living, false))) {                 continue;             }
            // 与直线版同一套「把实体体积算进去」的口径
            final double bodyPad = Math.max(living.getBbWidth(), living.getBbHeight()) * 0.5D;
            if (living.position().distanceTo(center) > Config.shriekImpactRadius() + bodyPad) {
                continue;
            }
            // ⚠️ 被吸附的那个目标：受伤前后把速度原样写回，杜绝被原版受伤击退顶飞
            Vec3 velBefore = (pinnedEntityId != null && pinnedEntityId.equals(living.getUUID()))
                    ? living.getDeltaMovement()
                    : null;
            shriekHurtWithTraits(level, ball, living, shriekDamage(ball, level, armorPiercing), Config.shriekImpactDamage(), false);             if (ball.isRemoved()) return;
            if (velBefore != null) {
                living.setDeltaMovement(velBefore);
            }
            applyShriekEffects(living, ball);
        }
    }

    /**
     * 【尖啸】用哪个伤害类型。
     *
     * <p>⚠️ 球身上带【穿甲】时<b>必须换成本模组的类型</b>：原版
     * {@code minecraft:sonic_boom} 同时躺在 {@code bypasses_armor} 与
     * {@code bypasses_enchantments} 两个标签里 —— 它不但无视护甲，
     * <b>连保护附魔都一起跳过了</b>（{@code LivingEntity.java:2013} 直接 return）。
     * 换成 {@code rotation_craft:armor_piercing} 之后就是「无视护甲、但吃保护附魔与抗性」。</p>
     *
     * <p>没带【穿甲】时保持原样，用原版的 sonicBoom。</p>
     */
    /**
     * 【尖啸】造成伤害并<b>无视无敌帧</b>（作者 2026-10-17 要求）。
     *
     * <p>原版 {@code LivingEntity.hurtServer} 受 {@code invulnerableTime} 限制：
     * 刚挨过打的目标在这段时间内再挨打会被直接忽略。而【尖啸】会在<b>一整条路径的每一段</b>
     * 上反复结算（路径 5 点 + 每个碰撞点 15 点），若走无敌帧，同一个目标只会吃到第一下，
     * 后面全被吞掉 —— 于是「尖啸打一片」实际只打了一个。
     *
     * <p>所以这里在<b>每次结算前后都把 {@code invulnerableTime} 清零</b>：</p>
     * <ul>
     *   <li><b>结算前清零</b> —— 保证这一下一定生效，不被上一次的无敌帧挡掉；</li>
     *   <li><b>结算后清零</b> —— 不留无敌帧给后面的段/下一个碰撞点，也不影响紧接着的其它伤害
     *       （「以及受其影响的伤害」也一并无视无敌帧）。</li>
     * </ul>
     *
     * @param level  服务端世界
     * @param living 目标
     * @param source 伤害源（已按【穿甲】选好真实物理 / 普通）
     * @param amount 伤害值
     */
    /** 类 → 该类（含父类）上所有 {@code ServerBossEvent} 字段；缓存避免反复反射 */
    private static final java.util.Map<Class<?>, java.lang.reflect.Field[]> BOSS_FIELDS =
            new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * <b>是不是 boss 类生物</b> —— 这类生物<b>不吃【尖啸】的击飞</b>（伤害照常）。
     *
     * <p>作者 2026-10-17 指定：「让【尖啸】的击飞效果对 boss 类生物不生效」，
     * 并且指明<b>判定依据用 bossbar</b>。</p>
     *
     * <h2>为什么要反射</h2>
     * <p>原版并没有公开的「这只生物有没有 boss 血条」接口：
     * {@code BossEvent} 是各个 boss 自己持有的<b>私有字段</b>
     * （{@code WitherBoss.bossEvent}、{@code EnderDragon.dragonEvent} 之类，
     * 查过 26.2 源码确认没有 getter），{@code EntityTypeTags} 里也没有 BOSS 标签、
     * {@code MobCategory} 也没有 BOSS 类别。</p>
     *
     * <p>所以这里<b>直接找实体或其父类上类型为 {@link ServerBossEvent} 的字段</b>，
     * 字段非空 ⇒ 这只生物挂着 boss 血条 ⇒ 算 boss。
     * 这样连其它模组的 boss（同样用 {@code ServerBossEvent}）也能一并覆盖，
     * 不用去硬编码类名。</p>
     *
     * <h2>性能</h2>
     * <p>反射只在<b>第一次遇到某个类</b>时做一次，结果按 {@code Class} 缓存在
     * {@link #BOSS_FIELDS} 里（值是字段数组，空数组表示「查过了，没有」）。
     * 之后每次判定只是几次 {@code field.get}，可以放心放在每段射线的循环里。</p>
     */
    /**
     * <b>boss 判定器</b> —— 一个「这只生物算不算 boss」的判断。
     *
     * <p>⭐ <b>扩展点</b>：其它模组想把自家 boss 也纳入「不吃【尖啸】击飞」的范围，
     * 实现本接口后调 {@link #registerBossPredicate(BossPredicate)} 登记即可，
     * 不需要改本模组任何代码。</p>
     */
    @FunctionalInterface
    public interface BossPredicate {
        /**
         * @param living 待判定的生物
         * @return {@code true} 表示它是 boss（不吃击飞）
         */
        boolean isBoss(LivingEntity living);
    }

    /**
     * <b>boss 判定链</b> —— 任意一条返回 {@code true} 即算 boss。
     *
     * <p>默认只装一条 {@link #hasBossBar}：<b>实体挂着 {@code ServerBossEvent}
     * （也就是屏幕上方会显示 boss 血条）就算 boss</b> —— 这是作者 2026-10-17 指定的判据。</p>
     *
     * <p>⭐ <b>扩展点</b>：见 {@link #registerBossPredicate(BossPredicate)}。</p>
     */
    private static final java.util.List<BossPredicate> BOSS_PREDICATES =
            new java.util.concurrent.CopyOnWriteArrayList<>(
                    java.util.List.of(BallExtraTraits::hasBossBar));

    /**
     * ⭐ <b>给其它模组用的登记入口</b>：把自己的 boss 判定器加进链里。
     *
     * <p>用途：本模组的【尖啸】击飞对 boss 不生效，而「boss」的默认判据是
     * <b>实体持有 {@code ServerBossEvent}（屏幕上方有 boss 血条）</b>。
     * 如果某个模组的 boss 没用 {@code ServerBossEvent}（自己画血条之类），
     * 就能通过这个方法把它补进来：</p>
     *
     * <pre>{@code
     * BallExtraTraits.registerBossPredicate(
     *         living -> living instanceof MyBossEntity);
     * }</pre>
     *
     * <p>判定器抛出的异常会被单独吞掉，不会影响其它判定器、也不会打断尖啸结算。</p>
     *
     * @param predicate 追加的判定器（传 {@code null} 会被忽略）
     */
    public static void registerBossPredicate(BossPredicate predicate) {
        if (predicate != null) {
            BOSS_PREDICATES.add(predicate);
        }
    }

    /**
     * 依次跑 {@link #BOSS_PREDICATES}，任意一条命中即算 boss。
     */
    private static boolean isBossLike(LivingEntity living) {
        for (BossPredicate predicate : BOSS_PREDICATES) {
            try {
                if (predicate.isBoss(living)) {
                    return true;
                }
            } catch (Throwable ignored) {
                // 单个判定器出错不影响其它判定器，更不能打断尖啸结算
            }
        }
        return false;
    }

    /**
     * <b>默认判据：屏幕上方有 boss 血条就算 boss</b>（作者 2026-10-17 指定）。
     *
     * <h2>为什么要反射</h2>
     * <p>原版没有公开的「这只生物有没有 boss 血条」接口：{@code BossEvent} 是各个 boss
     * 自己持有的<b>私有字段</b>（{@code WitherBoss.bossEvent} 等，查过 26.2 源码确认没有 getter），
     * {@code EntityTypeTags} 里没有 BOSS 标签、{@code MobCategory} 也没有 BOSS 类别。</p>
     *
     * <p>所以这里找实体（含父类）上类型为 {@code ServerBossEvent} 的字段，非空 ⇒ 它挂着 boss 血条。
     * 这样<b>任何模组</b>只要用原版的 {@code ServerBossEvent} 画血条，都会被自动认定为 boss。</p>
     *
     * <h2>性能</h2>
     * <p>反射只在<b>第一次遇到某个类</b>时做一次，结果按 {@code Class} 缓存在 {@link #BOSS_FIELDS}
     * （空数组 = 查过了、没有这个字段）。之后每次判定只有几次 {@code field.get}。</p>
     */
    private static boolean hasBossBar(LivingEntity living) {
        // ⚠️⚠️ **末影龙必须单独认**（作者 2026-10-17：「末影龙还是很显著地受到击飞影响」后查出的根因）。
        //
        //    26.2 里 `EnderDragon` 的字段中**根本没有** `ServerBossEvent` —— 它的 boss 血条
        //    由 `EnderDragonFight`（末地那套 boss 战控制器，挂在 `ServerLevel` 上）持有。
        //    所以下面那套「找实体上 ServerBossEvent 字段」的反射对龙永远返回 false，
        //    龙就一直被当成普通生物挨击飞。
        //
        //    语义上龙当然是 boss（它头上确实有 boss 血条），只是血条不挂在实体身上 ⇒ 按类认。
        //    凋灵那种直接在实体上持有 `bossEvent` 字段的，仍走下面反射那一路。
        if (living instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon) {
            return true;
        }
        java.lang.reflect.Field[] cached = BOSS_FIELDS.get(living.getClass());
        if (cached == null) {
            java.util.List<java.lang.reflect.Field> found = new java.util.ArrayList<>();
            for (Class<?> c = living.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (java.lang.reflect.Field field : c.getDeclaredFields()) {
                    if (!net.minecraft.server.level.ServerBossEvent.class.isAssignableFrom(field.getType())) {
                        continue;
                    }
                    try {
                        field.setAccessible(true);
                    } catch (Throwable ignored) {
                        continue;   // 模块系统不让开就跳过，不影响其它字段
                    }
                    found.add(field);
                }
            }
            cached = found.toArray(new java.lang.reflect.Field[0]);
            BOSS_FIELDS.put(living.getClass(), cached);
        }
        for (java.lang.reflect.Field field : cached) {
            try {
                if (field.get(living) instanceof net.minecraft.server.level.ServerBossEvent) {
                    return true;   // 挂着 boss 血条 ⇒ 算 boss
                }
            } catch (Throwable ignored) {
                // 读不到就当没有，绝不让判定炸掉整条尖啸结算
            }
        }
        return false;
    }

    /**
     * 虚影/倒卷回放专用：只做「路径音波粒子 + 路径半径伤害与击飞」，绝不播落点音爆与落点伤害。
     */
    public static void shriekPathOnly(BallPhysicsCore ball, ServerLevel level, boolean armorPiercing,
                                      Vec3 from, Vec3 end,
                                      @Nullable it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap cooldownMap,
                                      int currentTick) {
        double len = from.distanceTo(end);
        if (len < 1.0E-4D) {
            return;
        }
        int steps = (int) Math.min(64, Math.max(1, Math.ceil(len / 0.75D)));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = from.lerp(end, (double) i / steps);
            level.sendParticles(ParticleTypes.SONIC_BOOM,
                    point.x, point.y + 0.5D, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        Entity owner = ball.getOwner();
        double reach = len / 2.0D + Config.shriekPathRadius() + 2.0D;
        Vec3 middle = from.add(end).scale(0.5D);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(middle, middle).inflate(reach));
        for (LivingEntity living : nearby) {
            if (!living.isAlive() || living == owner) {
                continue;
            }
            if (isProtectedByKindness(ball, living)) {                 continue;             }
            if (shouldSkipShriekTargetByPvp(living instanceof Player,                     ServerProtectionGuard.canHarmOrAffectLiving(level, ball, living, false))) {                 continue;             }
            final double bodyPad = Math.max(living.getBbWidth(), living.getBbHeight()) * 0.5D;
            Vec3 nearest = nearestPointOnSegment(living.position(), from, end);
            if (living.position().distanceTo(nearest) > Config.shriekPathRadius() + bodyPad) {
                continue;
            }
            if (cooldownMap != null) {
                int until = cooldownMap.getOrDefault(living.getId(), 0);
                if (currentTick < until) {
                    continue;
                }
                cooldownMap.put(living.getId(), currentTick + 8);
            }
            shriekHurtWithTraits(level, ball, living, shriekDamage(ball, level, armorPiercing), Config.shriekPathDamage(), false);             if (ball.isRemoved()) return;
            if (!isBossLike(living)) {
                Vec3 away = living.position().subtract(nearest);
                away = away.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : away.normalize();
                living.push(away.x * SHRIEK_KNOCK_HORIZONTAL, SHRIEK_KNOCK_VERTICAL,
                        away.z * SHRIEK_KNOCK_HORIZONTAL);
            }
        }
    }

    /** 纯逻辑：【尖啸】一次伤害结算后是否应触发【远古 N】 */
public static boolean shouldTriggerAncientOnShriekHurt(boolean hurt, float amount, boolean hasAncient) {
    return hurt && amount > 0.0F && hasAncient;
}

/** 纯逻辑：【善良】是否保护同阵营目标 */
public static boolean shouldSkipShriekTargetByPvp(boolean targetIsPlayer, boolean canHarmPlayer) {
    return targetIsPlayer && !canHarmPlayer;
}

public static boolean shouldAvoidSameSideByKindness(boolean hasOwner, boolean kindnessFired,
                                                    boolean profileKindness, boolean sameSide) {
    return hasOwner && kindnessFired && profileKindness && sameSide;
}

private static boolean isProtectedByKindness(BallPhysicsCore ball, LivingEntity target) {
    Entity owner = ball.getOwner();
    if (owner == null || target == owner) {
        return false;
    }
    return shouldAvoidSameSideByKindness(
            true,
            ball.traitFired(BallPhysicsCore.TRAIT_KINDNESS),
            ball.profile().kindness(),
            BallWisdomHelper.isSameSide(owner, target));
}

private static boolean shriekHurt(ServerLevel level, LivingEntity living, DamageSource source, float amount) {
    if (living instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon) {
        final Vec3 velocityBefore = dragon.getDeltaMovement();
        boolean inPhantomChannel = com.mcmodworkspace.rotationcraft.PhantomIFrameTracker.hasActiveChannel();
        int savedDragonInvul = dragon.getInvulnerableTime();
        int savedDragonDamageCooldown = dragon.damageCooldownTime;
        float savedDragonLastHurt = ((com.mcmodworkspace.rotationcraft.mixin.LivingEntityAccessorMixin) dragon)
                .rotationcraft$getLastHurt();
        try {
            for (net.neoforged.neoforge.entity.PartEntity<?> part : dragon.getParts()) {
                if (part instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragonPart dragonPart) {
                    dragon.damageCooldownTime = 0;
                    dragonPart.setInvulnerableTime(0);
                    boolean hurt = dragonPart.hurtServer(level, source, amount);
                    dragon.damageCooldownTime = 0;
                    dragonPart.setInvulnerableTime(0);
                    if (hurt) {
                        dragon.setDeltaMovement(velocityBefore);
                        return true;
                    }
                }
            }
        } finally {
            if (inPhantomChannel) {
                dragon.setInvulnerableTime(savedDragonInvul);
                dragon.damageCooldownTime = savedDragonDamageCooldown;
                ((com.mcmodworkspace.rotationcraft.mixin.LivingEntityAccessorMixin) dragon)
                        .rotationcraft$setLastHurt(savedDragonLastHurt);
            }
        }
        dragon.setDeltaMovement(velocityBefore);
        return false;
    }
    if (com.mcmodworkspace.rotationcraft.PhantomIFrameTracker.hasActiveChannel()) {
        return com.mcmodworkspace.rotationcraft.PhantomIFrameTracker
                .hurtWithContext(level, living, "shriek", source, amount);
    }
    living.damageCooldownTime = 0;
    living.setInvulnerableTime(0);
    boolean hurt = living.hurtServer(level, source, amount);
    living.damageCooldownTime = 0;
    living.setInvulnerableTime(0);
    return hurt;
}

private static boolean shriekHurtWithTraits(ServerLevel level, BallPhysicsCore ball, LivingEntity living,
                                            DamageSource source, float amount, boolean allowSpawnTraits) {
    boolean hurt = shriekHurt(level, living, source, amount);
    if (!hurt || amount <= 0.0F) {
        return hurt;
    }
    BallBehavior.BallProfile profile = ball.profile();
    Entity owner = ball.getOwner();

    // 【狱火 X】（每趟至多爆发一次）
    ball.tryTriggerHellfireOnce(level);

    // 【唤魔】（窃取成功后球已变附魔书移除，直接返回）
    if (living.isAlive()
            && BallEvocation.canAttemptEvocation(
                    ball.traitFired(BallPhysicsCore.TRAIT_EVOCATION),
                    ball.isMultishotSide(),
                    ball.isPhantomReplay())
            && living != owner
            && (!(living instanceof Player)
                    || ServerProtectionGuard.canHarmOrAffectLiving(level, ball, living, false))) {
        if (BallEvocation.tryStealEnchantment(level, ball, living)) {
            return true;
        }
    }

    // 【远古 N】
    if (shouldTriggerAncientOnShriekHurt(hurt, amount, profile.hasAncient()) && living.isAlive()) {
        AncientExecutionTracker.onAncientHit(level, ball, living);
    }

    // 【电击 N】
    if (profile.hasShock()) {
        BallShockChain.trigger(level, ball, living, amount, profile.shock());
    }

    // 【熔融】
    if (profile.hasMolten() && ball.getHeat() >= profile.moltenThreshold() && living.isAlive()) {
        MoltenBurnEffect.applyMoltenBurn(level, living,
                owner instanceof LivingEntity lo ? lo : null,
                Config.moltenBurnTicks());
    }

    // 【魔法】
    if (profile.hasFlag(BallBehavior.BallProfile.FLAG_MAGIC)
            && ball.traitFired(BallPhysicsCore.TRAIT_MAGIC)
            && living.isAlive()) {
        BallMagic.applyToVictim(level, living, owner);
    }

    // 【敛财】
    if (ball.traitFired(BallPhysicsCore.TRAIT_MONEY) && living.isAlive()) {
        applyMoney(living, owner instanceof LivingEntity lo ? lo : null);
    }

    // 【封印】
    if (ball.traitFired(BallPhysicsCore.TRAIT_SEAL)
            && living.isAlive()
            && (!(living instanceof net.minecraft.server.level.ServerPlayer)
                    || (Config.allowSealPlayers()
                            && ServerProtectionGuard.canHarmOrAffectLiving(level, ball, living, false)))) {
        seal(level, living, owner);
    }

    // 【金光闪闪】
    if (living instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin
            && BallBehavior.isGoldShiny(ball.getItem())) {
        piglin.setData(ModAttachments.GOLD_BALL_HURT.get(), true);
        if (ball.traitFired(BallPhysicsCore.TRAIT_GOLD_SHINY)) {
            PiglinLure.forgetAnger(piglin);
        }
    }

    // 实体生成类（防刷屏限流）
    if (allowSpawnTraits) {
        if (profile.hasBees() && living.isAlive()) {
            summonBees(level, living, profile.beeCount(), owner, ball.piercesArmor());
        }
        if (ball.traitFired(BallPhysicsCore.TRAIT_SPIKE)) {
            shootSpikes(level, living.getBoundingBox().getCenter(), Vec3.ZERO, owner, ball.piercesArmor());
        }
    }
    return true;
}

private static DamageSource shriekDamage(BallPhysicsCore ball, ServerLevel level, boolean armorPiercing) {
        if (armorPiercing) {
            return BallDamageTypes.truePhysical(level, ball, ball.getOwner());
        }
        return level.damageSources().sonicBoom(ball);
    }

    /**
     * 给一只生物打上【尖啸】的<b>落点</b>效果（作者 2026-10-16 二次修订后的完整一套）。
     *
     * <p>黑暗 20s、失明 2 级 20s、震荡 3 级 20s、发光 <b>2 分钟</b>、缓慢 3 级 40s、
     * 虚弱 4 级 1 分钟、漂浮 5s。</p>
     *
     * <p>⚠️ 路径上的生物<b>不再吃这一套</b> —— 那一侧只剩伤害与击飞
     * （作者 2026-10-16：「对路径上的生物不再造成 debuff」）。</p>
     */
    private static void applyShriekEffects(LivingEntity living, BallPhysicsCore ball) {
        Entity source = ball.getOwner() != null ? ball.getOwner() : ball;
        living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 20 * 20, 0), source);
        living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20 * 20, 1), source);
        living.addEffect(new MobEffectInstance(ModEffects.SHOCK, 20 * 20, 2), source);
        living.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120 * 20, 0), source);
        living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40 * 20, 2), source);
        living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60 * 20, 3), source);
        // ⚠️ **boss 不挂漂浮**（作者 2026-10-17：「末影龙还是很显著地受到击飞影响」）。
        //    除了 push 之外，落点这套效果里的「漂浮 5 秒」同样会把龙/凋灵顶离原位 ——
        //    那是观感上最像「被击飞」的一环。既然 boss 不吃击飞，漂浮也一并跳过。
        if (!isBossLike(living)) {
            living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 5 * 20, 0), source);
        }
    }

    /**
     * 落点那三道向外扩散并逐渐消失的音波。
     *
     * <p>由球自己每刻推进一帧（{@code frame} 从 {@link #SHRIEK_WAVE_FRAMES} 递减）。</p>
     *
     * <h2>⚠️ 改版（作者 2026-10-16）</h2>
     * <p>原先是在水平面上按角度撒点（<b>平面</b>），而且密度是 {@code 半径 × 6} ——
     * 半径 8 时一圈 48 个点、三层就是 144 个，太密。作者要求「<b>稀疏一点、半径控制在 6~8、
     * 改成球壳</b>」。</p>
     *
     * <p>现在按<b>球面</b>撒点：用黄金角（{@code π(3−√5)}）保证点在球面上均匀分布，
     * 每层只有 <b>8</b> 个点（三层共 24 个/帧）；半径随帧数从 <b>6 涨到 8</b>，
     * 三层之间再错开一点，看起来就是三片向外扩的球壳。</p>
     */
    public static void shriekWaves(BallPhysicsCore ball, ServerLevel level, int frame) {
        Vec3 center = ball.position().add(0.0D, 0.5D, 0.0D);
        // 半径区间 6..8（作者指定）：随帧数从 6 扩到约 7.6，三层再各自错开
        double progress = (double) (SHRIEK_WAVE_FRAMES - frame) / SHRIEK_WAVE_FRAMES;
        double golden = Math.PI * (3.0D - Math.sqrt(5.0D));
        for (int shell = 0; shell < 3; shell++) {
            double radius = 6.0D + progress * 1.6D + shell * 0.2D;
            int points = 8;
            for (int i = 0; i < points; i++) {
                // 球面均匀撒点：y 从小到大取均匀层，方位角按黄金角错开
                double y = 1.0D - (i + 0.5D) * 2.0D / points;
                double ring = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
                double theta = golden * i + shell * 0.7D;
                level.sendParticles(ParticleTypes.SONIC_BOOM,
                        center.x + Math.cos(theta) * ring * radius,
                        center.y + y * radius,
                        center.z + Math.sin(theta) * ring * radius,
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    /** 点到线段的最短距离点（【尖啸】的路径判定用它，斜着打也不会把范围放大成方形） */
    private static Vec3 nearestPointOnSegment(Vec3 point, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double lengthSqr = ab.lengthSqr();
        if (lengthSqr < 1.0E-9D) {
            return a;
        }
        double t = point.subtract(a).dot(ab) / lengthSqr;
        return a.add(ab.scale(Math.max(0.0D, Math.min(1.0D, t))));
    }

    // ===== 【尖刺】=====

    /**
     * 射出一圈滴水石锥。
     *
     * <h2>几何（作者 2026-10-15 二次澄清后的定稿）</h2>
     * <ol>
     *   <li><b>基准面</b> = 垂直于速度的面（速度方向即该面的法线）</li>
     *   <li>在该面内取 <b>8 个均匀方向</b>（每枚锥子对应一个方位）</li>
     *   <li>每枚锥子的射出方向 = <b>该方位再朝上抬起、与基准面成 60°</b>
     *       —— 也就是一整圈斜着向上张开的伞，<b>不是</b>朝来向张开的那种</li>
     *   <li>飞行<b>最高点 2 格</b>：按 {@code v_y = sqrt(2gh)} 反推竖直初速度，
     *       再除以方向的竖直分量折算成整条初速度（这样不论方位朝向如何，最高点都是 2 格）</li>
     * </ol>
     *
     * <p>⚠️ 第一版把「与最终速度反方向夹角 60 度」实现成了朝来向张开的伞，而且速度被
     * {@code clamp} 压到上限之后竖直分量几乎归零 —— 表现就是作者反馈的「几乎平射」。
     * 现在按「与基准面成 60°、朝上」重做，并且不再让 clamp 吃掉竖直分量。</p>
     *
     * <p>载体是真的滴水石锥（{@link DripstoneShard}）—— 外观、抛物线、命中结算都走原版那一套，
     * 基础伤害 3 由实体自己加。</p>
     *
     * @param position 出手点（球当时的位置）
     * @param velocity 球当时的最终速度
     */
    public static void shootSpikes(ServerLevel level, Vec3 position, Vec3 velocity, Entity owner,
                                   boolean truePhysical) {
        Vec3 dir = velocity.lengthSqr() < 1.0E-6D
                ? new Vec3(0.0D, -1.0D, 0.0D) : velocity.normalize();

        // 在「垂直于 dir」的平面内取两个正交基 —— 这两条张起的就是基准面
        Vec3 helper = Math.abs(dir.y) > 0.99D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 u = dir.cross(helper).normalize();
        Vec3 v = dir.cross(u).normalize();

        double tilt = Math.toRadians(Config.spikeAngleDeg());   // 与基准面的夹角（作者指定 60°）
        double cos = Math.cos(tilt);
        double sin = Math.sin(tilt);
        // 「最高点 2 格」需要的竖直初速度
        double apexVy = Math.sqrt(2.0D * THROWN_GRAVITY * Config.spikeApex());

        LivingEntity shooter = owner instanceof LivingEntity living ? living : null;

        if (level.getEntitiesOfClass(com.mcmodworkspace.rotationcraft.entity.DripstoneShard.class,
                new net.minecraft.world.phys.AABB(position.x - 16.0D, position.y - 16.0D, position.z - 16.0D,
                        position.x + 16.0D, position.y + 16.0D, position.z + 16.0D)).size() >= 48) {
            return;   // 局部碎片实体过多，拒绝继续生成
        }
        for (int i = 0; i < Config.spikeCount(); i++) {
            double theta = (Math.PI * 2.0D / Config.spikeCount()) * i;
            Vec3 radial = u.scale(Math.cos(theta)).add(v.scale(Math.sin(theta)));
            // 基准面内的方位 × cos60° + 世界上方 × sin60° ⟹ 与基准面成 60°、朝上
            Vec3 shoot = radial.scale(cos).add(new Vec3(0.0D, sin, 0.0D)).normalize();

            // 按竖直分量反推整条初速度。shoot.y 最小也有 sin60° − cos60° = 0.366，
            // 所以这里不会算出爆掉的速度；clamp 只当保险用。
            double speed = apexVy / Math.max(0.3D, shoot.y);
            speed = Mth.clamp(speed, SPIKE_MIN_SPEED, SPIKE_MAX_SPEED);

            DripstoneShard shard = new DripstoneShard(level, position, shoot.scale(speed), shooter);
            // 【粘附】期间射出的锥子要打标记：它们晚几 tick 才命中，那时 ThreadLocal 守卫已经清了
            shard.setFromStick(Boolean.TRUE.equals(
                    com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore.IN_STICK_STRIKE.get()));
            // 【穿甲】联动：源球带【穿甲】时，锥子的伤害也走「真实物理伤害」
            shard.setTruePhysical(truePhysical);
            level.addFreshEntity(shard);
        }

        level.sendParticles(ParticleTypes.CRIT,
                position.x, position.y, position.z, 12, 0.3D, 0.3D, 0.3D, 0.05D);
        level.playSound(null, BlockPos.containing(position), SoundEvents.POINTED_DRIPSTONE_BREAK,
                SoundSource.NEUTRAL, 0.8F, 1.0F);
    }

    /**
     * 【封印】—— 对玩家封快捷栏、对怪物封攻击并打掉它手里的球。
     *
     * <p>作者规格：</p>
     * <ul>
     *   <li>击中<b>非盟友且非自身玩家</b>：随机让该玩家一件快捷栏物品进入一次 3 秒冷却</li>
     *   <li>击中<b>怪物</b>：强制它手里的<b>球</b>全部掉落（原本持有的弓 / 弩 / 剑<b>不掉</b>），
     *       并封它 10 秒攻击 —— 期间无法发起任何攻击、也无法捡球</li>
     * </ul>
     */
    public static void seal(ServerLevel level, LivingEntity target, Entity owner) {
        if (target instanceof Player player) {
            if (owner == player) {
                return;   // 不封自己
            }
            if (owner instanceof LivingEntity shooter && shooter.isAlliedTo(player)) {
                return;   // 盟友不封
            }
            sealHotbar(player);
            return;
        }

        dropBallsFromHands(target);
        // 「不能攻击、也不能捡球」的标记 —— 判定分别在 tick 与 BallMobAI 里
        target.setData(ModAttachments.SEALED_UNTIL.get(),
                level.getGameTime() + Config.sealMobTicks());
        // 先把当前的攻击目标清掉，否则它下一刻还是照打
        if (target instanceof Mob mob) {
            clearAttackTarget(mob);
        }
        level.playSound(null, target.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.NEUTRAL, 0.7F, 1.4F);
    }

    /** 这只怪物现在是否处于【封印】期间 */
    public static boolean isSealed(LivingEntity mob) {
        Long until = mob.getData(ModAttachments.SEALED_UNTIL.get());
        if (until == null) {
            return false;
        }
        return isSealedUntil(until, mob.level().getGameTime());
    }

    public static boolean isSealedUntil(long sealedUntil, long now) {
        return sealedUntil > 0L && now < sealedUntil;
    }

    public static boolean shouldBlockSealedTargetChange(boolean sealed, boolean hasNewTarget) {
        return sealed && hasNewTarget;
    }

    public static boolean shouldCancelSealedDirectAttack(boolean directAttackerIsMob, boolean directAttackerSealed) {
        return directAttackerIsMob && directAttackerSealed;
    }

    /** 让玩家快捷栏里随机一件物品进入 3 秒冷却 */
    private static void sealHotbar(Player player) {
        List<ItemStack> candidates = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                candidates.add(stack);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        ItemStack picked = candidates.get(player.getRandom().nextInt(candidates.size()));
        // 26.2 的 addCooldown 收 ItemStack（不是 Item）
        player.getCooldowns().addCooldown(picked, Config.sealPlayerTicks());
        player.sendOverlayMessage(Component.translatable("message.rotation_craft.sealed"));
    }

    /**
     * 打掉怪物手里的<b>球</b>。
     *
     * <p>⚠️ 只掉「球」（含球堆）—— 小白手里的弓、猪灵手里的弩和剑这类
     * <b>原本就持有的</b>物品一律不动，否则等于把它们的装备扒了（作者明确划的线）。</p>
     */
    private static void dropBallsFromHands(LivingEntity target) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = target.getItemInHand(hand);
            if (stack.isEmpty()) {
                continue;
            }
            if (!BallAmmo.isBall(stack) && !BallClusterItem.isCluster(stack)) {
                continue;
            }
            ItemStack dropped = stack.copy();
            target.setItemInHand(hand, ItemStack.EMPTY);
            ItemEntity entity = new ItemEntity(target.level(),
                    target.getX(), target.getY() + 1.0D, target.getZ(), dropped);
            entity.setDefaultPickUpDelay();
            target.level().addFreshEntity(entity);
        }
        // 作者 2026-12-16：主手球被打掉后，把先前暂存的弓 / 金剑还回手里
        if (target instanceof Mob mob) {
            BallMobAI.restoreStashedMainHand(mob);
        }
        // 烈焰人球袋：同样掉落并清空（顺带清过载标志）
        if (target instanceof net.minecraft.world.entity.monster.Blaze blaze) {
            java.util.List<ItemStack> bag = blaze.getData(ModAttachments.BLAZE_BALLS.get());
            if (bag != null && !bag.isEmpty()) {
                blaze.setData(ModAttachments.BLAZE_BALLS.get(), java.util.List.of());
                for (ItemStack item : bag) {
                    ItemEntity entity = new ItemEntity(blaze.level(),
                            blaze.getX(), blaze.getY() + 1.0D, blaze.getZ(), item.copy());
                    entity.setDefaultPickUpDelay();
                    blaze.level().addFreshEntity(entity);
                }
            }
            BallMobAI.clearBlazeOverload(blaze);
        }
        // 掠夺者口袋球：同样掉落并清空
        if (target instanceof net.minecraft.world.entity.monster.illager.Pillager pillager) {
            ItemStack pocket = pillager.getData(ModAttachments.PILLAGER_POCKET_BALL.get());
            if (pocket != null && !pocket.isEmpty()) {
                pillager.setData(ModAttachments.PILLAGER_POCKET_BALL.get(), ItemStack.EMPTY);
                ItemEntity entity = new ItemEntity(pillager.level(),
                        pillager.getX(), pillager.getY() + 1.0D, pillager.getZ(), pocket.copy());
                entity.setDefaultPickUpDelay();
                pillager.level().addFreshEntity(entity);
            }
        }
    }

    /** 清掉攻击目标：光清 {@code setTarget} 不够，猪灵这类还会从脑记忆里把目标翻出来 */
    private static void clearAttackTarget(Mob mob) {
        mob.setTarget(null);
        mob.setLastHurtByMob(null);
        mob.setAggressive(false);
        if (mob.isUsingItem()) {
            mob.stopUsingItem();
        }
        if (mob instanceof net.minecraft.world.entity.NeutralMob neutral) {
            neutral.stopBeingAngry();
        }
        if (mob instanceof net.minecraft.world.entity.monster.Creeper creeper) {
            creeper.setSwellDir(-1);
        }
        if (mob instanceof net.minecraft.world.entity.monster.Blaze blaze) {
            ((BlazeAccess) blaze).rotationcraft$setCharged(false);
        }
        var brain = mob.getBrain();
        if (brain != null) {
            brain.eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET);
            brain.eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ANGRY_AT);
        }
    }

    /**
     * 【封印】期间每刻把它压住：清掉攻击目标、让它没法发起任何攻击。
     *
     * <p>清目标就够了吗？—— 近战与远程的原版 AI（{@code MeleeAttackGoal} /
     * {@code RangedAttackGoal}）都以「有攻击目标」为前提，目标为空时它们什么都不做；
     * 猪灵那类会从脑记忆里重新取目标，所以 {@link #clearAttackTarget} 连记忆一起清。
     * 「不能捡球」是模组自己的判定，写在 {@code BallMobAI} 里（{@link #isSealed}）。</p>
     */
    @SubscribeEvent
    public static void onEntityTickPost(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) {
            return;
        }

        // ⚠️ 被召唤的蜜蜂**不再需要在这里维护**了 —— 它 2026-10-16 起是独立生物，
        //    寿命、无限攻击、不仇恨召唤者全都收进了 SummonedBee 自己的代码里。
        //    （原来这里有一整套「续愤怒 + 每刻纠偏」的静态 map 逻辑，随那次改造一起删掉。）

        if (!isSealed(mob)) {
            return;
        }
        clearAttackTarget(mob);
    }

    @SubscribeEvent
    public static void onEntityTickPre(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) {
            return;
        }
        if (isSealed(mob)) {
            clearAttackTarget(mob);
        }
    }

    @SubscribeEvent
    public static void onSealedChangeTarget(
            net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) {
            return;
        }
        if (shouldBlockSealedTargetChange(isSealed(mob), event.getNewAboutToBeSetTarget() != null)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSealedIncomingDamage(
            net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        net.minecraft.world.entity.Entity direct = event.getSource().getDirectEntity();
        if (direct instanceof Mob directMob
                && shouldCancelSealedDirectAttack(true, isSealed(directMob))) {
            event.setCanceled(true);
        }
    }

    // ===== 【滋养】（组合类词条）=====

    /**
     * 【滋养】—— 回收成功那一刻按概率给主人挂 3 秒生命恢复。
     *
     * <p>⚠️ 它是<b>组合类</b>特性词条：<b>完整球上不生效</b>，
     * 只有作为组件合成进组合球之后才生效（作者 2026-10-15 定稿的新类别）。
     * 所以这里第一道判据就是「这球是不是组合球」，第二道才是按概率掷骰。</p>
     *
     * <p>概率来自 profile 的 {@code nurture}：完整球是 1.0（携带但不用），
     * 组合球是各份均分后相加的结果（一份 0.25、两份 0.5、四份 1.0）。</p>
     *
     * @return 是否真的挂上了（给日志与自测用）
     */
    public static boolean nurture(LivingEntity owner, ItemStack ball, double chance) {
        if (!isComboBall(ball)) {
            return false;
        }
        if (chance <= 0.0D) {
            return false;
        }
        // 【滋养】改走统一伪随机保底（作者 2026-12-06）——
        // 不再裸 nextDouble：与所有概率词条共享同一套 round(1/p*1.5) 保底，
        // 于是「1 份蜜饯四分之一球 = 25%」连续未中 5 次后第 6 次必中。
        if (!BallTraitPity.roll(owner, owner.getRandom(), BallChanceTrait.NURTURE.id(), chance)) {
            return false;
        }
        if (owner.level() instanceof ServerLevel serverLevel) {
            MobEffects.INSTANT_HEALTH.value().applyInstantaneousEffect(
                    serverLevel, null, owner, owner, 0, 1.0D);
        }
        return true;
    }
    /** 射线终点截断在第一个未加载区块之前（避免 clip 触发同步区块加载卡服） */
    private static Vec3 clipToLoadedOnly(ServerLevel level, Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist <= 1.0E-6D) {
            return to;
        }
        int steps = Math.max(1, (int) Math.ceil(dist / 4.0D));
        for (int i = 1; i <= steps; i++) {
            double f = (double) i / steps;
            BlockPos p = new BlockPos(Mth.floor(from.x + dx * f), Mth.floor(from.y + dy * f),
                    Mth.floor(from.z + dz * f));
            boolean entityTicking = level.isPositionEntityTicking(p);             if (!entityTicking) {                 double traveled = dist * f;                 if (traveled > 16.0D || !level.isLoaded(p)) {                     double fb = (double) (i - 1) / steps;                     return new Vec3(from.x + dx * fb, from.y + dy * fb, from.z + dz * fb);                 }             }
        }
        return to;
    }
}
