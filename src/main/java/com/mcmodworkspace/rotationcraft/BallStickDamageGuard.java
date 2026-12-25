package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * <b>【粘附】伤害的「无视且不产生无敌帧」守卫</b>（作者 2026-12-06 指定）。
 *
 * <h2>要解决什么</h2>
 * <p>【粘附】是<b>每刻判定一次</b>的组合类词条（0.5 秒后每刻一次命中 + 扣 2 耐久）。
 * 而原版 {@code LivingEntity.hurtServer} 有一条硬规则（26.2 源码 L1270-1293）：</p>
 *
 * <pre>
 * if (this.invulnerableTime &gt; 10.0F &amp;&amp; !source.is(BYPASSES_COOLDOWN)) {
 *     if (damage &lt;= this.lastHurt) return false;          // ← 整次被拒
 *     this.actuallyHurt(level, source, damage - this.lastHurt);   // ← 只造成差额
 * }
 * ...
 * this.invulnerableTime = this.damageContainers.peek().getPostAttackInvulnerabilityTicks();
 * </pre>
 *
 * <p>于是第一刻打完，{@code invulnerableTime} 被设成 {@code INVULNERABLE_DURATION}(20)，
 * 接下来 10 刻内的每次粘附判定<b>全部返回 false</b> —— 「每刻一次命中」变成空转，
 * 而且粘附还会替目标挡掉别的伤害来源。</p>
 *
 * <h2>怎么修（两件事，一次说清）</h2>
 * <ol>
 *   <li><b>无视现有无敌帧</b> —— 伤害前把 {@code invulnerableTime} 清零。
 *       它在 {@code Entity} 里是 {@code public int}（javap 核实），可以直接写。</li>
 *   <li><b>不产生新的无敌帧</b> —— {@link LivingIncomingDamageEvent#setInvulnerabilityTicks(int)}
 *       设 0。这一句就是关键：原版事后那句 {@code invulnerableTime = getPostAttackInvulnerabilityTicks()}
 *       读的就是它，设 0 之后打完仍然是 0。</li>
 * </ol>
 *
 * <p>⚠️ 之所以不用「记录旧值 / 事后恢复」那套（任务清单原本的方案）：
 * {@code setInvulnerabilityTicks(0)} 是 NeoForge 开出来的<b>官方扩展点</b>，
 * 比跨事件存 Map 再恢复更短、更没有时序缝隙（{@code LivingDamageEvent.Post}
 * 只在伤害真的落地时才发，被闪避 / 免疫时压根不发，Map 就会漏）。
 * 按项目「侵入手段优先级」那条，能用官方扩展点就不绕。</p>
 *
 * <h2>怎么认「这是粘附伤害」</h2>
 * <p>{@link BallPhysicsCore#IN_STICK_STRIKE} 是 {@code ThreadLocal<Boolean>}：
 * {@code stickStrike} 整段用 try/finally 把它置真 —— 期间<b>任何</b>伤害
 * （直接 hurtServer、引雷闪电、熔融烧伤、尖刺锥子……）都算粘附伤害。
 * 尖刺锥子若晚几 tick 才命中，靠 {@code DripstoneShard.fromStick} 兜住。</p>
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallStickDamageGuard {

    private BallStickDamageGuard() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!isStickDamage(event)) {
            return;
        }
        // ① 无视现有无敌帧（兼容 MC 26.3 damageCooldownTime 与旧 invulnerableTime）
        event.getEntity().damageCooldownTime = 0;
        event.getEntity().setInvulnerableTime(0);
        // ② 不产生新的无敌帧 —— 原版事后读的就是这个值
        event.setInvulnerabilityTicks(0);
    }

    /** 这一击是不是【粘附】打出来的 */
    private static boolean isStickDamage(LivingIncomingDamageEvent event) {
        // 正在 stickStrike 里同步触发的（直接命中 / 闪电 / 熔融 / 当场射出的锥子）
        if (Boolean.TRUE.equals(BallPhysicsCore.IN_STICK_STRIKE.get())) {
            return true;
        }
        // 粘附期间射出、但晚几 tick 才命中的滴水石锥
        return event.getSource().getDirectEntity()
                instanceof com.mcmodworkspace.rotationcraft.entity.DripstoneShard shard
                && shard.isFromStick();
    }
}
