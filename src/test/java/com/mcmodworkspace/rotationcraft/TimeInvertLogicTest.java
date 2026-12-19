package com.mcmodworkspace.rotationcraft;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 【逆流】纯逻辑测试（作者 2026-12-18） */
class TimeInvertLogicTest {

    @Test
    @DisplayName("领域边界：球心 64 格内为界内、恰好 64 格仍在界内、超过即越界")
    void domainBoundary() {
        assertFalse(TimeInvertLogic.isOutOfDomain(64, 0, 0, 0, 0, 0, 64.0D));
        assertFalse(TimeInvertLogic.isOutOfDomain(0, 0, 63.99D, 0, 0, 0, 64.0D));
        assertTrue(TimeInvertLogic.isOutOfDomain(64.01D, 0, 0, 0, 0, 0, 64.0D));
        assertTrue(TimeInvertLogic.isOutOfDomain(-64.5D, 0, 0, 0, 0, 0, 64.0D));
    }

    @Test
    @DisplayName("逆流球内壁停驻：距离 >= radius - 0.35 就停")
    void innerWallStop() {
        assertFalse(TimeInvertLogic.isProjectileOutsideDomain(63.0D, 0, 0, 0, 0, 0, 64.0D));
        assertTrue(TimeInvertLogic.isProjectileOutsideDomain(63.65D, 0, 0, 0, 0, 0, 64.0D));
        assertTrue(TimeInvertLogic.isProjectileOutsideDomain(64.0D, 0, 0, 0, 0, 0, 64.0D));
    }

    @Test
    @DisplayName("倒卷插值：progress 0 = 最新点（最近停住处），1 = 最早点（出手处），中点线性")
    void recallInterpolation() {
        List<double[]> path = new ArrayList<>();
        path.add(new double[]{0, 0, 0});
        path.add(new double[]{10, 0, 0});
        path.add(new double[]{20, 0, 0});
        double[] p0 = TimeInvertLogic.sampleRecallPosition(path, 0.0D);
        double[] p1 = TimeInvertLogic.sampleRecallPosition(path, 1.0D);
        double[] pm = TimeInvertLogic.sampleRecallPosition(path, 0.5D);
        assertEquals(20.0D, p0[0], 1.0E-9D);
        assertEquals(0.0D, p1[0], 1.0E-9D);
        assertEquals(10.0D, pm[0], 1.0E-9D);
        assertNull(TimeInvertLogic.sampleRecallPosition(new ArrayList<>(), 0.5D));
        assertNull(TimeInvertLogic.sampleRecallPosition(null, 0.5D));
    }

    @Test
    @DisplayName("移动输入反转：forward / left 取相反数")
    void moveInputsInvert() {
        float[] r = TimeInvertLogic.invertMoveInputs(0.7F, -0.3F);
        assertEquals(-0.7F, r[0], 1.0E-6F);
        assertEquals(0.3F, r[1], 1.0E-6F);
        float[] z = TimeInvertLogic.invertMoveInputs(0.0F, 0.0F);
        assertEquals(0.0F, z[0], 0.0F);
        assertEquals(0.0F, z[1], 0.0F);
    }

    @Test
    @DisplayName("环形缓冲区下标：正负步进都绕回，容量 140 越界保护")
    void ringIndexBounds() {
        assertEquals(0, TimeInvertLogic.ringIndex(139, 1, 140));
        assertEquals(139, TimeInvertLogic.ringIndex(0, -1, 140));
        assertEquals(0, TimeInvertLogic.ringIndex(0, 140, 140));
        assertEquals(0, TimeInvertLogic.ringIndex(0, 0, 0));
        for (int steps = -400; steps <= 400; steps++) {
            int idx = TimeInvertLogic.ringIndex(37, steps, 140);
            assertTrue(idx >= 0 && idx < 140);
        }
    }

