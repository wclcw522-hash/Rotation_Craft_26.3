package com.mcmodworkspace.rotationcraft;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.dolphin.Dolphin;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.Pufferfish;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.nautilus.AbstractNautilus;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.animal.squid.Squid;
import net.minecraft.world.entity.ambient.AmbientCreature;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 【照明】—— 雪球-红石的专属词条（作者 2026-10-10 指定的规格）。
 *
 * <h2>判定区：倒扣的正四棱锥 + 地面以下的正四棱柱</h2>
 * <p>上半段以<b>球心为顶点</b>，向下张开四条棱、一直到地面，再把底面四个顶点连起来 ——
 * 这就是正四棱锥。作者给的夹角是「斜边与邻边成 60°」，换成计算式就是：
 * 底面半对角线 = 高度 × tan(30°)。</p>
 *
 * <p>下半段是作者 2026-10-13 追加的：把锥底那个正方形<b>竖直向下平推
 * {@link #PRISM_DEPTH} 格</b>，中间这一段是正四棱柱，横截面与锥底完全相同。</p>
 *
 * <pre>
 *         ●  ← 球心（顶点）
 *        /|\
 *       / | \
 *      /  |  \
 *     ▙▄▄▄▄▄▟ ← 地面（锥的底面，也是棱柱的顶面）
 *     |  |  |
 *     |  |  |   ← 正四棱柱，高 60 格
 *     ▙▄▄▄▄▄▟ ← 棱柱底面
 * </pre>
 *
 * <h2>效果：区域内的生物被染色发光</h2>
 * <ul>
     *   <li>每在区内待 <b>1 tick</b>，就叠 <b>4 秒</b>的发光（持续待在区内＝一直亮着；时长可配置）</li>
 *   <li>颜色按阵营区分：<b>友好 → 蓝</b>、<b>中立 → 黄</b>、<b>敌对 / 有仇恨 → 红</b></li>
 *   <li><b>对隐身与穿墙的目标同样有效</b> —— 全程不做视线检测，
 *       只按坐标判是否在锥内，所以躲墙后面、喝了隐身药水都照得出来</li>
 * </ul>
 *
 * <h2>关于「颜色」是怎么实现的</h2>
 * <p>原版的 {@code GLOWING} 效果本身<b>只有一种描边颜色</b>：由实体所属的
 * <b>计分板队伍颜色</b>决定，没队伍就是白色。要让同一片区域里的生物显示三种颜色，
 * 得给每个生物临时塞进一个染色队伍 —— 那会改动玩家的计分板数据，属于侵入式做法。</p>
 *
 * <p>所以这里用两条腿走路：</p>
 * <ul>
 *   <li><b>发光效果</b>：保证「看得见」，也让隐蔽目标现形</li>
 *   <li><b>彩色粒子</b>：按阵营在生物身上裹一层对应颜色的点，把「蓝 / 黄 / 红」这个区分度补上</li>
 * </ul>
 * <p>观感上就是「被照到的东西全身发光，还罩着一层对应颜色的光点」。</p>
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallIlluminate {

    private BallIlluminate() {
    }

    /** 锥底张角的换算系数：底面半对角线 = 高度 × tan(30°) */
    private static final double SPREAD = Math.tan(Math.toRadians(30.0D));

    /** 高度太小时不点火（球几乎贴着地面） */
    private static final double MIN_HEIGHT = 0.75D;

    /** 向下找地面的最大距离 */
    private static final double MAX_GROUND_SEARCH = 48.0D;

    /**
     * 地面以下额外延伸的正四棱柱高度（作者 2026-10-13 指定：60 格）。
     *
     * <p>棱柱横截面就是棱锥的底面那个正方形，所以总判定区 =
     * <b>棱锥（球心 → 地面）+ 棱柱（地面往下 60 格）</b>。</p>
     */
    private static final double PRISM_DEPTH = 60.0D;


    /** 友好阵营的颜色（蓝） */
    public static final int COLOR_FRIENDLY = 0x4A90FF;

    /** 中立阵营的颜色（黄） */
    public static final int COLOR_NEUTRAL = 0xFFD93B;

    /** 敌对 / 有仇恨阵营的颜色（红） */
    public static final int COLOR_HOSTILE = 0xFF3B3B;

    /** 每只生物每 tick 撒多少颗染色粒子 */
    private static final int PARTICLES_PER_ENTITY = 2;

    /**
     * 球的每刻照明逻辑 —— 由 {@code BallProjectile} 在实体状态时调用。
     *
     * @param level   服务端世界
     * @param ballPos 球心（棱锥的顶点）
     */
    private record PendingSample(Vec3 pos, @Nullable Entity owner) {
    }

    private record SampleDedupKey(long voxel, @Nullable UUID ownerId) {
    }

    private record IlluminateRegion(Vec3 apex, double groundY, double halfDiagonal,
                                    boolean hasCone, @Nullable Entity owner, AABB bounds) {
    }

    private static final Map<ResourceKey<Level>, List<PendingSample>> PENDING_BY_DIM = new HashMap<>();

    public static long sampleVoxelKey(Vec3 pos) {
        return BlockPos.asLong(Mth.floor(pos.x), Mth.floor(pos.y), Mth.floor(pos.z));
    }

    /**
     * 纯逻辑：将相交或间距不超过 pad 的 AABB 归并成连通分量。
     * 返回每个分量对应的原始下标数组（覆盖全部 0..boxes.size()-1 且不重不漏）。
     */
    public static List<int[]> clusterIntersectingBounds(List<AABB> boxes, double pad) {
        int n = boxes.size();
        if (n == 0) {
            return List.of();
        }
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i;
        }
        for (int i = 0; i < n; i++) {
            AABB expanded = boxes.get(i).inflate(Math.max(0.0D, pad));
            for (int j = i + 1; j < n; j++) {
                if (expanded.intersects(boxes.get(j))) {
                    int ri = findRoot(parent, i);
                    int rj = findRoot(parent, j);
                    if (ri != rj) {
                        parent[rj] = ri;
                    }
                }
            }
        }
        Map<Integer, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            groups.computeIfAbsent(findRoot(parent, i), k -> new ArrayList<>()).add(i);
        }
        List<int[]> result = new ArrayList<>(groups.size());
        for (List<Integer> group : groups.values()) {
            int[] arr = new int[group.size()];
            for (int i = 0; i < group.size(); i++) {
                arr[i] = group.get(i);
            }
            result.add(arr);
        }
        return result;
    }

    private static int findRoot(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    /** 纯逻辑：计算一组下标对应的 AABB 外接并集 */
    public static AABB unionBounds(List<AABB> boxes, int[] indices) {
        AABB first = boxes.get(indices[0]);
        double minX = first.minX, minY = first.minY, minZ = first.minZ;
        double maxX = first.maxX, maxY = first.maxY, maxZ = first.maxZ;
        for (int i = 1; i < indices.length; i++) {
            AABB b = boxes.get(indices[i]);
            if (b.minX < minX) minX = b.minX;
            if (b.minY < minY) minY = b.minY;
            if (b.minZ < minZ) minZ = b.minZ;
            if (b.maxX > maxX) maxX = b.maxX;
            if (b.maxY > maxY) maxY = b.maxY;
            if (b.maxZ > maxZ) maxZ = b.maxZ;
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** 每刻只做 O(1) 的轻量登记；真正的区域融合扫描在维度 tick 末尾统一执行。 */
    public static void tick(ServerLevel level, Vec3 ballPos, @Nullable Entity owner) {
        PENDING_BY_DIM.computeIfAbsent(level.dimension(), k -> new ArrayList<>())
                .add(new PendingSample(ballPos, owner));
    }

    @SubscribeEvent
    public static void onLevelTickPost(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        List<PendingSample> samples = PENDING_BY_DIM.remove(level.dimension());
        if (samples == null || samples.isEmpty()) {
            return;
        }
        double sphereRadius = Config.illuminateSphereRadius();
        double sphereRadiusSqr = sphereRadius * sphereRadius;
        Set<SampleDedupKey> seen = new HashSet<>();
        Map<Long, Double> groundCache = new HashMap<>();
        List<IlluminateRegion> regions = new ArrayList<>();
        List<AABB> boundsList = new ArrayList<>();
        for (PendingSample sample : samples) {
            UUID ownerId = sample.owner() != null ? sample.owner().getUUID() : null;
            if (!seen.add(new SampleDedupKey(sampleVoxelKey(sample.pos()), ownerId))) {
                continue;
            }
            Vec3 pos = sample.pos();
            long groundKey = BlockPos.asLong(Mth.floor(pos.x), Mth.floor(pos.y) >> 1, Mth.floor(pos.z));
            double groundY = groundCache.computeIfAbsent(groundKey, k -> findGroundY(level, pos));
            double height = Double.isNaN(groundY) ? 0.0D : (pos.y - groundY);
            boolean hasCone = !Double.isNaN(groundY) && height >= MIN_HEIGHT;
            double halfDiagonal = hasCone ? height * SPREAD : 0.0D;
            if (!hasCone && sphereRadius <= 0.0D) {
                continue;
            }
            double minX = pos.x - sphereRadius;
            double minY = pos.y - sphereRadius;
            double minZ = pos.z - sphereRadius;
            double maxX = pos.x + sphereRadius;
            double maxY = pos.y + sphereRadius;
            double maxZ = pos.z + sphereRadius;
            if (hasCone) {
                double reach = Math.max(halfDiagonal, 1.0D);
                minX = Math.min(minX, pos.x - reach);
                minY = Math.min(minY, groundY - PRISM_DEPTH - 1.0D);
                minZ = Math.min(minZ, pos.z - reach);
                maxX = Math.max(maxX, pos.x + reach);
                maxY = Math.max(maxY, pos.y + 1.0D);
                maxZ = Math.max(maxZ, pos.z + reach);
            }
            AABB box = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
            regions.add(new IlluminateRegion(pos, groundY, halfDiagonal, hasCone, sample.owner(), box));
            boundsList.add(box);
        }
        if (boundsList.isEmpty()) {
            return;
        }
        List<int[]> clusters = clusterIntersectingBounds(boundsList, 4.0D);
        Set<UUID> illuminatedThisTick = new HashSet<>();
        for (int[] cluster : clusters) {
            AABB mergedBox = unionBounds(boundsList, cluster);
            List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, mergedBox);
            for (LivingEntity target : nearby) {
                if (!target.isAlive() || illuminatedThisTick.contains(target.getUUID())) {
                    continue;
                }
                AABB targetBox = target.getBoundingBox();
                IlluminateRegion hitRegion = null;
                for (int idx : cluster) {
                    IlluminateRegion region = regions.get(idx);
                    if (!region.bounds().intersects(targetBox)) {
                        continue;
                    }
                    boolean inSphere = sphereRadius > 0.0D
                            && targetBox.distanceToSqr(region.apex()) <= sphereRadiusSqr;
                    boolean inConeOrPrism = region.hasCone()
                            && insideRegion(region.apex(), region.groundY(), region.halfDiagonal(), target);
                    if (inSphere || inConeOrPrism) {
                        hitRegion = region;
                        break;
                    }
                }
                if (hitRegion == null) {
                    continue;
                }
                target.addEffect(new MobEffectInstance(
                        MobEffects.GLOWING, Config.illuminateGlowTicks(), 0, false, false, false));
                target.setData(ModAttachments.ILLUMINATE_EXPIRE_TICK.get(),
                        level.getGameTime() + Config.illuminateGlowTicks());
                int color = factionColor(level, target, hitRegion.owner());
                if (target.getData(ModAttachments.ILLUMINATE_COLOR.get()) != color) {
                    target.setData(ModAttachments.ILLUMINATE_COLOR.get(), color);
                }
                emitFactionParticles(level, target, hitRegion.owner());
                illuminatedThisTick.add(target.getUUID());
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PENDING_BY_DIM.remove(level.dimension());
        }
    }

    public static void clearRuntimeCaches() {
        PENDING_BY_DIM.clear();
    }

    /**
     * 判断目标是否落在棱锥内。
     *
     * <p>做法：先按高度求出这一层的「允许半对角线」，再看目标的水平偏移是否在正方形截面内。
     * 正方形用 {@code max(|dx|, |dz|) <= 半边长} 判，其中半边长 = 半对角线 / √2。</p>
     *
     * <p><b>取样高度取的是目标碰撞箱顶面</b>（{@code maxY} 再向下让开一点点浮点误差），
     * 并且夹在顶点高度以内。锥体自顶点向下是**越走越宽**的，所以顶面这一层是
     * 目标所占据的整段高度里**锥体最窄的一层**，容许的半边长最小；
     * 拿它去比目标**中心**的水平偏移，等于把容差压到最小 —— 这是**最严**的一种取法。</p>
     *
     * <p>也就是说这个判据是<b>偏保守</b>的：它宁可漏判、也不放进误判。
     * 代价落在<b>锥体边缘</b>上 —— 又高又宽的实体（碰撞箱顶面高、中心又偏）
     * 会被判成「不在区内」，哪怕它的下半身确实在锥内的；判定返回 {@code false}
     * 只说明目标中心超出了这一层的容许范围，<b>不能反推目标一定站在锥外</b>。
     * （若改成取碰撞箱中心高度，那一层更宽、判得宽松得多。）
     * epsilon 只用来避免「恰好贴边」被浮点误差判出去。</p>
     */
    private static boolean insideRegion(Vec3 apex, double groundY, double halfDiagonal, LivingEntity target) {
        AABB targetBox = target.getBoundingBox();
        double halfSideGround = halfDiagonal / Math.sqrt(2.0D);
        double dx = targetBox.getCenter().x - apex.x;
        double dz = targetBox.getCenter().z - apex.z;
        // 先过最宽那一层（地面那个正方形）：过不了就哪个段都进不去
        if (Math.max(Math.abs(dx), Math.abs(dz)) > halfSideGround) {
            return false;
        }

        double sampleY = Math.min(targetBox.maxY - 1.0E-3D, apex.y);

        // ① 地面以下 —— 棱柱段，截面恒等于地面正方形
        if (sampleY < groundY) {
            return sampleY >= groundY - PRISM_DEPTH;
        }

        // ② 地面以上 —— 棱锥段，越往上越窄
        double height = apex.y - groundY;
        if (height <= 0.0D) {
            return false;
        }
        double t = (apex.y - sampleY) / height;
        t = Math.max(0.0D, Math.min(1.0D, t));
        return Math.max(Math.abs(dx), Math.abs(dz)) <= halfDiagonal * t / Math.sqrt(2.0D);
    }

    /** 按阵营给生物裹一层对应颜色的粒子 */
    private static void emitFactionParticles(ServerLevel level, LivingEntity target, @Nullable Entity owner) {
        int color = factionColor(level, target, owner);
        AABB box = target.getBoundingBox();
        var random = target.getRandom();
        for (int i = 0; i < PARTICLES_PER_ENTITY; i++) {
            double x = box.minX + random.nextDouble() * (box.maxX - box.minX);
            double y = box.minY + random.nextDouble() * (box.maxY - box.minY);
            double z = box.minZ + random.nextDouble() * (box.maxZ - box.minZ);
            level.sendParticles(new DustParticleOptions(color, 1.0F), x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    /**
     * 阵营 → 颜色（作者 2026-12-08 重写）。
     *
     * <h2>为什么必须带 owner</h2>
     * <p>「中立」这件事**不是生物自身的属性，而是它和你当前的关系**：</p>
     * <ul>
     *   <li>铁傀儡被僵尸打了会去揍僵尸 —— 对你是蓝的，对僵尸是红的；</li>
     *   <li>没惹怒的末影人、僵尸猪灵、河豚是中立的；</li>
     *   <li>猪、牛、羊这些纯无害动物从来没想伤害谁。</li>
     * </ul>
     * <p>旧实现只判「实现了 {@link Enemy}」+「有攻击目标」，于是
     * <b>锁着僵尸的铁傀儡、帮主人咬怪的驯服狼全被刷成红光</b> —— 那是错的。</p>
     *
     * <h2>五级判定顺序（顺序本身就很重要）</h2>
     * <ol>
     *   <li><b>中立型</b>（{@link NeutralMob}、河豚、羊驼、山羊、熊猫、狐狸、海豚、鹦鹉螺）：
     *       对掷出者有攻击意图 → 红；否则 → <b>黄</b>。
     *       <b>必须先判</b>，否则铁傀儡（实现了 {@code NeutralMob} 但可能同时被别的机制算成 Enemy）
     *       和打怪的铁傀儡会误红。</li>
     *   <li><b>原生敌对</b>（{@link Enemy}）→ 红。</li>
     *   <li><b>其它生物对掷出者有明确攻击意图</b>（第三方模组的中立怪在打你）→ 红。</li>
     *   <li><b>友好</b>（{@link #isFriendly}）→ 蓝。</li>
     *   <li>其余未分类 → 黄（兜底）。</li>
     * </ol>
     */
    public static int factionColor(ServerLevel level, LivingEntity entity, @Nullable Entity owner) {
        // ① 中立型：只有真在打你才红，否则稳稳黄光
        if (isNeutralMob(entity) && !isFriendly(entity)) {
            return isHostileToOwner(level, entity, owner) ? COLOR_HOSTILE : COLOR_NEUTRAL;
        }
        // ② 原生敌对（含 damage_tester 测试假人）
        if (BallHostility.isHostile(entity)) {
            return COLOR_HOSTILE;
        }
        // ③ 其它非 Enemy 生物，只要确实在攻击掷出者
        if (isHostileToOwner(level, entity, owner)) {
            return COLOR_HOSTILE;
        }
        // ④ 友好
        if (isFriendly(entity)) {
            return COLOR_FRIENDLY;
        }
        // ⑤ 兜底
        return COLOR_NEUTRAL;
    }

    /**
     * <b>这只生物是不是「中立型」</b> —— 平时不主动惹人、但被惹了会还手（作者 2026-12-08）。
     *
     * <p>{@link NeutralMob} 覆盖铁傀儡、未驯服狼、蜜蜂、北极熊、末影人、僵尸猪灵 ——
     * 注意<b>已驯服的 {@link TamableAnimal} 不算中立</b>，它属于友好分支。</p>
     *
     * <p>剩下这些原版没有统一接口，但行为上确实是「不惹就不打、惹了就还手」：
     * 河豚（戳它会中毒）、羊驼与商人羊驼（吐口水）、山羊（顶人）、熊猫（会反击）、
     * 狐狸、海豚、鹦鹉螺。</p>
     */
    public static boolean isNeutralMob(LivingEntity entity) {
        if (entity instanceof NeutralMob) {
            return true;
        }
        if (entity instanceof TamableAnimal tamable && tamable.isTame()) {
            return false;   // 已驯服的宠物归友好，不当中立
        }
        return entity instanceof Pufferfish
                || entity instanceof Llama
                || entity instanceof Goat
                || entity instanceof Panda
                || entity instanceof Fox
                || entity instanceof Dolphin
                || entity instanceof AbstractNautilus;
    }

    /**
     * <b>这只生物此刻是否对掷出者有明确的攻击意图</b>（作者 2026-12-08）。
     *
     * <p>三条判据任一成立即可：</p>
     * <ol>
     *   <li>{@code getTarget()} 就是掷出者；</li>
     *   <li>{@link NeutralMob#isAngryAt} —— 原生覆盖铁傀儡、狼、蜜蜂、北极熊、末影人、僵尸猪灵；</li>
     *   <li>走 {@code Brain} AI 的生物（猪灵、山羊等）把掷出者记在 {@code ATTACK_TARGET} 记忆里。</li>
     * </ol>
     *
     * <p>⚠️ 掷出者不是 {@link LivingEntity}（比如发射器发射的球）时一律返回 {@code false} ——
     * 没有「谁」可言，谈不上敌意。</p>
     */
    public static boolean isHostileToOwner(ServerLevel level, LivingEntity entity, @Nullable Entity owner) {
        if (!(entity instanceof Mob mob) || !(owner instanceof LivingEntity ownerLiving)) {
            return false;
        }
        LivingEntity target = mob.getTarget();
        if (target != null && target.isAlive() && target.getUUID().equals(ownerLiving.getUUID())) {
            return true;
        }
        if (mob instanceof NeutralMob neutral && neutral.isAngryAt(ownerLiving, level)) {
            return true;
        }
        var brain = mob.getBrain();
        if (brain != null && brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
            var memTarget = brain.getMemory(MemoryModuleType.ATTACK_TARGET);
            if (memTarget.isPresent() && memTarget.get().isAlive()
                    && memTarget.get().getUUID().equals(ownerLiving.getUUID())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 友好生物 —— 原版没有统一接口，按「会不会主动帮玩家 / 是不是自己人」列出来
     * （铜傀儡归为友好，铁傀儡归为中立 —— 见 {@link #isNeutralMob}）。
     *
     * <p>作者 2026-12-08 补充：<b>无害鱼类（非河豚）、鱿鱼、蝙蝠、以及其余被动动物</b>
     * 都该是蓝光友好 —— 它们从设计上就不可能伤害谁。
     * 会反击的那些（羊驼、山羊、熊猫、狐狸、海豚等）已经在 {@link #isNeutralMob} 里被截住，
     * 所以这里剩下的 {@link Animal} 都是纯无害的（猪、牛、羊、鸡、兔、马、海龟、青蛙、
     * 美西螈、嗅探兽、炽足兽、骆驼……）。</p>
     */
    public static boolean isFriendly(LivingEntity entity) {
        if (entity instanceof Player) {
            return true;
        }
        if (entity instanceof AbstractVillager || entity instanceof CopperGolem || entity instanceof SnowGolem) {
            return true;
        }
        if (entity instanceof Allay) {
            return true;
        }
        if (entity instanceof TamableAnimal tamable) {
            return tamable.isTame();
        }
        // 无害鱼类：鳕鱼 / 鲑鱼 / 热带鱼（河豚已在 isNeutralMob 里归中立）
        if (entity instanceof AbstractFish && !(entity instanceof Pufferfish)) {
            return true;
        }
        if (entity instanceof Squid) {
            return true;   // 鱿鱼 / 发光鱿鱼
        }
        if (entity instanceof AmbientCreature) {
            return true;   // 蝙蝠
        }
        return entity instanceof Animal;
    }

    /**
     * 从球的位置向下找出「地面」的高度。
     *
     * <p>用原版的射线检测（{@link ClipContext}），命中方块就取命中点的 y。
     * 没命中（悬空在虚空上）返回 {@code NaN}，调用方据此跳过。</p>
     */
    private static double findGroundY(ServerLevel level, Vec3 from) {
        Vec3 to = from.add(0.0D, -MAX_GROUND_SEARCH, 0.0D);
        // ⚠️ 最后一个参数是 **CollisionContext**，不是 Entity。
        //    那个收 Entity 的重载内部会走 `CollisionContext.of(entity)`，
        //    传 null 就是 Objects.requireNonNull 直接 NPE（作者 2026-10-10 实测崩服）。
        //    「只想知道地面高度」用空上下文即可。
        BlockHitResult hit = level.clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        if (hit.getType() == HitResult.Type.MISS) {
            return Double.NaN;
        }
        return hit.getLocation().y;
    }

    // ===== 发光结束 → 染色归零（作者 2026-12-08）=====
    //
    // 若不归零，这只生物之后**因为别的原因**发光（光灵箭、【尖啸】、别的模组）时，
    // 会继续沿用【照明】留下的颜色 —— 那就成了「不是【照明】却顶着【照明】的颜色」。

    /** 发光效果到期：把染色清掉 */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onEffectExpired(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Expired event) {
        clearIfGlowing(event.getEntity(), event.getEffectInstance());
    }

    /** 发光效果被主动移除：同样清掉 */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onEffectRemoved(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Remove event) {
        clearIfGlowing(event.getEntity(), event.getEffectInstance());
    }

    /** 纯逻辑：【荧光】明黄色拖尾 / 普通红石红色拖尾 */
    public static int illuminateTrailColor(boolean hasFluorescence, int tint) {
        if (hasFluorescence) {
            return switch (tint) {
                case 0 -> 0xFFEE22;
                case 1 -> 0xFFF244;
                default -> 0xFFE010;
            };
        }
        return switch (tint) {
            case 0 -> 0xFF2020;
            case 1 -> 0xFF4020;
            default -> 0xE01010;
        };
    }

    /** 纯逻辑：染色是否该清除（未发光或到期，即使 GLOWING 仍在也清） */
public static boolean shouldClearIlluminateColor(int curColor, boolean hasGlowing, long gameTime, long expireTick) {
return curColor != 0 && (!hasGlowing || gameTime >= expireTick);
}

private static void clearIfGlowing(LivingEntity living, MobEffectInstance instance) {
        if (instance == null || !instance.getEffect().equals(MobEffects.GLOWING)) {
            return;
        }
        if (living.getData(ModAttachments.ILLUMINATE_COLOR.get()) != 0) {
            living.setData(ModAttachments.ILLUMINATE_COLOR.get(), 0);
            living.setData(ModAttachments.ILLUMINATE_EXPIRE_TICK.get(), 0L);
        }
    }

    /**
     * 兜底：每刻检查「带着染色但已经不发光了」。
     *
     * <p>三个效果事件覆盖不到的情形（比如 {@code addEffect} 被同一刻覆盖、
     * 或者别的模组直接改 NBT）就靠这条扫干净。逻辑极轻：只在 cur != 0 时才查一次 {@code hasEffect}。</p>
     */
    @net.neoforged.bus.api.SubscribeEvent
    public static void onEntityTickPost(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity living) || living.level().isClientSide()) {
            return;
        }
        int cur = living.getData(ModAttachments.ILLUMINATE_COLOR.get());
        long expire = living.getData(ModAttachments.ILLUMINATE_EXPIRE_TICK.get());
        long gameTime = living.level().getGameTime();
        if (shouldClearIlluminateColor(cur, living.hasEffect(MobEffects.GLOWING), gameTime, expire)) {
            living.setData(ModAttachments.ILLUMINATE_COLOR.get(), 0);
            living.setData(ModAttachments.ILLUMINATE_EXPIRE_TICK.get(), 0L);
        }
    }
}
