package com.wajumod.block.entity;

import com.wajumod.plushie.PlushieCatalog;
import com.wajumod.registry.ModBlockEntities;
import com.wajumod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

public class PlushieCarrierBlockEntity extends BlockEntity {
    private String storedPlushieId = "";

    public PlushieCarrierBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLUSHIE_CARRIER.get(), pos, state);
    }

    public String getStoredPlushieId() {
        return storedPlushieId;
    }

    public boolean hasPlushie() {
        return storedPlushieId != null && !storedPlushieId.isEmpty() && PlushieCatalog.BY_ID.containsKey(storedPlushieId);
    }

    public void setStoredPlushieId(String plushieId) {
        this.storedPlushieId = (plushieId != null && PlushieCatalog.BY_ID.containsKey(plushieId)) ? plushieId : "";
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public ItemStack createStoredStack() {
        if (!hasPlushie()) return ItemStack.EMPTY;
        RegistryObject<Item> itemObj = ModItems.PLUSHIE_ITEMS.get(storedPlushieId);
        return (itemObj != null && itemObj.isPresent()) ? new ItemStack(itemObj.get()) : ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("StoredPlushieId", storedPlushieId);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.storedPlushieId = tag.getString("StoredPlushieId");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
