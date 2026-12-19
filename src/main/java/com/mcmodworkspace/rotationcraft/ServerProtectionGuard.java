package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.SummonedBee;
import com.mcmodworkspace.rotationcraft.entity.TimePhantomEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

import java.util.UUID;

/**
 * 统一服务端保护层：出生点/区块交互/领地保护、mobGriefing、PVP 与队伍友伤、发射器策略、细粒度特性开关。
 * 纯逻辑决策方法抽出为静态函数（不依赖 ServerLevel），便于单测直接覆盖开关组合。
 */
public final class ServerProtectionGuard {

    private ServerProtectionGuard() {
    }

    /** 行为体类型：玩家 / 有主实体 / 无主（含发射器） */
    public static final int ACTOR_PLAYER = 0;
    public static final int ACTOR_ENTITY = 1;
    public static final int ACTOR_NONE = 2;

    // ============================================================
    //  纯逻辑决策（可单测）
    // ============================================================

    public static boolean decideBlockPolicy(boolean loaded, boolean fromDispenser,
                                            boolean dispenserAllowBlockGriefing,
                                            boolean respectBlockProtection, int actorKind,
                                            boolean spawnProtected, boolean mayInteract,
                                            boolean breakCanceled,
                                            boolean respectMobGriefing, boolean mobGriefAllowed,
                                            boolean gameRuleMobGriefing) {
        if (!loaded) {
            return false;
        }
        if (fromDispenser && !dispenserAllowBlockGriefing) {
            return false;
        }
        if (!respectBlockProtection) {
            return true;
        }
        if (actorKind == ACTOR_PLAYER) {
            return !spawnProtected && mayInteract && !breakCanceled;
        }
        if (actorKind == ACTOR_ENTITY) {
            return (!respectMobGriefing || mobGriefAllowed) && mayInteract;
        }
        if (fromDispenser) {
            return true;
        }
        return !respectMobGriefing || gameRuleMobGriefing;
    }

    public static boolean decidePlacePolicy(boolean loaded, boolean fromDispenser,
                                            boolean dispenserAllowBlockGriefing,
                                            boolean respectBlockProtection, int actorKind,
                                            boolean spawnProtected, boolean mayInteract,
                                            boolean placeCanceled,
                                            boolean respectMobGriefing, boolean mobGriefAllowed,
                                            boolean gameRuleMobGriefing) {
        if (!loaded) {
            return false;
        }
        if (fromDispenser && !dispenserAllowBlockGriefing) {
            return false;
        }
        if (!respectBlockProtection) {
            return true;
        }
        if (actorKind == ACTOR_PLAYER) {
            return !spawnProtected && mayInteract && !placeCanceled;
        }
        if (actorKind == ACTOR_ENTITY) {
            return (!respectMobGriefing || mobGriefAllowed) && mayInteract && !placeCanceled;
        }
        return (!respectMobGriefing || gameRuleMobGriefing) && !placeCanceled;
    }

    public static boolean decidePvpPolicy(boolean victimRestricted, boolean fromDispenser,
                                          boolean dispenserAllowPvp, boolean respectPvpProtection,
                                          boolean attackerIsPlayer, boolean attackerIsVictim,
                                          boolean pvpAllowed, boolean canHarmPlayer,
                                          boolean resolvedNull, boolean hasKnownOwnerUuid) {
        if (victimRestricted) {
            return false;
        }
        if (fromDispenser && !dispenserAllowPvp) {
            return false;
        }
        if (!respectPvpProtection) {
            return true;
        }
        if (attackerIsPlayer && !attackerIsVictim) {
            return pvpAllowed && canHarmPlayer;
        }
        if (resolvedNull && hasKnownOwnerUuid && !pvpAllowed) {
            return false;
        }
        if (resolvedNull && fromDispenser && !pvpAllowed) {
            return false;
        }
        return true;
    }

    // ============================================================
    //  服务端检查
    // ============================================================

