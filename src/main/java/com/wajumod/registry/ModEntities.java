package com.wajumod.registry;

import com.wajumod.WajuMod;
import com.wajumod.entity.PlushieEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, WajuMod.MOD_ID);

    public static final RegistryObject<EntityType<PlushieEntity>> PLUSHIE = ENTITY_TYPES.register("plushie",
            () -> EntityType.Builder.of(PlushieEntity::new, MobCategory.MISC)
                    .sized(0.44f, 0.58f)
                    .clientTrackingRange(64)
                    .updateInterval(20)
                    .build("plushie"));

    private ModEntities() {}
}
