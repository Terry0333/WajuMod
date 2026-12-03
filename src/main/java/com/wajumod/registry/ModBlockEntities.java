package com.wajumod.registry;

import com.wajumod.WajuMod;
import com.wajumod.block.entity.PeacockLightBlockEntity;
import com.wajumod.block.entity.PlushieCarrierBlockEntity;
import com.wajumod.block.entity.SpeakerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, WajuMod.MOD_ID);

    public static final RegistryObject<BlockEntityType<SpeakerBlockEntity>> SPEAKER =
            BLOCK_ENTITIES.register("speaker",
                    () -> BlockEntityType.Builder.of(SpeakerBlockEntity::new, ModBlocks.SPEAKER.get()).build(null));

    public static final RegistryObject<BlockEntityType<PlushieCarrierBlockEntity>> PLUSHIE_CARRIER =
            BLOCK_ENTITIES.register("plushie_carrier",
                    () -> BlockEntityType.Builder.of(PlushieCarrierBlockEntity::new, ModBlocks.PLUSHIE_CARRIER_BAG.get()).build(null));

    public static final RegistryObject<BlockEntityType<PeacockLightBlockEntity>> PEACOCK_LIGHT =
            BLOCK_ENTITIES.register("peacock_light",
                    () -> BlockEntityType.Builder.of(PeacockLightBlockEntity::new, ModBlocks.PEACOCK_LIGHT.get()).build(null));

    private ModBlockEntities() {}
}