    public static boolean canBreakBlock(ServerLevel level, BlockPos pos, Entity owner, boolean fromDispenser) {
        if (level == null || pos == null) {
            return false;
        }
        boolean loaded = level.isLoaded(pos);
        if (!loaded) {
            return false;
        }
        if (fromDispenser && !Config.dispenserAllowBlockGriefing()) {
            return false;
        }
        if (!Config.respectBlockProtection()) {
            return true;
        }
        BlockState state = level.getBlockState(pos);
        boolean gameRule = level.getGameRules().get(GameRules.MOB_GRIEFING);
        if (owner instanceof ServerPlayer sp) {
            boolean spawnProtected = level.getServer() != null
                    && level.getServer().isUnderSpawnProtection(level, pos, sp);
            boolean mayInteract = sp.mayInteract(level, pos);
            boolean canceled = CommonHooks.fireBlockBreak(level,
                    sp.gameMode.getGameModeForPlayer(), sp, pos, state).isCanceled();
            return decideBlockPolicy(true, fromDispenser, Config.dispenserAllowBlockGriefing(),
                    true, ACTOR_PLAYER, spawnProtected, mayInteract, canceled,
                    Config.respectMobGriefing(), false, gameRule);
        }
        if (owner != null) {
            boolean mayInteract = level.mayInteract(owner, pos);
            boolean griefAllowed = EventHooks.canEntityGrief(level, owner);
            return decideBlockPolicy(true, fromDispenser, Config.dispenserAllowBlockGriefing(),
                    true, ACTOR_ENTITY, false, mayInteract, false,
                    Config.respectMobGriefing(), griefAllowed, gameRule);
        }
        return decideBlockPolicy(true, fromDispenser, Config.dispenserAllowBlockGriefing(),
                true, ACTOR_NONE, false, false, false,
                Config.respectMobGriefing(), false, gameRule);
    }

