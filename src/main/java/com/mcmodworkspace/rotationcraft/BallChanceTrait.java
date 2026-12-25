package com.mcmodworkspace.rotationcraft;

/**
 * <b>概率型词条的声明式注册表</b>（作者 2026-12-06 指定的可扩展架构）。
 *
 * <h2>它解决什么</h2>
 * <p>原来「这条词条的概率是多少」这件事散在 {@code BallPhysicsCore} 里：
 * 一个 32 位位掩码 + 一个巨大的 {@code switch} + 组合类词条各自裸随机。
 * 加一条新词条要改好几处，还容易漏。</p>
 *
 * <p>现在每条概率词条<b>在这里声明一行</b>，概率解析与保底自动生效。</p>
 *
 * <h2>两种标准模式</h2>
 * <ul>
 *   <li>{@link Mode#FRACTION_BY_PART} —— <b>份数均分</b>类（善良 / 电击 / 变形 / 导电 / 照明 /
 *       透镜 / 魔法 / 金光闪闪 / 点金 / 脉冲 / 磁吸 / 磁性 / 移形换位 / 敛财 / 封印 / 尖刺 /
 *       尖啸 / 穿甲 / 潮涌）。完整球 1.0、半球 0.5、四分之一 0.25；
 *       组合球按携带份累加、封顶 1.0。</li>
 *   <li>{@link Mode#PROFILE_CHANCE} —— <b>直接读 {@code BallProfile} 概率字段</b>类
 *       （【粘附】的 {@code stickChance}、【滋养】的 {@code nurture}）。
 *       这类通常 {@code comboOnly = true}：完整球上带了也不算激活，返回 0 不掷骰、不污染保底。</li>
 * </ul>
 *
 * <h2>加新词条怎么做</h2>
 * <p>在下面加一行枚举项即可 —— 概率解析与伪随机保底都自动获得，
 * <b>不需要再改保底核心逻辑</b>。</p>
 *
 * @param id        唯一 key（保底记账用；一旦上线就别改名，否则计数会重来）
 * @param mode      概率怎么解析
 * @param traitBit  {@link Mode#FRACTION_BY_PART} 对应的 {@code TRAIT_*} 位；另一种模式填 0
 * @param comboOnly 是否只在组合球上激活（{@link Mode#PROFILE_CHANCE} 用）
 */
public record BallChanceTrait(String id, Mode mode, int traitBit, boolean comboOnly) {

    /** 概率怎么解析 */
    public enum Mode {
        /** 份数均分：完整 1.0 / 半球 0.5 / 四分之一 0.25，组合球按携带份累加封顶 1.0 */
        FRACTION_BY_PART,
        /** 直接读 {@code BallProfile} 里的概率字段（组合类词条走这条） */
        PROFILE_CHANCE
    }

    // ===== 「份数均分」类 —— 与 BallPhysicsCore.TRAIT_* 一一对应 =====
    //
    // ⚠️ 这里的 traitBit 必须与 BallPhysicsCore 里的常量**完全一致**，
    //    因为掷完的结果仍写回 FIRED_TRAITS 位掩码（traitFired(int) 靠它）。

