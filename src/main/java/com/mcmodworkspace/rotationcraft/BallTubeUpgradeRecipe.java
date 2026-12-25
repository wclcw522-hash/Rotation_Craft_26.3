package com.mcmodworkspace.rotationcraft;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** 球筒联装升级配方：3×2 包围盒，[球筒 拴绳 球筒] / [空 中心球筒 空]。 */
public class BallTubeUpgradeRecipe extends CustomRecipe {

    public static final MapCodec<BallTubeUpgradeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Item.CODEC.fieldOf("center").forGetter(BallTubeUpgradeRecipe::center),
                    Item.CODEC.fieldOf("side").forGetter(BallTubeUpgradeRecipe::side),
                    Item.CODEC.fieldOf("result").forGetter(BallTubeUpgradeRecipe::result)
            ).apply(instance, BallTubeUpgradeRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, BallTubeUpgradeRecipe> STREAM_CODEC =
            StreamCodec.composite(
                    Item.STREAM_CODEC, BallTubeUpgradeRecipe::center,
                    Item.STREAM_CODEC, BallTubeUpgradeRecipe::side,
                    Item.STREAM_CODEC, BallTubeUpgradeRecipe::result,
                    BallTubeUpgradeRecipe::new);

    public static final RecipeSerializer<BallTubeUpgradeRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private final Holder<Item> center;
    private final Holder<Item> side;
    private final Holder<Item> result;

    public BallTubeUpgradeRecipe(Holder<Item> center, Holder<Item> side, Holder<Item> result) {
        this.center = center;
        this.side = side;
        this.result = result;
    }

    public Holder<Item> center() {
        return this.center;
    }

    public Holder<Item> side() {
        return this.side;
    }

    public Holder<Item> result() {
        return this.result;
    }

    private record Pattern(ItemStack left, ItemStack center, ItemStack right) {
    }

    private Pattern findPattern(CraftingInput input) {
        if (input.ingredientCount() != 4) {
            return null;
        }
        int w = input.width();
        int h = input.height();
        if (w < 3 || h < 2) {
            return null;
        }
        for (int oy = 0; oy <= h - 2; oy++) {
            for (int ox = 0; ox <= w - 3; ox++) {
                Pattern found = checkAt(input, ox, oy, w, h);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private Pattern checkAt(CraftingInput input, int ox, int oy, int w, int h) {
        ItemStack left = ItemStack.EMPTY;
        ItemStack center = ItemStack.EMPTY;
        ItemStack right = ItemStack.EMPTY;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                ItemStack stack = input.getItem(x, y);
                int rx = x - ox;
                int ry = y - oy;
                boolean inGrid = rx >= 0 && rx < 3 && ry >= 0 && ry < 2;
                boolean expectedFilled = inGrid && ((ry == 0 && (rx == 0 || rx == 1 || rx == 2)) || (ry == 1 && rx == 1));
                if (!expectedFilled) {
                    if (!stack.isEmpty()) {
                        return null;
                    }
                    continue;
                }
                if (stack.isEmpty() || stack.getCount() != 1) {
                    return null;
                }
                if (ry == 0 && rx == 0) {
                    left = stack;
                } else if (ry == 0 && rx == 2) {
                    right = stack;
                } else if (ry == 0 && rx == 1) {
                    if (stack.getItem() != Items.LEAD) {
                        return null;
                    }
                } else {
                    center = stack;
                }
            }
        }
        if (left.isEmpty() || center.isEmpty() || right.isEmpty()) {
            return null;
        }
        if (left.getItem() != this.side.value() || right.getItem() != this.side.value()) {
            return null;
        }
        if (center.getItem() != this.center.value()) {
            return null;
        }
        return new Pattern(left, center, right);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return findPattern(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        Pattern pattern = findPattern(input);
        if (pattern == null) {
            return ItemStack.EMPTY;
        }
        ItemStack product = new ItemStack(this.result.value());
        if (product.getItem() instanceof ActiveDefenseBallTubeItem resultTube) {
            int centerBarrels = pattern.center().getItem() instanceof ActiveDefenseBallTubeItem tube ? tube.barrels() : 1;
            int damage = BallTubeLogic.weightedAverageDamage(500, centerBarrels,
                    pattern.center().getDamageValue(),
                    pattern.left().getDamageValue(), pattern.right().getDamageValue());
            product.setDamageValue(damage);
            ActiveDefenseTubeContents merged = ActiveDefenseTubeContents.mergeForUpgrade(
                    ActiveDefenseBallTubeItem.contents(pattern.left()),
                    ActiveDefenseBallTubeItem.contents(pattern.center()),
                    ActiveDefenseBallTubeItem.contents(pattern.right()),
                    resultTube.barrels());
            product.set(ModComponents.ACTIVE_DEFENSE_TUBE_CONTENTS.get(), merged);
            var enchantments = pattern.center().get(DataComponents.ENCHANTMENTS);
            if (enchantments != null) {
                product.set(DataComponents.ENCHANTMENTS, enchantments);
            }
            Integer repairCost = pattern.center().get(DataComponents.REPAIR_COST);
            if (repairCost != null) {
                product.set(DataComponents.REPAIR_COST, repairCost);
            }
            return product;
        }
        int centerBarrels = pattern.center().getItem() instanceof BallTubeItem tube ? tube.barrels() : 1;
        int damage = BallTubeLogic.weightedAverageDamage(800, centerBarrels,
                pattern.center().getDamageValue(),
                pattern.left().getDamageValue(), pattern.right().getDamageValue());
        product.setDamageValue(damage);
        int totalCharge = BallTubeItem.chargeOf(pattern.left())
                + BallTubeItem.chargeOf(pattern.center())
                + BallTubeItem.chargeOf(pattern.right());
        int cap = BallTubeItem.maxChargeOf(product);
        if (cap > 0) {
            product.set(ModComponents.BALL_TUBE_CHARGE.get(), Math.min(totalCharge, cap));
        }
        var enchantments = pattern.center().get(DataComponents.ENCHANTMENTS);
        if (enchantments != null) {
            product.set(DataComponents.ENCHANTMENTS, enchantments);
        }
        Integer repairCost = pattern.center().get(DataComponents.REPAIR_COST);
        if (repairCost != null) {
            product.set(DataComponents.REPAIR_COST, repairCost);
        }
        return product;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return SERIALIZER;
    }
}
