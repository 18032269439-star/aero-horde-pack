package com.adk.aerominer.compat.jei;

import com.adk.aerominer.AeroMiner;
import com.adk.aerominer.client.MinerScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.resources.ResourceLocation;

/**
 * JEI 插件（可选依赖）：只由 JEI 通过 @JeiPlugin 扫描加载；没有装 JEI 时这个类不会被加载，模组照常运行。
 * 让数字型采矿机界面的两个幽灵格（过滤样本格、「替换为」格）可以接收从 JEI 物品列表拖进来的物品。
 */
@JeiPlugin
public class AeroMinerJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(AeroMiner.MODID, "jei_plugin");
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(MinerScreen.class, new MinerGhostIngredientHandler());
    }
}