    @Test
    @DisplayName("正倒放索引越界保护与空缓冲")
    void replayIndexBounds() {
        assertEquals(-1, TimeInvertLogic.replayIndex(0, 1, 0));
        assertEquals(0, TimeInvertLogic.replayIndex(0, -5, 10));
        assertEquals(9, TimeInvertLogic.replayIndex(9, 99, 10));
        assertEquals(5, TimeInvertLogic.replayIndex(5, 0, 10));
    }

    @Test
    @DisplayName("幽灵方块放/拆倒放语义：只落在空气/可替换处；幽灵方块被拆无掉落")
    void ghostReplaySemantics() {
        assertTrue(TimeInvertLogic.ghostMayReplace(true));
        assertFalse(TimeInvertLogic.ghostMayReplace(false));
        assertFalse(TimeInvertLogic.replayBreakDrops(true));
        assertTrue(TimeInvertLogic.replayBreakDrops(false));
    }
    @Test
    @DisplayName("动作帧下标反转：蓝虚影倒放时 frameIndex 翻转；越界夹住")
    void reversedActionFrame() {
        assertEquals(4, TimeInvertLogic.reversedActionFrame(0, 5));
        assertEquals(0, TimeInvertLogic.reversedActionFrame(4, 5));
        assertEquals(2, TimeInvertLogic.reversedActionFrame(2, 5));
        assertEquals(0, TimeInvertLogic.reversedActionFrame(0, 0));
        assertEquals(0, TimeInvertLogic.reversedActionFrame(99, 5));
        assertEquals(4, TimeInvertLogic.reversedActionFrame(-5, 5));
    }

    @Test
    @DisplayName("蓝色 CD 高度比例：remaining / total 夹在 0..1，total<=0 视为 0")
    void blueCdHeightFraction() {
        assertEquals(1.0D, TimeInvertLogic.blueCdHeightFraction(140, 140), 1.0E-9D);
        assertEquals(0.5D, TimeInvertLogic.blueCdHeightFraction(70, 140), 1.0E-9D);
        assertEquals(0.0D, TimeInvertLogic.blueCdHeightFraction(0, 140), 1.0E-9D);
        assertEquals(0.0D, TimeInvertLogic.blueCdHeightFraction(50, 0), 1.0E-9D);
        assertEquals(1.0D, TimeInvertLogic.blueCdHeightFraction(500, 140), 1.0E-9D);
        assertEquals(0.0D, TimeInvertLogic.blueCdHeightFraction(-10, 140), 1.0E-9D);
    }

    @Test
    @DisplayName("幽灵方块防刷：带方块实体的方块不得放置成幽灵方块")
    void ghostBlockEntityRefusal() {
        assertTrue(TimeInvertLogic.ghostAllowsBlockEntity(false));
        assertFalse(TimeInvertLogic.ghostAllowsBlockEntity(true));
    }
    @Test
    @DisplayName("滑动窗口与 recordTick 对齐：录 200 帧只保留 60..199，过期动作过滤，190 刻动作对齐对应帧")
    void slidingWindowAndRecordTickAlignment() {
        TimeRecordBuffer buf = new TimeRecordBuffer();
        for (int i = 0; i < 200; i++) {
            TimeRecordBuffer.Frame f = new TimeRecordBuffer.Frame();
            f.x = i;
            buf.record(f);
        }
        assertEquals(140, buf.size());
        assertEquals(60, buf.minTick());
        assertEquals(199, buf.maxTick());
        assertEquals(190, buf.oldest(130).recordTick);

        TimeRecordBuffer.Action oldA = new TimeRecordBuffer.Action();
        oldA.kind = TimeRecordBuffer.Action.KIND_BREAK;
        oldA.recordTick = 10;
        buf.addAction(oldA);
        TimeRecordBuffer.Action newA = new TimeRecordBuffer.Action();
        newA.kind = TimeRecordBuffer.Action.KIND_BREAK;
        newA.recordTick = 190;
        buf.addAction(newA);

        List<TimeRecordBuffer.Action> win = buf.actionsInWindow();
        assertEquals(1, win.size());
        assertEquals(190, win.get(0).recordTick);
        for (TimeRecordBuffer.Action a : win) {
            assertTrue(a.recordTick >= buf.minTick() && a.recordTick <= buf.maxTick());
        }

        TimeRecordBuffer.RecordedProjectile rp = new TimeRecordBuffer.RecordedProjectile();
        rp.startRecordTick = 50;
        rp.endRecordTick = 199;
        for (int tk = 50; tk <= 199; tk++) {
            rp.positions.add(new double[]{tk, 0, 0});
        }
        buf.addProjectile(rp);
        List<TimeRecordBuffer.RecordedProjectile> winP = buf.projectilesInWindow();
        assertEquals(1, winP.size());
        assertEquals(60, winP.get(0).startRecordTick);
        assertEquals(199, winP.get(0).endRecordTick);
        assertEquals(140, winP.get(0).positions.size());
        assertEquals(60.0D, winP.get(0).positions.get(0)[0], 1.0E-9D);
    }

