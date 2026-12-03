package com.wajumod.registry;

import com.wajumod.WajuMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WajuMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> PLUSHIES_TAB = CREATIVE_MODE_TABS.register("plushies",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.wajumod.plushies"))
                    .icon(() -> new ItemStack(ModItems.PLUSHIE_ITEMS.get("mygo_tomori").get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.PLUSHIE_ADJUSTER.get());
                        for (RegistryObject<Item> item : ModItems.PLUSHIE_ITEMS.values()) {
                            output.accept(item.get());
                        }
                    })
                    .build());

    public static final RegistryObject<CreativeModeTab> SCENERY_TAB = CREATIVE_MODE_TABS.register("scenery",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.wajumod.scenery"))
                    .icon(() -> new ItemStack(ModBlocks.MRT_SEAT.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.PLUSHIE_ADJUSTER.get());
                        for (RegistryObject<Item> item : ModItems.SCENERY_ITEMS) {
                            output.accept(item.get());
                        }
                    })
                    .build());

    private ModCreativeTabs() {}
}