    public static final BallChanceTrait KINDNESS = new BallChanceTrait("kindness", Mode.FRACTION_BY_PART, 1 << 0, false);
    public static final BallChanceTrait MORPH = new BallChanceTrait("morph", Mode.FRACTION_BY_PART, 1 << 2, false);
    public static final BallChanceTrait CONDUCTION = new BallChanceTrait("conduction", Mode.FRACTION_BY_PART, 1 << 3, false);
    public static final BallChanceTrait ILLUMINATE = new BallChanceTrait("illuminate", Mode.FRACTION_BY_PART, 1 << 4, false);
    public static final BallChanceTrait LENS = new BallChanceTrait("lens", Mode.FRACTION_BY_PART, 1 << 5, false);
    public static final BallChanceTrait MAGIC = new BallChanceTrait("magic", Mode.FRACTION_BY_PART, 1 << 6, false);
    public static final BallChanceTrait MAGIC_RECOVER = new BallChanceTrait("magic_recover", Mode.FRACTION_BY_PART, 1 << 7, false);
    public static final BallChanceTrait MAGIC_JACKPOT = new BallChanceTrait("magic_jackpot", Mode.FRACTION_BY_PART, 1 << 8, false);
    public static final BallChanceTrait GOLD_SHINY = new BallChanceTrait("gold_shiny", Mode.FRACTION_BY_PART, 1 << 9, false);
    public static final BallChanceTrait TRANSMUTE = new BallChanceTrait("transmute", Mode.FRACTION_BY_PART, 1 << 10, false);
    public static final BallChanceTrait PULSE = new BallChanceTrait("pulse", Mode.FRACTION_BY_PART, 1 << 11, false);
    public static final BallChanceTrait MAGNET = new BallChanceTrait("magnet", Mode.FRACTION_BY_PART, 1 << 12, false);
    public static final BallChanceTrait MAGNETIC = new BallChanceTrait("magnetic", Mode.FRACTION_BY_PART, 1 << 13, false);
    public static final BallChanceTrait TRANSPOSE = new BallChanceTrait("transpose", Mode.FRACTION_BY_PART, 1 << 14, false);
    public static final BallChanceTrait MONEY = new BallChanceTrait("money", Mode.FRACTION_BY_PART, 1 << 15, false);
    public static final BallChanceTrait SEAL = new BallChanceTrait("seal", Mode.FRACTION_BY_PART, 1 << 16, false);
    public static final BallChanceTrait SPIKE = new BallChanceTrait("spike", Mode.FRACTION_BY_PART, 1 << 17, false);
    public static final BallChanceTrait SHRIEK = new BallChanceTrait("shriek", Mode.FRACTION_BY_PART, 1 << 18, false);
    public static final BallChanceTrait PIERCE = new BallChanceTrait("pierce", Mode.FRACTION_BY_PART, 1 << 19, false);
    public static final BallChanceTrait TIDAL = new BallChanceTrait("tidal", Mode.FRACTION_BY_PART, 1 << 20, false);
    public static final BallChanceTrait LOOSE = new BallChanceTrait("loose", Mode.FRACTION_BY_PART, 1 << 21, false);
      public static final BallChanceTrait EVOCATION = new BallChanceTrait("evocation", Mode.FRACTION_BY_PART, 1 << 23, false);
    public static final BallChanceTrait DANDRUFF = new BallChanceTrait("dandruff", Mode.FRACTION_BY_PART, 1 << 24, false);
    public static final BallChanceTrait FLUORESCENCE = new BallChanceTrait("fluorescence", Mode.FRACTION_BY_PART, 1 << 25, false);

    // ===== 「读 profile 概率字段」类 —— 组合类词条 =====
    //
    // ⚠️ 两者都是 comboOnly：完整球上带着但不生效，返回 0 → 不掷骰、不污染保底计数。

    /** 【粘附】—— 读 {@code profile.stickChance()}，只在组合球上激活 */
    public static final BallChanceTrait STICK = new BallChanceTrait("stick", Mode.PROFILE_CHANCE, 0, true);
    /** 【滋养】—— 读 {@code profile.nurture()}，只在组合球上激活 */
    public static final BallChanceTrait NURTURE = new BallChanceTrait("nurture", Mode.PROFILE_CHANCE, 0, true);

    /** 全部「每趟投掷时掷定一次」的词条（`BallPhysicsCore.rollTraitsOnce()` 遍历这份） */
    public static final java.util.List<BallChanceTrait> PER_THROW = java.util.List.of(
            KINDNESS, MORPH, CONDUCTION, ILLUMINATE, LENS, MAGIC, MAGIC_RECOVER,
            MAGIC_JACKPOT, GOLD_SHINY, TRANSMUTE, PULSE, MAGNET, MAGNETIC, TRANSPOSE,
            MONEY, SEAL, SPIKE, SHRIEK, PIERCE, TIDAL, LOOSE, EVOCATION, DANDRUFF, FLUORESCENCE,
            // 【粘附】正式纳入统一体系（作者 2026-12-06）：享受同一套伪随机保底。
            // ⚠️ 【滋养】不在这一份里 —— 它是在**回收**时按需掷，不是投掷时掷定。
            STICK);
}
