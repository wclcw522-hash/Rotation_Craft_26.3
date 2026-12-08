package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.entity.ShockArcEntity;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;

/**
 * {@link ShockArcEntity} 的渲染状态快照（作者 2026-12-20）。
 *
 * <p>渲染线程拿不到实体本身，只能拿这个快照 —— 所以起点之外的两个量
 * （终点相对偏移、锯齿随机种子）都要在 {@code extractRenderState} 里抄过来。</p>
 */
public class ShockArcRenderState extends EntityRenderState {

    /** 终点相对起点的偏移（起点就是实体位置，已经在 {@code EntityRenderState} 里） */
    public Vec3 endOffset = Vec3.ZERO;

    /** 锯齿形状的随机种子 —— 服务端每 2 刻换一次，客户端据此重算抖动 */
    public int seed = 0;
}
