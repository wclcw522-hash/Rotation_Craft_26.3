package com.mcmodworkspace.rotationcraft;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 「球堆」里装着的东西 —— 一批<b>同种</b>的球（作者 2026-12-18 换芯）。
 *
 * <h2>内核：1 份模板球 + 升序 {@code int[]} 耐久数组</h2>
 * <p>旧实现是 {@code record(ItemStack icon, List<ItemStack> balls)} —— 每颗球都存一份完整的
 * {@code ItemStack}，64 颗球堆就是 64 份对象，物品栏每帧画耐久条、漏斗每刻合并都要反复展开。
 * 新内核只保存：</p>
 * <ul>
 *   <li>{@link #template} —— 单颗代表球（{@code count == 1}，已剥离耐久 / PIGLIN_IGNORED / 无形标记，
 *       保留物品 ID、组合球 COMBO_SLOTS、附魔、自定义名字等所有非耐久组件）；</li>
 *   <li>{@link #toughness} —— <b>严格升序</b>的每颗球剩余耐久数组（{@code length ≤ 64}，不引入任何
 *       {@code ItemStack} 对象）。</li>
 * </ul>
 *
 * <h2>数据零丢失约定</h2>
 * <ul>
 *   <li>{@link #matches(ItemStack)} 用「档位一致 + 模板组件完全一致（isSameItemSameComponents）」，
 *       天然覆盖普通球 / 组合球 / 改名 / 附魔；</li>
 *   <li>模板只剥「每颗球各自不同」的那几个组件（TOUGHNESS_LEFT、PIGLIN_IGNORED、intangible），
 *       其它组件原样保留在模板里，{@link #materialize(int)} 时再写回精确耐久；</li>
 *   <li>老存档 {@code { icon, balls }} 由 {@link #LEGACY_CODEC} 无感读入并转为新格式写出。</li>
 * </ul>
 */
public final class BallClusterContents {

    /** 一个球堆最多装多少颗 —— 与 {@code ModItems.BALL_STACK_SIZE} 一致 */
    public static final int MAX_BALLS = 64;

    /** 空数组共享常量 */
    private static final int[] EMPTY_INTS = new int[0];

    /** 单颗代表球（count == 1；空堆为 {@link ItemStack#EMPTY}） */
    private final ItemStack template;

    /** 严格升序的每颗球剩余耐久（长度 0..MAX_BALLS） */
    private final int[] toughness;

    /** 空壳（内部没有任何球）。不带 {@code BALL_CLUSTER} 组件 = 这个 */
    public static final BallClusterContents EMPTY = new BallClusterContents(ItemStack.EMPTY, EMPTY_INTS);

    private BallClusterContents(ItemStack template, int[] toughness) {
        this.template = template == null ? ItemStack.EMPTY : template;
        this.toughness = (toughness == null || toughness.length == 0) ? EMPTY_INTS : toughness;
    }

    // ============================================================
    //  纯静态 int[] 工具（零 MC 运行时依赖，供 JUnit 直接验证）
    // ============================================================

    /** 将 min(repeatCount, maxLen - existing.length) 个 value 插入已升序数组，返回新的升序数组 */
    public static int[] insertSorted(int[] existing, int value, int repeatCount, int maxLen) {
        int[] src = existing == null ? EMPTY_INTS : existing;
        int room = Math.max(0, Math.max(0, maxLen) - src.length);
        int add = Math.min(Math.max(0, repeatCount), room);
        if (add <= 0) {
            return src;
        }
        int[] out = new int[src.length + add];
        int pos = 0;
        int inserted = 0;
        boolean insertedAll = false;
        for (int v : src) {
            if (!insertedAll && v > value) {
                while (inserted < add) {
                    out[pos++] = value;
                    inserted++;
                }
                insertedAll = true;
            }
            out[pos++] = v;
        }
        while (inserted < add) {
            out[pos++] = value;
            inserted++;
        }
        return out;
    }

    /** 将 b[bFrom .. bFrom + bCount) 与 a 有序归并为新的升序数组（不超过 maxLen） */
    public static int[] mergeSorted(int[] a, int[] b, int bFrom, int bCount, int maxLen) {
        int[] aa = a == null ? EMPTY_INTS : a;
        int[] bb = b == null ? EMPTY_INTS : b;
        int from = Math.max(0, Math.min(bFrom, bb.length));
        int count = Math.max(0, Math.min(bCount, bb.length - from));
        int total = Math.min(Math.max(0, maxLen), aa.length + count);
        if (total <= 0) {
            return EMPTY_INTS;
        }
        int[] out = new int[total];
        int i = 0;
        int j = from;
        int bEnd = from + count;
        int k = 0;
        while (k < total) {
            if (i < aa.length && (j >= bEnd || aa[i] <= bb[j])) {
                out[k++] = aa[i++];
            } else if (j < bEnd) {
                out[k++] = bb[j++];
            } else {
                break;
            }
        }
        return k == total ? out : Arrays.copyOf(out, k);
    }

    /** 切掉前 min(n, sorted.length) 个元素，返回新数组 */
    public static int[] dropLeading(int[] sorted, int n) {
        int[] src = sorted == null ? EMPTY_INTS : sorted;
        int take = Math.min(Math.max(0, n), src.length);
        if (take >= src.length) {
            return EMPTY_INTS;
        }
        if (take <= 0) {
            return Arrays.copyOf(src, src.length);
        }
        return Arrays.copyOfRange(src, take, src.length);
    }

    /** 切出 [from, from + count) 返回新数组（越界自动夹取） */
    public static int[] sliceArray(int[] sorted, int from, int count) {
        int[] src = sorted == null ? EMPTY_INTS : sorted;
        if (src.length == 0 || count <= 0) {
            return EMPTY_INTS;
        }
        int start = Math.max(0, Math.min(from, src.length));
        int len = Math.max(0, Math.min(count, src.length - start));
        if (len == 0) {
            return EMPTY_INTS;
        }
        return Arrays.copyOfRange(src, start, start + len);
    }

    /** 从下标 0 起与 sorted[0] 相同的连续元素个数（空数组返回 0） */
    public static int leadingGroupSize(int[] sorted) {
        if (sorted == null || sorted.length == 0) {
            return 0;
        }
        int first = sorted[0];
        int n = 1;
        while (n < sorted.length && sorted[n] == first) {
            n++;
        }
        return n;
    }

    // ============================================================
    //  模板规范化与还原
    // ============================================================

    /** 模板规范化：单颗、剥掉「每颗球各自不同」的耐久 / 猪灵忽视 / 无形标记，保留其他一切组件 */
    private static ItemStack normalizeTemplate(ItemStack ball) {
        if (ball == null || ball.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack tpl = ball.copyWithCount(1);
        tpl.remove(ModComponents.TOUGHNESS_LEFT.get());
        BallItem.stripIntangible(tpl);
        tpl.remove(ModComponents.PIGLIN_IGNORED.get());
        return tpl;
    }

    /** 从模板还原一颗单球并写回精确剩余耐久 */
    private ItemStack materialize(int remainingToughness) {
        ItemStack copy = this.template.copyWithCount(1);
        BallItem.applyToughness(copy, remainingToughness);
        return copy;
    }

    // ============================================================
    //  编解码
    // ============================================================

    private static List<Integer> toList(int[] arr) {
        List<Integer> out = new ArrayList<>(arr.length);
        for (int v : arr) {
            out.add(v);
        }
        return out;
    }

    private static BallClusterContents fromNew(ItemStack template, List<Integer> list) {
        if (template == null || template.isEmpty() || list == null || list.isEmpty()) {
            return EMPTY;
        }
        int n = Math.min(list.size(), MAX_BALLS);
        int[] arr = new int[n];
        for (int i = 0; i < n; i++) {
            Integer v = list.get(i);
            arr[i] = v == null ? 0 : v;
        }
        Arrays.sort(arr);
        return new BallClusterContents(normalizeTemplate(template), arr);
    }

    private static BallClusterContents fromLegacy(ItemStack icon, List<ItemStack> balls) {
        if (balls == null || balls.isEmpty()) {
            return EMPTY;
        }
        int[] tmp = new int[MAX_BALLS];
        int n = 0;
        ItemStack template = ItemStack.EMPTY;
        for (ItemStack b : balls) {
            if (b == null || b.isEmpty()) {
                continue;
            }
            if (template.isEmpty()) {
                template = normalizeTemplate(b);
            }
            int t = toughnessLeft(b);
            int cnt = Math.max(1, b.getCount());
            for (int k = 0; k < cnt && n < MAX_BALLS; k++) {
                tmp[n++] = t;
            }
            if (n >= MAX_BALLS) {
                break;
            }
        }
        if (n == 0 || template.isEmpty()) {
            return EMPTY;
        }
        int[] arr = Arrays.copyOf(tmp, n);
        Arrays.sort(arr);
        return new BallClusterContents(template, arr);
    }

    private static final Codec<BallClusterContents> NEW_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("template").forGetter(BallClusterContents::icon),
            Codec.INT.listOf().fieldOf("toughness").forGetter(c -> toList(c.toughness))
    ).apply(instance, BallClusterContents::fromNew));

    private static final Codec<BallClusterContents> LEGACY_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("icon").forGetter(BallClusterContents::icon),
            ItemStack.CODEC.listOf().fieldOf("balls").forGetter(BallClusterContents::balls)
    ).apply(instance, BallClusterContents::fromLegacy));

    /**
     * 磁盘编解码：读盘兼容新旧两种格式（新 = template + toughness；旧 = icon + balls），
     * 写盘一律写新格式。
     */
    public static final Codec<BallClusterContents> CODEC = Codec.either(NEW_CODEC, LEGACY_CODEC)
            .xmap(either -> either.map(t -> t, t -> t), Either::left);

    /** 网络同步：必须用 OPTIONAL_STREAM_CODEC 防止空 ItemStack 编码炸包；列表同样保证升序 / 上限 64 */
    public static final StreamCodec<RegistryFriendlyByteBuf, BallClusterContents> STREAM_CODEC =
            StreamCodec.composite(
                    ItemStack.OPTIONAL_STREAM_CODEC,
                    BallClusterContents::icon,
                    ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()),
                    c -> toList(c.toughness),
                    BallClusterContents::fromNew);

    // ============================================================
    //  既有对外方法（全量兼容）
    // ============================================================

    /** 单颗代表球（只读）—— 渲染器零分配直接读取 */
    public ItemStack icon() {
        return this.template;
    }

    /** 这一堆里有多少颗 */
    public int size() {
        return this.toughness.length;
    }

    public boolean isEmpty() {
        return this.toughness.length == 0 || this.template.isEmpty();
    }

    /** 这一堆还装得下吗 */
    public boolean hasRoom() {
        return this.toughness.length < MAX_BALLS;
    }

    /** 这一堆是哪一档（空堆返回 PRISTINE；否则用 最高耐久 与 最低那颗 零分体现算） */
    public BallClusterTier tier() {
        if (this.isEmpty()) {
            return BallClusterTier.PRISTINE;
        }
        int max = this.maxToughness();
        if (max <= 0) {
            return BallClusterTier.PRISTINE;
        }
        return BallClusterTier.fromRatio(this.toughness[0] / (double) max);
    }

    /** 这一堆里耐久最低的那颗；空堆返回 {@link ItemStack#EMPTY} */
    public ItemStack lowest() {
        return this.isEmpty() ? ItemStack.EMPTY : this.materialize(this.toughness[0]);
    }

    /** 耐久最低的 n 颗（升序） */
    public List<ItemStack> lowestN(int n) {
        int end = Math.min(Math.max(0, n), this.toughness.length);
        if (end <= 0 || this.isEmpty()) {
            return List.of();
        }
        List<ItemStack> out = new ArrayList<>(end);
        for (int i = 0; i < end; i++) {
            out.add(this.materialize(this.toughness[i]));
        }
        return List.copyOf(out);
    }

    /** 兼容方法：按耐久升序逐个还原成单颗球（热路径请优先用零分配的整数方法） */
    public List<ItemStack> balls() {
        return lowestN(this.toughness.length);
    }

    /** 这颗球能不能进这一堆（档位一致 + 模板组件完全一致） */
    public boolean matches(ItemStack ball) {
        if (ball == null || ball.isEmpty() || this.isEmpty()) {
            return false;
        }
        if (ball.getMaxStackSize() <= 1
                || BallBehavior.profileFor(ball).hasFlag(BallBehavior.BallProfile.FLAG_INVERT)) {
            return false;
        }
        if (BallClusterTier.of(ball) != this.tier()) {
            return false;
        }
        return ItemStack.isSameItemSameComponents(this.template, normalizeTemplate(ball));
    }

    /** 球堆与球堆直接比对（零临时展开） */
    public boolean matchesCluster(BallClusterContents other) {
        if (other == null || this.isEmpty() || other.isEmpty()) {
            return false;
        }
        return this.tier() == other.tier()
                && ItemStack.isSameItemSameComponents(this.template, other.template);
    }

    /** 「最低耐久的那一组」的大小（从下标 0 起连续与最低那颗耐久完全相同的颗数） */
    public int lowestGroupSize() {
        return leadingGroupSize(this.toughness);
    }

    /** 取走开头 n 颗，返回取完后的新内容 */
    public BallClusterContents withoutFirst(int n) {
        if (this.isEmpty() || n <= 0) {
            return this;
        }
        int[] rest = dropLeading(this.toughness, n);
        if (rest.length == 0) {
            return EMPTY;
        }
        return new BallClusterContents(this.template, rest);
    }

    /** 取走耐久最低的那一颗，返回取出后的新内容 */
    public BallClusterContents withoutLowest() {
        return this.withoutFirst(1);
    }

    /** 塞球（按 count 拆颗）；装不下 / 种类或档位不符时原样返回 this */
    public BallClusterContents withAdded(ItemStack ball) {
        if (ball == null || ball.isEmpty() || this.toughness.length >= MAX_BALLS
                || ball.getMaxStackSize() <= 1
                || BallBehavior.profileFor(ball).hasFlag(BallBehavior.BallProfile.FLAG_INVERT)
                || BallClusterItem.isCluster(ball)
                || BallPouchItem.isPouch(ball)
                || !BallAmmo.isBall(ball)) {
            return this;
        }
        if (!this.isEmpty() && !this.matches(ball)) {
            return this;
        }
        ItemStack tpl = this.isEmpty() ? normalizeTemplate(ball) : this.template;
        int t = toughnessLeft(ball);
        int[] next = insertSorted(this.toughness, t, ball.getCount(), MAX_BALLS);
        if (next.length == this.toughness.length) {
            return this;   // 一个都没装进去
        }
        return new BallClusterContents(tpl, next);
    }

    // ============================================================
    //  新增高性能方法（零 ItemStack 分配）
    // ============================================================

    public int remainingRoom() {
        return Math.max(0, MAX_BALLS - this.toughness.length);
    }

    public int lowestToughness() {
        return this.toughness.length == 0 ? 0 : this.toughness[0];
    }

    public int maxToughness() {
        return this.template.isEmpty() ? 0 : Math.max(0, BallBehavior.profileFor(this.template).toughness());
    }

    /** 把同模板同档位球堆 source 的 [fromIndex, fromIndex + count) 段耐久一次性归并进 this（零 ItemStack 分配） */
    public BallClusterContents withMergedSlice(BallClusterContents source, int fromIndex, int count) {
        if (source == null || count <= 0) {
            return this;
        }
        if (this.isEmpty()) {
            return source.slice(fromIndex, count);
        }
        int[] merged = mergeSorted(this.toughness, source.toughness, fromIndex, count, MAX_BALLS);
        if (merged == this.toughness) {
            return this;
        }
        if (merged.length == this.toughness.length && Arrays.equals(merged, this.toughness)) {
            return this;
        }
        return new BallClusterContents(this.template, merged);
    }

    /** 直接从耐久数组切一段构造新球堆 */
    public BallClusterContents slice(int fromIndex, int count) {
        if (this.isEmpty() || count <= 0) {
            return EMPTY;
        }
        int[] part = sliceArray(this.toughness, fromIndex, count);
        if (part.length == 0) {
            return EMPTY;
        }
        return new BallClusterContents(this.template, part);
    }

    // ============================================================
    //  内部工具
    // ============================================================

    /** 一颗球还剩几次 —— 没带组件时返回上限（代表满耐久） */
    private static int toughnessLeft(ItemStack stack) {
        Integer left = stack.get(ModComponents.TOUGHNESS_LEFT.get());
        if (left != null) {
            return left;
        }
        return Math.max(0, BallBehavior.profileFor(stack).toughness());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BallClusterContents other)) {
            return false;
        }
        return ItemStack.matches(this.template, other.template)
                && Arrays.equals(this.toughness, other.toughness);
    }

    @Override
    public int hashCode() {
        return 31 * ItemStack.hashItemAndComponents(this.template) + Arrays.hashCode(this.toughness);
    }
}