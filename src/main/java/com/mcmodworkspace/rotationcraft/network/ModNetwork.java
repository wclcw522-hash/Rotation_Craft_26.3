package com.mcmodworkspace.rotationcraft.network;

import com.mcmodworkspace.rotationcraft.RotationCraft;
import com.mcmodworkspace.rotationcraft.network.BasaltSmokeSprayPayload;
import com.mcmodworkspace.rotationcraft.network.BasaltSmokePushPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * 网络包注册。
 *
 * <p>目前三个，全是「客户端 → 服务端」的请求：</p>
 * <ul>
 *   <li>{@link OpenPouchPayload} —— 按 G 键请求打开饰品栏里的收纳袋</li>
 *   <li>{@link SelectAmmoPayload} —— 径向菜单里选中某种弹药</li>
 *   <li>{@link TidyBallsPayload} —— 一键整理（背包界面那个小按钮）</li>
 * </ul>
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class ModNetwork {

    private ModNetwork() {
    }

    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        // G 键：请求打开饰品栏里的收纳袋
        registrar.playToServer(
                OpenPouchPayload.TYPE,
                OpenPouchPayload.STREAM_CODEC,
                OpenPouchPayload::handle);

        // 径向菜单：选中某种弹药
        registrar.playToServer(
                SelectAmmoPayload.TYPE,
                SelectAmmoPayload.STREAM_CODEC,
                SelectAmmoPayload::handle);

        // 一键整理：背包界面那个小按钮（作者 2026-10-15 要求）
        registrar.playToServer(
                TidyBallsPayload.TYPE,
                TidyBallsPayload.STREAM_CODEC,
                TidyBallsPayload::handle);

        // 收纳袋界面：切换「拾取入袋」开关
        registrar.playToServer(
                TogglePouchPickupPayload.TYPE,
                TogglePouchPickupPayload.STREAM_CODEC,
                TogglePouchPickupPayload::handle);

        registrar.playToClient(
                SyncInvertStatePayload.TYPE,
                SyncInvertStatePayload.STREAM_CODEC,
                SyncInvertStatePayload::handle);
        registrar.playToClient(
                RecallInvertPayload.TYPE,
                RecallInvertPayload.STREAM_CODEC,
                RecallInvertPayload::handle);
        registrar.playToClient(
                BasaltSmokeSprayPayload.TYPE,
                BasaltSmokeSprayPayload.STREAM_CODEC,
                BasaltSmokeSprayPayload::handle);
        registrar.playToClient(
                BasaltSmokePushPayload.TYPE,
                BasaltSmokePushPayload.STREAM_CODEC,
                BasaltSmokePushPayload::handle);
    }
}
