package com.mcmodworkspace.rotationcraft;

import com.mcmodworkspace.rotationcraft.entity.BallPhysicsCore;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 【唤魔】—— 命中概率窃取 1 条随机附魔，并把球本身转化为「附魔书态」掉落物。
 * 附魔书态不再被视为球（不可投掷/弩弹药/球堆/切石机/流星锤合成），可在铁砧按原版规则使用。
 */
public final class BallEvocation {

    private BallEvocation() {
    }

    /** 附魔书态判定：带【唤魔】的球且 STORED_ENCHANTMENTS 非空 */
    public static boolean isEnchantedBookMode(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        boolean hasEvocation = BallBehavior.rawProfileFor(stack).hasEvocation();
        ItemEnchantments stored = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        return isEnchantedBookMode(hasEvocation, !stored.isEmpty());
    }

    /** 纯逻辑：【唤魔】对多重射击子球同样放行，虚影回放仍拦截 */
    public static boolean canAttemptEvocation(boolean hasEvocation, boolean multishotSide, boolean phantomReplay) {
        return hasEvocation && !phantomReplay;
    }

    /** 纯逻辑：附魔书态判定 */
    public static boolean isEnchantedBookMode(boolean hasEvocation, boolean hasStoredEnchantments) {
        return hasEvocation && hasStoredEnchantments;
    }

    /** 附魔书态显示：列出已储存附魔 + 使用提示 */
    public static void appendBookTooltip(ItemStack stack, Consumer<Component> tooltip) {
        tooltip.accept(Component.translatable("tooltip.rotation_craft.evocation.book_hint"));
    }

    private record StolenCandidate(EquipmentSlot slot, Holder<Enchantment> enchantment, int level, boolean stored) {
    }

    /** 命中窃取附魔；成功转化并丢弃球后返回 true */
    public static boolean tryStealEnchantment(ServerLevel level, BallPhysicsCore ball, LivingEntity victim) {
        if (level == null || ball == null || victim == null) {
            return false;
        }
        List<StolenCandidate> candidates = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack item = victim.getItemBySlot(slot);
            if (item.isEmpty()) {
                continue;
            }
            ItemEnchantments normal = item.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            for (var entry : normal.entrySet()) {
                candidates.add(new StolenCandidate(slot, entry.getKey(), entry.getIntValue(), false));
            }
            ItemEnchantments stored = item.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
            for (var entry : stored.entrySet()) {
                candidates.add(new StolenCandidate(slot, entry.getKey(), entry.getIntValue(), true));
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        double chance = Config.evocationStealChance();
        if (RotationCraftDebug.isDebugMode()) {
            chance = 1.0D;
        }
        if (level.getRandom().nextDouble() >= chance) {
            return false;
        }
        StolenCandidate pick = candidates.get(level.getRandom().nextInt(candidates.size()));
        ItemStack victimItem = victim.getItemBySlot(pick.slot());
        if (pick.stored()) {
            ItemEnchantments old = victimItem.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
            ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(old);
            mutable.set(pick.enchantment(), 0);
            victimItem.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());
        } else {
            EnchantmentHelper.updateEnchantments(victimItem, mutable -> mutable.set(pick.enchantment(), 0));
        }
        victim.setItemSlot(pick.slot(), victimItem);

        ItemStack stolen = ball.getItem().copyWithCount(1);
        BallItem.applyToughness(stolen, ball.getToughness());
        stolen.remove(DataComponents.ENCHANTMENTS);
        ItemEnchantments.Mutable bookMutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        bookMutable.set(pick.enchantment(), pick.level());
        stolen.set(DataComponents.STORED_ENCHANTMENTS, bookMutable.toImmutable());
        stolen.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);

        ItemEntity drop = new ItemEntity(level, ball.getX(), ball.getY(), ball.getZ(), stolen);
        drop.setPickUpDelay(10);
        level.addFreshEntity(drop);
        level.sendParticles(ParticleTypes.ENCHANT, ball.getX(), ball.getY(), ball.getZ(),
                32, 0.4D, 0.5D, 0.4D, 0.3D);
        level.playSound(null, ball.getX(), ball.getY(), ball.getZ(),
                SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.NEUTRAL, 1.0F, 1.2F);
        ball.discard();
        return true;
    }

    /** 附魔书态球 / 原版附魔书 */
    public static boolean isBookLike(ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK) || isEnchantedBookMode(stack);
    }

    /** 铁砧合并结果（applied = 成功合并的条数） */
    public record BookMerge(ItemStack result, int applied) {
        public static final BookMerge EMPTY = new BookMerge(ItemStack.EMPTY, 0);
    }

    /** 按原版附魔书规则合并：严格校验 canEnchant / 互斥 / 同级且未满级 +1 */
    public static BookMerge mergeEnchantedBook(ItemStack left, ItemStack rightBook) {
        if (left.isEmpty() || !isEnchantedBookMode(rightBook)) {
            return BookMerge.EMPTY;
        }
        ItemEnchantments rightEnch = rightBook.getOrDefault(
                DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (rightEnch.isEmpty()) {
            return BookMerge.EMPTY;
        }
        boolean leftBook = isBookLike(left);
        var compType = leftBook ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS;
        ItemEnchantments leftEnch = left.getOrDefault(compType, ItemEnchantments.EMPTY);
        ItemEnchantments.Mutable result = new ItemEnchantments.Mutable(leftEnch);
        int applied = 0;
        for (var entry : rightEnch.entrySet()) {
            Holder<Enchantment> ench = entry.getKey();
            int rightLevel = entry.getIntValue();
            Enchantment enchValue = ench.value();
            if (!leftBook && !enchValue.canEnchant(left)) {
                continue;
            }
            boolean compatible = true;
            for (Holder<Enchantment> existing : result.keySet()) {
                if (!existing.equals(ench) && !Enchantment.areCompatible(existing, ench)) {
                    compatible = false;
                    break;
                }
            }
            if (!compatible) {
                continue;
            }
            int cur = result.getLevel(ench);
            int max = enchValue.getMaxLevel();
            int next;
            if (cur <= 0) {
                next = Math.min(max, rightLevel);
            } else if (cur == rightLevel && cur < max) {
                next = Math.min(max, cur + 1);
            } else {
                next = Math.min(max, Math.max(cur, rightLevel));
            }
            result.set(ench, next);
            applied++;
        }
        if (applied == 0) {
            return BookMerge.EMPTY;
        }
        ItemStack out = left.copy();
        out.set(compType, result.toImmutable());
        out.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return new BookMerge(out, applied);
    }
}
