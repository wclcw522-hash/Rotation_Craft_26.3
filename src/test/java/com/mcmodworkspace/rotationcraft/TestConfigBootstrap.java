package com.mcmodworkspace.rotationcraft;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.lang.reflect.Field;

/**
 * <b>让 {@link Config} 在纯单测里也能读出默认值</b>（作者 2026-12-20）。
 *
 * <h2>为什么不能照常规路子来</h2>
 * <ul>
 *   <li>常规做法 {@code SPEC.acceptConfig(ILoadedConfig)} 走不通 ——
 *       {@code IConfigSpec.ILoadedConfig} 是 <b>{@code sealed} 接口</b>，唯一 permit 是
 *       {@code net.neoforged.fml.config.LoadedConfig}（包内可见的 record），
 *       匿名类直接编译不过「匿名类不得扩展密封类」；</li>
 *   <li>而 {@code LoadedConfig} 的构造器需要 {@code ModConfig} 实例 —— 那是一整套 FML 上下文。</li>
 * </ul>
 *
 * <h2>实际做法：直接写 {@code cachedValue}</h2>
 * <p>读 {@code ModConfigSpec$ConfigValue} 的字节码可确认 {@code get()} 的形状：</p>
 * <pre>
 *   public T get()  { cachedValue != null ? cachedValue : getRaw(); }
 *   public T getRaw() { Preconditions.checkState(spec != null, "before config is loaded"); ... }
 * </pre>
 * <p><b>{@code cachedValue} 非空就直接返回，压根不碰 {@code spec}</b> ——
 * 所以把默认值写进 {@code cachedValue} 就够了：不需要 {@code spec}、不需要 {@code acceptConfig}、
 * 不需要任何 MC 上下文。</p>
 *
 * <p>幂等：已经灌过就直接返回。</p>
 */
public final class TestConfigBootstrap {

    private static boolean done = false;

    private TestConfigBootstrap() {
    }

    /** 确保 {@link Config} 的每个配置项都已灌入默认值（幂等） */
    public static synchronized void ensureLoaded() {
        if (done) {
            return;
        }
        int pumped = 0;
        int seen = 0;
        for (Field f : Config.class.getDeclaredFields()) {
            // 按类型名前缀认 —— 比 isAssignableFrom 更能容忍类加载差异
            if (!f.getType().getName().startsWith("net.neoforged.neoforge.common.ModConfigSpec$")) {
                continue;
            }
            seen++;
            try {
                f.setAccessible(true);
                Object value = f.get(null);
                if (value == null) {
                    continue;   // static 块还没跑到这一项
                }
                Object def = ((ModConfigSpec.ConfigValue<?>) value).getDefault();
                writeCached(value, def);
                pumped++;
            } catch (Throwable t) {
                // 单个字段失败不能连累整批，但要看得到
                System.err.println("[TestConfigBootstrap] 注入失败 " + f.getName() + ": " + t);
            }
        }
        done = true;
        System.err.println("[TestConfigBootstrap] 配置项字段 " + seen + " 个，成功注入 " + pumped + " 个");
        if (pumped == 0) {
            throw new IllegalStateException(
                    "TestConfigBootstrap 一个配置项都没能注入（扫到 " + seen + " 个候选字段）");
        }
    }

    /** 沿父类链找到 {@code ConfigValue.cachedValue} 并写入 */
    private static void writeCached(Object configValue, Object defaultValue) throws Exception {
        for (Class<?> c = configValue.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field cached = c.getDeclaredField("cachedValue");
                cached.setAccessible(true);
                cached.set(configValue, defaultValue);
                return;
            } catch (NoSuchFieldException ignored) {
                // 继续往父类找
            }
        }
        throw new NoSuchFieldException("cachedValue 在 " + configValue.getClass().getName() + " 的父类链上没找到");
    }
}