    public static boolean canPlaceOrModifyBlock(ServerLevel level, BlockPos pos, Entity owner, boolean fromDispenser) {
        if (level == null || pos == null) {
            return false;
        }
        boolean loaded = level.isLoaded(pos);
        if (!loaded) {
            return false;
        }
        if (fromDispenser && !Config.dispenserAllowBlockGriefing()) {
            return false;
        }
        if (!Config.respectBlockProtection()) {
            return true;
        }
        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos);
        boolean gameRule = level.getGameRules().get(GameRules.MOB_GRIEFING);
        if (owner instanceof ServerPlayer sp) {
            boolean spawnProtected = level.getServer() != null
                    && level.getServer().isUnderSpawnProtection(level, pos, sp);
            boolean mayInteract = sp.mayInteract(level, pos);
            boolean canceled = EventHooks.onBlockPlace(sp, snapshot, Direction.UP);
            return decidePlacePolicy(true, fromDispenser, Config.dispenserAllowBlockGriefing(),
                    true, ACTOR_PLAYER, spawnProtected, mayInteract, canceled,
                    Config.respectMobGriefing(), false, gameRule);
        }
        if (owner != null) {
            boolean mayInteract = level.mayInteract(owner, pos);
            boolean griefAllowed = EventHooks.canEntityGrief(level, owner);
            boolean canceled = EventHooks.onBlockPlace(owner, snapshot, Direction.UP);
            return decidePlacePolicy(true, fromDispenser, Config.dispenserAllowBlockGriefing(),
                    true, ACTOR_ENTITY, false, mayInteract, canceled,
                    Config.respectMobGriefing(), griefAllowed, gameRule);
        }
        boolean canceled = EventHooks.onBlockPlace(null, snapshot, Direction.UP);
        return decidePlacePolicy(true, fromDispenser, Config.dispenserAllowBlockGriefing(),
                true, ACTOR_NONE, false, false, canceled,
                Config.respectMobGriefing(), false, gameRule);
    }

    private static final java.util.Map<String, Long> LAST_C2S = new java.util.concurrent.ConcurrentHashMap<>();

    /** C2S 处理入口限流：同一玩家同一通道在 minIntervalTicks 内只放行一次 */
    public static boolean allowC2s(ServerPlayer player, String channel, int minIntervalTicks) {
        if (player == null || player.isRemoved()) {
            return false;
        }
        long now = player.level() instanceof ServerLevel sl ? sl.getGameTime() : 0L;
        if (LAST_C2S.size() > 1024) {
            LAST_C2S.clear();
        }
        String key = player.getUUID() + ":" + channel;
        Long prev = LAST_C2S.get(key);
        if (prev != null && now - prev < minIntervalTicks) {
            return false;
        }
        LAST_C2S.put(key, now);
        return true;
    }

    public static boolean canMobGrief(ServerLevel level, Entity mob) {
        if (level == null) {
            return false;
        }
        return !Config.respectMobGriefing() || EventHooks.canEntityGrief(level, mob);
    }

    // ============================================================
    //  攻击者解析与 PVP / 友伤保护
    // ============================================================

    public static Entity resolveAttacker(ServerLevel level, Entity attacker, UUID ownerUuid) {
        Entity cur = attacker;
        for (int depth = 0; depth < 4 && cur != null; depth++) {
            if (cur instanceof Projectile proj) {
                Entity next = proj.getOwner();
                if (next != null && next != cur) {
                    cur = next;
                    continue;
                }
                break;
            }
            if (cur instanceof SummonedBee bee) {
                UUID sid = bee.getSummonerId();
                if (sid != null) {
                    Entity next = resolveByUuid(level, sid);
                    if (next != null) {
                        cur = next;
                        continue;
                    }
                    return null;
                }
                break;
            }
            if (cur instanceof TimePhantomEntity ph) {
                UUID oid = ph.getOwnerId();
                if (oid != null) {
                    Entity next = resolveByUuid(level, oid);
                    if (next != null) {
                        cur = next;
                        continue;
                    }
                    return null;
                }
                break;
            }
            break;
        }
        if (cur == null && ownerUuid != null) {
            return resolveByUuid(level, ownerUuid);
        }
        return cur;
    }

    private static Entity resolveByUuid(ServerLevel level, UUID id) {
        if (level == null || id == null) {
            return null;
        }
        if (level.getServer() != null) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(id);
            if (sp != null) {
                return sp;
            }
        }
        return level.getEntity(id);
    }

    public static boolean canHarmOrAffectLiving(ServerLevel level, Entity attacker, LivingEntity victim,
                                                boolean fromDispenser) {
        return canHarmOrAffectLiving(level, attacker, null, victim, fromDispenser);
    }

    public static boolean canHarmOrAffectLiving(ServerLevel level, Entity attacker, UUID ownerUuid,
                                                LivingEntity victim, boolean fromDispenser) {
        if (level == null || victim == null) {
            return false;
        }
        if (!(victim instanceof ServerPlayer vp)) {
            return true;
        }
        Entity resolved = resolveAttacker(level, attacker, ownerUuid);
        if (attacker != null && attacker != victim && victim instanceof ServerPlayer
                && attacker.isAlliedTo(victim)) {
            return false;
        }
        boolean victimRestricted = vp.isCreative() || vp.isSpectator();
        boolean attackerIsPlayer = resolved instanceof ServerPlayer;
        boolean attackerIsVictim = resolved == vp
                || (resolved == null && ownerUuid != null && ownerUuid.equals(vp.getUUID()));
        boolean pvpAllowed = level.isPvpAllowed();
        boolean canHarm = true;
        if (resolved instanceof ServerPlayer ap && ap != vp) {
            canHarm = ap.canHarmPlayer(vp);
        }
        boolean resolvedNull = resolved == null;
        boolean hasKnownOwnerUuid = ownerUuid != null;
        return decidePvpPolicy(victimRestricted, fromDispenser, Config.dispenserAllowPvp(),
                Config.respectPvpProtection(), attackerIsPlayer, attackerIsVictim,
                pvpAllowed, canHarm, resolvedNull, hasKnownOwnerUuid);
    }
}
