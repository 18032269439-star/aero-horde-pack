package com.adk.aerominer.compat.jei;

import com.adk.aerominer.client.MinerScreen;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 从 JEI 拖物品到采矿机界面的幽灵格。拖进来不消耗物品，只是设置（通过原有的操作包同步到服务端并保存）。 */
public class MinerGhostIngredientHandler implements IGhostIngredientHandler<MinerScreen> {

    @Override
    public <I> List<Target<I>> getTargetsTyped(MinerScreen gui, ITypedIngredient<I> ingredient, boolean doStart) {
        List<Target<I>> targets = new ArrayList<>();
        ItemStack stack = ingredient.getIngredient(VanillaTypes.ITEM_STACK).orElse(ItemStack.EMPTY);
        if (stack.isEmpty()) return targets; // 流体等非物品：不接收
        int x = gui.guiLeft(), y = gui.guiTop();
        // 样本格：任何物品都可以
        targets.add(new GhostTarget<>(new Rect2i(x + MinerScreen.sampleX(), y + MinerScreen.sampleY(), 16, 16), s -> gui.setSample(s)));
        // 「替换为」格：只接受能放置的方块
        if (stack.getItem() instanceof BlockItem) {
            targets.add(new GhostTarget<>(new Rect2i(x + MinerScreen.ghostReplaceX(), y + MinerScreen.ghostReplaceY(), 16, 16),
                    s -> gui.setReplaceGhost(s)));
        }
        return targets;
    }

    @Override
    public void onComplete() {
    }

    @Override
    public boolean shouldHighlightTargets() {
        return true;
    }

    private record GhostTarget<I>(Rect2i area, java.util.function.Consumer<ItemStack> setter) implements Target<I> {
        @Override
        public Rect2i getArea() {
            return area;
        }

        @Override
        public void accept(I ingredient) {
            if (ingredient instanceof ItemStack stack) setter.accept(stack.copyWithCount(1));
        }
    }
}