    @Test
    @DisplayName("正虚影停驻不循环：40 帧倒放到 0 后 holding 停驻不跳回 39；switchToForward 从停驻下标正放到末帧停驻")
    void phantomHoldingAndSwitchForward() {
        int cursor = 39;
        int holding = 0;
        for (int i = 0; i < 39; i++) {
            int[] r = TimeInvertLogic.advancePhantom(cursor, -1, 40);
            cursor = r[0];
            holding = r[1];
        }
        assertEquals(0, cursor);
        assertEquals(0, holding);
        int[] end = TimeInvertLogic.advancePhantom(cursor, -1, 40);
        assertEquals(0, end[0]);
        assertEquals(1, end[1]);       // 到头停驻，不循环回 39

        // 切换正放：从当前停驻的 0 开始，逐帧到 39
        cursor = end[0];
        int h = 0;
        for (int i = 0; i < 39; i++) {
            int[] r = TimeInvertLogic.advancePhantom(cursor, 1, 40);
            cursor = r[0];
            h = r[1];
        }
        assertEquals(39, cursor);
        assertEquals(0, h);
        int[] fwdEnd = TimeInvertLogic.advancePhantom(cursor, 1, 40);
        assertEquals(39, fwdEnd[0]);
        assertEquals(1, fwdEnd[1]);
    }

    @Test
    @DisplayName("同批次虚影同步消散：全部 holding 才可消散")
    void sessionSyncDismiss() {
        assertFalse(TimeInvertLogic.sessionAllHolding(new boolean[0]));
        assertFalse(TimeInvertLogic.sessionAllHolding(new boolean[]{true, false}));
        assertTrue(TimeInvertLogic.sessionAllHolding(new boolean[]{true, true}));
        assertTrue(TimeInvertLogic.sessionAllHolding(new boolean[]{true}));
    }

    @Test
    @DisplayName("弹射物轨迹索引：区间内正/倒放均取对应下标，离开区间返回 -1 触发回收")
    void projectileTrajectoryIndex() {
        assertEquals(0, TimeInvertLogic.projectileIndex(100, 100, 120));
        assertEquals(10, TimeInvertLogic.projectileIndex(110, 100, 120));
        assertEquals(20, TimeInvertLogic.projectileIndex(120, 100, 120));
        assertEquals(-1, TimeInvertLogic.projectileIndex(99, 100, 120));
        assertEquals(-1, TimeInvertLogic.projectileIndex(121, 100, 120));
    }
    @Test
    @DisplayName("虚影扫掠判定：零步进首帧兜底放行，非首帧静止拦截，正常飞行放行")
    void phantomShouldSweepTest() {
        assertTrue(TimeInvertLogic.phantomShouldSweep(0.0D, true));
        assertFalse(TimeInvertLogic.phantomShouldSweep(0.0D, false));
        assertFalse(TimeInvertLogic.phantomShouldSweep(0.019D, false));
        assertTrue(TimeInvertLogic.phantomShouldSweep(0.02D, false));
        assertTrue(TimeInvertLogic.phantomShouldSweep(0.5D, false));
    }

