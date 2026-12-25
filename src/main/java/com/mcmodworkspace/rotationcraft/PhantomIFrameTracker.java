package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.mixin.LivingEntityAccessorMixin;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 【逆流】虚影攻击的独立无敌帧（1.2.3.86）：
 * 每个 (channelId=攻击虚影 UUID, targetId=目标 UUID) 通道各自记录 10 刻无敌帧与 lastHurt，
 * 攻击时临时保存/恢复目标原版 invulnerableTime 与 lastHurt，不污染玩家本体与其他伤害源。
 */
public final class PhantomIFrameTracker {

    public static final int IFRAME_TICKS = 10;

    private PhantomIFrameTracker() {
    }

    public record Entry(long expireTick, float lastHurt) {
    }

    public record Decision(boolean allow, float effectiveDamage, float newLastHurt, long newExpireTick) {
    }

    private record Key(UUID channelId, UUID targetId) {
    }

    private static final Map<Key, Entry> ENTRIES = new ConcurrentHashMap<>();
    private static int calls = 0;

    /** 纯逻辑决策：无记录/已过期 → 全额；10 刻内低伤或同伤 → 拒绝；高伤 → 只补差价且不延长到期刻 */
    public static Decision decide(boolean hasEntry, long expireTick, float lastHurt, long now, float dmg) {
        if (!hasEntry || now >= expireTick) {
            return new Decision(true, dmg, dmg, now + IFRAME_TICKS);
        }
        if (dmg <= lastHurt) {
            return new Decision(false, 0.0F, lastHurt, expireTick);
        }
        return new Decision(true, dmg - lastHurt, dmg, expireTick);
    }

    /** 上下文独立通道的 ThreadLocal：虚影回放命中期间为当前虚影/弹射物 UUID */
    private static final ThreadLocal<UUID> ACTIVE_CHANNEL = new ThreadLocal<>();

    /** 派生独立子通道（同一虚影的不同伤害来源互不吞无敌帧） */
    public static UUID deriveSubChannel(UUID baseChannel, String tag) {
        return UUID.nameUUIDFromBytes((baseChannel + ":" + tag)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public static boolean hasActiveChannel() {
        return ACTIVE_CHANNEL.get() != null;
    }

    public static UUID activeChannel() {
        return ACTIVE_CHANNEL.get();
    }

    /** 嵌套安全的通道上下文执行器 */
    public static void runWithChannel(UUID baseChannel, Runnable action) {
        UUID prev = ACTIVE_CHANNEL.get();
        ACTIVE_CHANNEL.set(baseChannel);
        try {
            action.run();
        } finally {
            if (prev == null) {
                ACTIVE_CHANNEL.remove();
            } else {
                ACTIVE_CHANNEL.set(prev);
            }
        }
    }

    /** 词条附带伤害统一入口：有虚影上下文走独立子通道，否则透传原版 hurtServer */
    public static boolean hurtWithContext(ServerLevel level, LivingEntity target,
                                          String subTag, DamageSource src, float dmg) {
        UUID base = ACTIVE_CHANNEL.get();
        if (base == null) {
            return target.hurtServer(level, src, dmg);
        }
        return hurtWithIndependentIFrames(level, target, deriveSubChannel(base, subTag), src, dmg);
    }
    public static boolean hurtWithIndependentIFrames(ServerLevel level, LivingEntity target,
                                                     UUID channelId, DamageSource src, float dmg) {
        if (level == null || target == null || channelId == null || src == null) {
            return false;
        }
        long now = level.getGameTime();
        Key key = new Key(channelId, target.getUUID());
        Entry oldEntry = ENTRIES.get(key);
        Decision d = oldEntry == null
                ? decide(false, 0L, 0.0F, now, dmg)
                : decide(true, oldEntry.expireTick(), oldEntry.lastHurt(), now, dmg);
        if (!d.allow()) {
            return false;
        }
        int savedCooldown = target.damageCooldownTime;
        int savedInvul = target.getInvulnerableTime();
        float savedLastHurt = ((LivingEntityAccessorMixin) target).rotationcraft$getLastHurt();
        ENTRIES.put(key, new Entry(d.newExpireTick(), d.newLastHurt()));
        boolean hurt;
        target.damageCooldownTime = 0;
        target.setInvulnerableTime(0);
        try {
            hurt = target.hurtServer(level, src, d.effectiveDamage());
        } finally {
            target.damageCooldownTime = savedCooldown;
            target.setInvulnerableTime(savedInvul);
            ((LivingEntityAccessorMixin) target).rotationcraft$setLastHurt(savedLastHurt);
        }
        if (!hurt) {
            if (oldEntry == null) {
                ENTRIES.remove(key);
            } else {
                ENTRIES.put(key, oldEntry);
            }
            return false;
        }
        if (++calls % 256 == 0) {
            cleanupExpired(now);
        }
        return true;
    }

    /** 清理已过期条目，返回清理数量 */
    public static int cleanupExpired(long now) {
        int removed = 0;
        for (Iterator<Map.Entry<Key, Entry>> it = ENTRIES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Key, Entry> en = it.next();
            if (now >= en.getValue().expireTick()) {
                it.remove();
                removed++;
            }
        }
        return removed;
    }

    public static void clear() {
        ENTRIES.clear();
        calls = 0;
    }

    public static int size() {
        return ENTRIES.size();
    }
}
