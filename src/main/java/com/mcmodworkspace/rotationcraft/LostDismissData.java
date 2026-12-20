package com.mcmodworkspace.rotationcraft;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * 世界级全局开关：逆流迷失时是否踢出玩家（/rotation_craft dismissed）。
 * 存放在主世界 SavedData 中，对整张存档所有维度生效、重启后保留；新世界默认 true。
 */
public class LostDismissData extends SavedData {

    public static final Codec<LostDismissData> CODEC = Codec.BOOL
            .xmap(LostDismissData::new, LostDismissData::isEnabled);

    public static final SavedDataType<LostDismissData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "lost_dismiss"),
            LostDismissData::new,
            CODEC);

    private boolean lostDismissEnabled = true;

    public LostDismissData() {
    }

    private LostDismissData(boolean enabled) {
        this.lostDismissEnabled = enabled;
    }

    public boolean isEnabled() {
        return lostDismissEnabled;
    }

    public void setEnabled(boolean enabled) {
        if (this.lostDismissEnabled != enabled) {
            this.lostDismissEnabled = enabled;
            this.setDirty();
        }
    }

    /** 取该世界（主世界数据存储）的全局开关数据 */
    public static LostDismissData get(ServerLevel level) {
        ServerLevel overworld = level.getServer() != null ? level.getServer().overworld() : level;
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    public static boolean isEnabled(ServerLevel level) {
        return get(level).isEnabled();
    }

    public static void setEnabled(ServerLevel level, boolean enabled) {
        get(level).setEnabled(enabled);
    }
}