    @Test
    @DisplayName("虚影等效速度：步进速度过小时回落峰值速度或基础物理速度")
    void phantomEffectiveSpeedTest() {
        assertEquals(1.5D, TimeInvertLogic.phantomEffectiveSpeed(0.01D, 1.5D, 1.0D), 1.0E-9D);
        assertEquals(1.0D, TimeInvertLogic.phantomEffectiveSpeed(0.01D, 0.0D, 1.0D), 1.0E-9D);
        assertEquals(1.0D, TimeInvertLogic.phantomEffectiveSpeed(0.01D, 0.05D, 1.0D), 1.0E-9D);
        assertEquals(0.8D, TimeInvertLogic.phantomEffectiveSpeed(0.8D, 0.3D, 1.0D), 1.0E-9D);
        assertEquals(1.0D, TimeInvertLogic.phantomEffectiveSpeed(0.8D, 0.0D, 1.0D), 1.0E-9D);
    }

    @Test
    @DisplayName("虚影箭伤害：基础伤害与峰值速度协同计算，保底 1")
    void phantomArrowDamageTest() {
        assertEquals(4.0F, TimeInvertLogic.phantomArrowDamage(0.0D, 0.0D, 0.0D), 1.0E-6F);
        assertEquals(10.0F, TimeInvertLogic.phantomArrowDamage(2.0D, 0.1D, 5.0D), 1.0E-6F);
        assertEquals(12.0F, TimeInvertLogic.phantomArrowDamage(2.0D, 6.0D, 5.0D), 1.0E-6F);
        assertEquals(4.0F, TimeInvertLogic.phantomArrowDamage(1.0D, 0.0D, 3.5D), 1.0E-6F);
    }
    @Test
    @DisplayName("虚影步态速度：水平步距小于 0.005 为 0，其余映射 0..1")
    void phantomWalkSpeedTest() {
        assertEquals(0.0F, TimeInvertLogic.phantomWalkSpeed(0.0D), 1.0E-6F);
        assertEquals(0.0F, TimeInvertLogic.phantomWalkSpeed(0.004D), 1.0E-6F);
        assertEquals(0.4F, TimeInvertLogic.phantomWalkSpeed(0.1D), 1.0E-6F);
        assertEquals(1.0F, TimeInvertLogic.phantomWalkSpeed(1.0D), 1.0E-6F);
        assertEquals(0.02F, TimeInvertLogic.phantomWalkSpeed(0.005D), 1.0E-6F);
    }

    @Test
    @DisplayName("虚影动作挥手进度：1 - remaining/duration，夹在 0..1，参数无效返回 0")
    void phantomActionSwingProgressTest() {
        assertEquals(0.0F, TimeInvertLogic.phantomActionSwingProgress(0, 6), 1.0E-6F);
        assertEquals(0.0F, TimeInvertLogic.phantomActionSwingProgress(3, 0), 1.0E-6F);
        assertEquals(0.0F, TimeInvertLogic.phantomActionSwingProgress(6, 6), 1.0E-6F);
        assertEquals(0.5F, TimeInvertLogic.phantomActionSwingProgress(3, 6), 1.0E-6F);
        assertEquals(1.0F - 1.0F / 6.0F, TimeInvertLogic.phantomActionSwingProgress(1, 6), 1.0E-6F);
        assertEquals(0.0F, TimeInvertLogic.phantomActionSwingProgress(7, 6), 1.0E-6F);
    }
    @Test
    @DisplayName("虚影近战伤害：优先真实录制伤害，其次保底，最后 1.0")
    void phantomMeleeDamageTest() {
        assertEquals(7.5F, TimeInvertLogic.phantomMeleeDamage(7.5F, 2.0F), 1.0E-6F);
        assertEquals(2.0F, TimeInvertLogic.phantomMeleeDamage(0.0F, 2.0F), 1.0E-6F);
        assertEquals(1.0F, TimeInvertLogic.phantomMeleeDamage(0.0F, 0.0F), 1.0E-6F);
        assertEquals(2.0F, TimeInvertLogic.phantomMeleeDamage(-1.0F, 2.0F), 1.0E-6F);
    }

