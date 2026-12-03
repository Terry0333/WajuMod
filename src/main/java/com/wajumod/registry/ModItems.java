package com.wajumod.registry;

import com.wajumod.WajuMod;
import com.wajumod.item.PeacockLightItem;
import com.wajumod.item.PlushieAdjusterItem;
import com.wajumod.item.PlushieItem;
import com.wajumod.plushie.PlushieCatalog;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, WajuMod.MOD_ID);

    public static final Map<String, RegistryObject<Item>> PLUSHIE_ITEMS = new LinkedHashMap<>();
    public static final List<RegistryObject<Item>> SCENERY_ITEMS = new ArrayList<>();

    public static final RegistryObject<Item> PLUSHIE_ADJUSTER = ITEMS.register("plushie_adjuster",
            () -> new PlushieAdjusterItem(new Item.Properties().stacksTo(1)));

    static {
        // Register all 74 plushie items
        for (PlushieCatalog.PlushieInfo info : PlushieCatalog.ALL) {
            RegistryObject<Item> item = ITEMS.register(info.itemId(),
                    () -> new PlushieItem(info, new Item.Properties().stacksTo(16)));
            PLUSHIE_ITEMS.put(info.id(), item);
        }

        // Register BlockItems for all scenery/props blocks
        for (RegistryObject<Block> blockObj : ModBlocks.ALL_SCENERY_BLOCKS) {
            String name = blockObj.getId().getPath();
            if ("peacock_light".equals(name)) {
                RegistryObject<Item> peacockItem = ITEMS.register(name,
                        () -> new PeacockLightItem(blockObj.get(), new Item.Properties()));
                SCENERY_ITEMS.add(peacockItem);
                continue;
            }
            String hint = getBlockTooltip(name);
            RegistryObject<Item> blockItem = ITEMS.register(name, () -> new BlockItem(blockObj.get(), new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
                    if (hint != null) {
                        tooltip.add(Component.literal(hint).withStyle(ChatFormatting.GRAY));
                    }
                }
            });
            SCENERY_ITEMS.add(blockItem);
        }
    }

    @Nullable
    private static String getBlockTooltip(String name) {
        return switch (name) {
            case "picnic_mat", "blue_tarp_mat", "checkered_mat", "starry_mat" -> "可鋪在地上，直接在上面擺放滿滿的玩偶！";
            case "mrt_seat", "mrt_priority_seat" -> "台北捷運經典座椅，可以直接把玩偶排排坐在椅子上娃聚！";
            case "cinema_seat_red", "cinema_seat_blue", "cinema_seat_vip" -> "台灣影城經典座椅（附扶手杯架），可讓玩偶直接坐在電影院應援場！";
            case "cinema_carpet", "cinema_step_light" -> "台灣電影院影廳經典造景！";
            case "speaker" -> "右鍵開啟 18 首點歌面板，Shift+右鍵快速切歌！";
            case "lightstick_stand" -> "右鍵切換 10 種樂團應援色！";
            case "plushie_carrier_bag" -> "拿著玩偶按右鍵即可把玩偶裝進透明娃包展示，空手右鍵取出！";
            case "camera_tripod" -> "右鍵按下快門，拍下娃聚合照！";
            case "plushie_shelf" -> "三層階梯娃架，讓後排玩偶也能清楚入鏡！";
            case "folding_stool" -> "戶外娃聚必備折疊板凳，上面也能擺玩偶！";
            case "fire_hydrant_box", "fire_extinguisher", "exit_sign",
                 "fire_alarm_panel", "escape_descender", "fire_hydrant_outdoor" -> "台灣常見消防設備造景（地下街／商場／街頭娃聚經典背景）";
            default -> null;
        };
    }

    private ModItems() {}
}
