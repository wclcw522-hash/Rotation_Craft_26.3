package com.mcmodworkspace.rotationcraft.client;

import com.mcmodworkspace.rotationcraft.BallFragments;
import com.mcmodworkspace.rotationcraft.FlailItem;
import com.mcmodworkspace.rotationcraft.ModAdvancements;
import com.mcmodworkspace.rotationcraft.RotationCraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 成就弹窗「动态图标轮播」生成器（纯客户端）。
 *
 * <p>目前服务两个成就，都是每 0.2 秒（200ms）换一帧、共 25 帧：</p>
 * <ul>
 *   <li><b>【排列组合】</b>（{@code combo_ball}）—— 随机组合球，见 {@link #generateRandomFrames()}；</li>
 *   <li><b>【远程还是近战？】</b>（{@code flail_craft}，作者 2026-12-05 新增）——
 *       随机材质的流星锤，见 {@link #generateRandomFlailFrames()}。
 *       静态图标用的是「带内嵌铁球的流星锤」，但弹窗里换成每帧都不同的随机材质，
 *       不然这个成就永远只显示同一把。</li>
 * </ul>
 */
public final class ComboAdvancementIcon {

    public static final Identifier COMBO_ADVANCEMENT_ID =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, ModAdvancements.COMBO_BALL);

    /** 【远程还是近战？】的成就 id —— 弹窗也要轮播，换的是流星锤材质。 */
    public static final Identifier FLAIL_ADVANCEMENT_ID =
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, ModAdvancements.FLAIL_CRAFT);

    public static final long FRAME_INTERVAL_MS = 200L;
    public static final int FRAME_COUNT = 25;

    private static final int MAX_DEDUP_ATTEMPTS = 8;

    private ComboAdvancementIcon() {
    }

    /**
     * 判断给定成就 ID 是否为【排列组合】成就。
     */
    public static boolean isComboAdvancement(Identifier id) {
        return COMBO_ADVANCEMENT_ID.equals(id);
    }

    /** 判断给定成就 ID 是否为【远程还是近战？】成就（作者 2026-12-05）。 */
    public static boolean isFlailAdvancement(Identifier id) {
        return FLAIL_ADVANCEMENT_ID.equals(id);
    }

    /** 这个成就是否需要弹窗轮播（Mixin 只认这一个入口，避免两处各写一遍）。 */
    public static boolean isRotatingAdvancement(Identifier id) {
        return isComboAdvancement(id) || isFlailAdvancement(id);
    }

    /**
     * 按成就 id 生成对应的一轮轮播帧。
     *
     * @return 空列表表示这个成就没有轮播效果
     */
    public static List<ItemStack> generateFramesFor(Identifier id) {
        if (isComboAdvancement(id)) {
            return generateRandomFrames();
        }
        if (isFlailAdvancement(id)) {
            return generateRandomFlailFrames();
        }
        return List.of();
    }

    /**
     * 随机生成一轮用于成就弹窗轮播的<b>流星锤</b>列表（作者 2026-12-05 指定）。
     *
     * <p>素材混着取：一部分是 {@link BallFragments#sources()} 里的单材质球，
     * 一部分是随机拼出来的组合球 —— 后者做成的流星锤本来就存在（配方吃任意实心/空心球），
     * 弹窗里露脸很正常。</p>
     *
     * <p>{@link FlailItem#of(ItemStack)} 内部会过滤掉做不成流星锤的球
     * （末影珍珠、史莱姆），返回空栈的一律跳过。</p>
     */
    public static List<ItemStack> generateRandomFlailFrames() {
        int sourceCount = BallFragments.sources().size();
        if (sourceCount == 0) {
            return List.of();
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<ItemStack> frames = new ArrayList<>(FRAME_COUNT);
        ItemStack previous = ItemStack.EMPTY;

        for (int i = 0; i < FRAME_COUNT; i++) {
            ItemStack flail = buildRandomFlail(sourceCount, random, previous);
            if (!flail.isEmpty() && !ItemStack.matches(flail, previous)) {
                frames.add(flail);
                previous = flail;
            }
        }
        return List.copyOf(frames);
    }

    /** 随机造一把流星锤；相邻两帧尽量不同（最多重试 {@link #MAX_DEDUP_ATTEMPTS} 次）。 */
    private static ItemStack buildRandomFlail(int sourceCount, ThreadLocalRandom random,
                                              ItemStack previous) {
        for (int attempt = 0; attempt < MAX_DEDUP_ATTEMPTS; attempt++) {
            ItemStack ball = randomBallOrCombo(sourceCount, random);
            if (ball.isEmpty()) {
                continue;
            }
            ItemStack flail = FlailItem.of(ball);
            if (flail.isEmpty()) {
                continue;   // 这颗球做不成流星锤（末影珍珠 / 史莱姆）
            }
            if (previous.isEmpty() || !ItemStack.matches(flail, previous)) {
                return flail;
            }
        }
        return ItemStack.EMPTY;
    }

    /** 一半概率取单材质球，一半概率取随机组合球。 */
    private static ItemStack randomBallOrCombo(int sourceCount, ThreadLocalRandom random) {
        if (sourceCount >= 2 && random.nextBoolean()) {
            int pieceCount = (sourceCount >= 4 && random.nextInt(3) != 0) ? 4 : 2;
            ItemStack combo = BallFragments.makeComboBall(
                    sampleDistinct(sourceCount, pieceCount, random));
            if (!combo.isEmpty()) {
                return combo;
            }
        }
        List<Item> sources = BallFragments.sources();
        Item item = sources.get(random.nextInt(sources.size()));
        return new ItemStack(item);
    }

    /**
     * 随机生成一轮用于成就弹窗轮播的组合球 {@link ItemStack} 列表。
     */
    public static List<ItemStack> generateRandomFrames() {
        int sourceCount = BallFragments.sources().size();
        if (sourceCount < 2) {
            return List.of();
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        List<ItemStack> frames = new ArrayList<>(FRAME_COUNT);
        List<Integer> previousIndexes = null;

        for (int i = 0; i < FRAME_COUNT; i++) {
            List<Integer> picked = pickDistinctIndexes(sourceCount, random, previousIndexes);
            ItemStack stack = BallFragments.makeComboBall(picked);
            if (!stack.isEmpty()) {
                frames.add(stack);
                previousIndexes = picked;
            }
        }
        return List.copyOf(frames);
    }

    /**
     * 按弹出后经过的毫秒数获取当前应展示的组合球帧（每 200ms 切换一次）。
     */
    public static ItemStack frameAt(List<ItemStack> frames, long elapsedMs) {
        if (frames == null || frames.isEmpty()) {
            return ItemStack.EMPTY;
        }
        long safeMs = Math.max(0L, elapsedMs);
        int index = (int) ((safeMs / FRAME_INTERVAL_MS) % frames.size());
        return frames.get(index);
    }

    private static List<Integer> pickDistinctIndexes(int sourceCount, ThreadLocalRandom random,
                                                     List<Integer> previousIndexes) {
        for (int attempt = 0; attempt < MAX_DEDUP_ATTEMPTS; attempt++) {
            int pieceCount = (sourceCount >= 4 && random.nextInt(3) != 0) ? 4 : 2;
            List<Integer> picked = sampleDistinct(sourceCount, pieceCount, random);
            if (!picked.equals(previousIndexes)) {
                return picked;
            }
        }
        int fallbackPieceCount = (sourceCount >= 4 && random.nextInt(3) != 0) ? 4 : 2;
        return sampleDistinct(sourceCount, fallbackPieceCount, random);
    }

    private static List<Integer> sampleDistinct(int sourceCount, int count, ThreadLocalRandom random) {
        List<Integer> pool = new ArrayList<>(sourceCount);
        for (int i = 0; i < sourceCount; i++) {
            pool.add(i);
        }
        List<Integer> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int remaining = sourceCount - i;
            int swapIndex = i + random.nextInt(remaining);
            int chosen = pool.get(swapIndex);
            pool.set(swapIndex, pool.get(i));
            result.add(chosen);
        }
        return List.copyOf(result);
    }
}