    @Test
    @DisplayName("虚影近战命中：超出 reach+0.75 不中，正对点积或录制击中点附近命中")
    void phantomMeleeHitsTargetTest() {
        assertFalse(TimeInvertLogic.phantomMeleeHitsTarget(20.0D, 3.0D, 1.0D, 0.0D));
        assertTrue(TimeInvertLogic.phantomMeleeHitsTarget(1.0D, 3.0D, 0.15D, 100.0D));
        assertFalse(TimeInvertLogic.phantomMeleeHitsTarget(1.0D, 3.0D, 0.149D, 100.0D));
        assertTrue(TimeInvertLogic.phantomMeleeHitsTarget(1.0D, 3.0D, 0.0D, 2.25D));
        assertFalse(TimeInvertLogic.phantomMeleeHitsTarget(1.0D, 3.0D, 0.0D, 2.26D));
    }
    @Test
    @DisplayName("防湮灭保护：玩家级宽限期内旧虚影也不湮灭；宽限结束且虚影满延迟才允许")
    void annihilationGraceTest() {
        assertTrue(TimeInvertLogic.isAnnihilationGraceActive(50L, 80L, 30, 20));
        assertTrue(TimeInvertLogic.isAnnihilationGraceActive(79L, 80L, 20, 20));
        assertTrue(TimeInvertLogic.isAnnihilationGraceActive(80L, 80L, 19, 20));
        assertFalse(TimeInvertLogic.isAnnihilationGraceActive(80L, 80L, 20, 20));
        assertFalse(TimeInvertLogic.isAnnihilationGraceActive(100L, 80L, 25, 20));
    }
    @Test
    @DisplayName("近战伤害类型分类：长矛优先，其次重锤猛击，其次普通攻击，其余 -1")
    void classifyMeleeDamageKindTest() {
        assertEquals(TimeInvertLogic.DMG_SPEAR,
                TimeInvertLogic.classifyMeleeDamageKind(true, true, false));
        assertEquals(TimeInvertLogic.DMG_SPEAR,
                TimeInvertLogic.classifyMeleeDamageKind(false, true, true));
        assertEquals(TimeInvertLogic.DMG_MACE_SMASH,
                TimeInvertLogic.classifyMeleeDamageKind(true, false, true));
        assertEquals(TimeInvertLogic.DMG_PLAYER_ATTACK,
                TimeInvertLogic.classifyMeleeDamageKind(true, false, false));
        assertEquals(-1, TimeInvertLogic.classifyMeleeDamageKind(false, false, false));
    }

    @Test
    @DisplayName("击退方向符号：倒放为 -1（反向拉拽），正放为 +1")
    void knockbackDirectionSignTest() {
        assertEquals(-1.0D, TimeInvertLogic.knockbackDirectionSign(true), 1.0E-9D);
        assertEquals(1.0D, TimeInvertLogic.knockbackDirectionSign(false), 1.0E-9D);
    }
    @Test
    @DisplayName("过期弹射物：endRecordTick 比窗口最早刻早 20 刻以上才算过期")
    void projectileExpiredTest() {
        assertTrue(TimeInvertLogic.isProjectileExpired(79, 100));
        assertFalse(TimeInvertLogic.isProjectileExpired(80, 100));
        assertFalse(TimeInvertLogic.isProjectileExpired(100, 100));
        assertFalse(TimeInvertLogic.isProjectileExpired(150, 100));
    }
    @Test
    @DisplayName("逆流球受保护：逆流中或倒卷回收中均为 true，两者都否才 false")
    void invertBallProtectedTest() {
        assertTrue(TimeInvertLogic.isInvertBallProtected(true, false));
        assertTrue(TimeInvertLogic.isInvertBallProtected(false, true));
        assertTrue(TimeInvertLogic.isInvertBallProtected(true, true));
        assertFalse(TimeInvertLogic.isInvertBallProtected(false, false));
    }
    @Test
    @DisplayName("倒卷段采样：多折点不丢拐点、单点原样、边界不重复")
    void sampleRecallSegmentPointsTest() {
        List<double[]> path = new java.util.ArrayList<>();
        path.add(new double[]{0, 0, 0});
        path.add(new double[]{10, 0, 0});
        path.add(new double[]{20, 0, 0});
        path.add(new double[]{30, 0, 0});
        // progress 0 = 最新点 (下标 3 = 30)，progress 1 = 最早点 (下标 0 = 0)
        List<double[]> pts = TimeInvertLogic.sampleRecallSegmentPoints(path, 0.0D, 0.5D);
        assertEquals(3, pts.size());
        assertEquals(30.0D, pts.get(0)[0], 1.0E-6D);
        assertEquals(20.0D, pts.get(1)[0], 1.0E-6D);
        assertEquals(15.0D, pts.get(2)[0], 1.0E-6D);

        // 相同进度不产生点
        assertTrue(TimeInvertLogic.sampleRecallSegmentPoints(path, 0.3D, 0.3D).isEmpty());
        // 终点边界
        List<double[]> tail = TimeInvertLogic.sampleRecallSegmentPoints(path, 0.9D, 1.0D);
        assertEquals(2, tail.size());
        assertEquals(0.0D, tail.get(tail.size() - 1)[0], 1.0E-6D);

        // 单点路径
        List<double[]> single = new java.util.ArrayList<>();
        single.add(new double[]{5, 6, 7});
        List<double[]> sp = TimeInvertLogic.sampleRecallSegmentPoints(single, 0.0D, 0.5D);
        assertEquals(1, sp.size());
        assertEquals(5.0D, sp.get(0)[0], 1.0E-9D);
        // 空路径
        assertTrue(TimeInvertLogic.sampleRecallSegmentPoints(new java.util.ArrayList<>(), 0.0D, 1.0D).isEmpty());
    }

    @Test
    @DisplayName("轨迹拐角判定：长度不足不拐，点积 < 0.5 才算拐角")
    void trajectoryCornerTest() {
        assertTrue(TimeInvertLogic.isTrajectoryCorner(1, 0, 0, 0, 1, 0));
        assertFalse(TimeInvertLogic.isTrajectoryCorner(1, 0, 0, 1, 0, 0));
        assertFalse(TimeInvertLogic.isTrajectoryCorner(0.01, 0, 0, 1, 0, 0));
        assertFalse(TimeInvertLogic.isTrajectoryCorner(1, 0, 0, 0.01, 0, 0));
        assertTrue(TimeInvertLogic.isTrajectoryCorner(1, 0, 0, 0.3, 0.9, 0));
        assertFalse(TimeInvertLogic.isTrajectoryCorner(1, 0, 0, 1, 0.2, 0));
    }
    @Test
    @DisplayName("目标范围判定：负半径无效，边界含等号，超距为 false")
    void recordedTargetWithinRangeTest() {
        assertTrue(TimeInvertLogic.isRecordedTargetWithinRange(9.0D, 3.0D));
        assertTrue(TimeInvertLogic.isRecordedTargetWithinRange(0.0D, 0.0D));
        assertFalse(TimeInvertLogic.isRecordedTargetWithinRange(9.0001D, 3.0D));
        assertFalse(TimeInvertLogic.isRecordedTargetWithinRange(0.0D, -1.0D));
    }

    @Test
    @DisplayName("统一绝对刻时钟：保留正 recordTick、裸 0 值自动递增、动作/弹射物窗口精确对齐")
    void unifiedAbsoluteClockTest() {
        TimeRecordBuffer buf = new TimeRecordBuffer();
        for (int i = 0; i < 3; i++) {
            TimeRecordBuffer.Frame f = new TimeRecordBuffer.Frame();
            f.recordTick = 1000 + i;
            f.x = i;
            buf.record(f);
        }
        assertEquals(1000, buf.minTick());
        assertEquals(1002, buf.maxTick());
        TimeRecordBuffer.Frame auto = new TimeRecordBuffer.Frame();
        auto.recordTick = 0;
        buf.record(auto);
        assertEquals(1003, buf.maxTick());

        TimeRecordBuffer.Action a = new TimeRecordBuffer.Action();
        a.kind = TimeRecordBuffer.Action.KIND_ATTACK;
        a.recordTick = 1002;
        buf.addAction(a);
        TimeRecordBuffer.Action b = new TimeRecordBuffer.Action();
        b.kind = TimeRecordBuffer.Action.KIND_ATTACK;
        buf.addAction(b);
        assertEquals(1003, b.recordTick);
        List<TimeRecordBuffer.Action> win = buf.actionsInWindow();
        assertEquals(2, win.size());
        assertTrue(win.stream().anyMatch(x -> x.recordTick == 1002));
        assertTrue(win.stream().anyMatch(x -> x.recordTick == 1003));

        TimeRecordBuffer.RecordedProjectile rp = new TimeRecordBuffer.RecordedProjectile();
        rp.startRecordTick = 1001;
        rp.endRecordTick = 1003;
        for (int t = 1001; t <= 1003; t++) {
            rp.positions.add(new double[]{t, 0, 0});
        }
        buf.addProjectile(rp);
        List<TimeRecordBuffer.RecordedProjectile> wp = buf.projectilesInWindow();
        assertEquals(1, wp.size());
        assertEquals(1001, wp.get(0).startRecordTick);
        assertEquals(1003, wp.get(0).endRecordTick);
        assertEquals(3, wp.get(0).positions.size());
        assertEquals(1001.0D, wp.get(0).positions.get(0)[0], 1.0E-9D);
    }
    @Test
    @DisplayName("虚影单趟命中上限：不坚固无穿透=1（实录多命中保底）、坚固无穿透≥4、穿透N=N+1")
    void phantomMaxEntityHitsTest() {
        assertEquals(1, TimeInvertLogic.phantomMaxEntityHits(false, 0, 0));
        assertEquals(3, TimeInvertLogic.phantomMaxEntityHits(false, 0, 3));
        assertEquals(4, TimeInvertLogic.phantomMaxEntityHits(true, 0, 0));
        assertEquals(5, TimeInvertLogic.phantomMaxEntityHits(true, 0, 5));
        assertEquals(3, TimeInvertLogic.phantomMaxEntityHits(false, 2, 0));
        assertEquals(6, TimeInvertLogic.phantomMaxEntityHits(true, 2, 6));
        assertEquals(2, TimeInvertLogic.phantomMaxEntityHits(false, 1, 0));
        assertEquals(1, TimeInvertLogic.phantomMaxEntityHits(false, -1, 0));
    }
    @Test
    @DisplayName("方块回放方向：倒放挖=放幽灵、倒放放=破坏、正放挖=破坏、正放放=放幽灵")
    void blockReplayDirectionTest() {
        assertTrue(TimeInvertLogic.blockReplayShouldPlaceGhost(true, true));
        assertFalse(TimeInvertLogic.blockReplayShouldPlaceGhost(false, true));
        assertFalse(TimeInvertLogic.blockReplayShouldPlaceGhost(true, false));
        assertTrue(TimeInvertLogic.blockReplayShouldPlaceGhost(false, false));
    }
}