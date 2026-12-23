package com.wajumod.entity;

import com.wajumod.item.PlushieAdjusterItem;
import com.wajumod.plushie.PlushieCatalog;
import com.wajumod.plushie.ShoulderPlushieData;
import com.wajumod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.RegistryObject;

public class PlushieEntity extends Entity {
    private static final EntityDataAccessor<String> DATA_PLUSHIE_ID =
            SynchedEntityData.defineId(PlushieEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> DATA_BILLBOARD =
            SynchedEntityData.defineId(PlushieEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(PlushieEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_BOUNCE_TICKS =
            SynchedEntityData.defineId(PlushieEntity.class, EntityDataSerializers.INT);

    public PlushieEntity(EntityType<? extends PlushieEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
        this.setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_PLUSHIE_ID, PlushieCatalog.ALL.get(0).id());
        this.entityData.define(DATA_BILLBOARD, true);
        this.entityData.define(DATA_SCALE, 1.0f);
        this.entityData.define(DATA_BOUNCE_TICKS, 0);
    }

    public String getPlushieId() {
        return this.entityData.get(DATA_PLUSHIE_ID);
    }

    public void setPlushieId(String id) {
        this.entityData.set(DATA_PLUSHIE_ID, PlushieCatalog.BY_ID.containsKey(id) ? id : PlushieCatalog.ALL.get(0).id());
    }

    public boolean isBillboard() {
        return this.entityData.get(DATA_BILLBOARD);
    }

    public void setBillboard(boolean billboard) {
        this.entityData.set(DATA_BILLBOARD, billboard);
    }

    public float getPlushieScale() {
        return this.entityData.get(DATA_SCALE);
    }

    public void setPlushieScale(float scale) {
        float clamped = Math.max(0.3f, Math.min(10.0f, scale));
        this.entityData.set(DATA_SCALE, clamped);
        this.refreshDimensions();
    }

    public int getBounceTicks() {
        return this.entityData.get(DATA_BOUNCE_TICKS);
    }

    public void triggerBounce() {
        this.entityData.set(DATA_BOUNCE_TICKS, 10);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_SCALE.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float s = getPlushieScale();
        return EntityDimensions.scalable(Math.min(1.8f, 0.44f * s), Math.min(2.4f, 0.58f * s));
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        float s = getPlushieScale();
        double half = 0.45 * s;
        double h = 0.85 * s;
        return new net.minecraft.world.phys.AABB(
                getX() - half, getY() - 0.1, getZ() - half,
                getX() + half, getY() + h, getZ() + half
        );
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            int bounce = getBounceTicks();
            if (bounce > 0) {
                this.entityData.set(DATA_BOUNCE_TICKS, bounce - 1);
            }
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    public ItemStack createPlushieStack() {
        RegistryObject<Item> itemObj = ModItems.PLUSHIE_ITEMS.get(getPlushieId());
        if (itemObj != null && itemObj.isPresent()) {
            return new ItemStack(itemObj.get());
        }
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack getPickedResult(HitResult target) {
        return createPlushieStack();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof PlushieAdjusterItem adjuster) {
            return adjuster.handlePlushieInteract(this, player, hand);
        }

        if (player.isShiftKeyDown()) {
            if (held.isEmpty()) {
                if (!this.level().isClientSide) {
                    ShoulderPlushieData.MountResult res = ShoulderPlushieData.tryMount(player, getPlushieId());
                    PlushieCatalog.PlushieInfo info = PlushieCatalog.getOrDefault(getPlushieId());
                    if (res == ShoulderPlushieData.MountResult.MOUNTED_LEFT
                            || res == ShoulderPlushieData.MountResult.MOUNTED_RIGHT) {
                        String side = (res == ShoulderPlushieData.MountResult.MOUNTED_LEFT) ? "左肩" : "右肩";
                        this.playSound(SoundEvents.WOOL_PLACE, 0.85f, 1.35f);
                        if (this.level() instanceof ServerLevel serverLevel) {
                            serverLevel.sendParticles(ParticleTypes.HEART,
                                    this.getX(), this.getY() + 0.35 * getPlushieScale(), this.getZ(),
                                    3, 0.14, 0.10, 0.14, 0.02);
                        }
                        player.displayClientMessage(
                                Component.literal("✨ 已將「" + info.band() + " " + info.nameZh() + "」抱上" + side + "！（按 G 鍵或空手 Shift+右鍵地面可放下）")
                                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                        this.discard();
                    } else {
                        this.playSound(SoundEvents.WOOL_STEP, 0.7f, 0.75f);
                        player.displayClientMessage(
                                Component.literal("肩膀已經坐滿了！（按 G 鍵或空手 Shift+右鍵地面可取下，左鍵可直接收回背包）")
                                        .withStyle(ChatFormatting.YELLOW), true);
                    }
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
            if (!this.level().isClientSide) {
                pickupByPlayer(player);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        // Cute pat / squish interaction!
        if (!this.level().isClientSide) {
            triggerBounce();
            this.playSound(SoundEvents.WOOL_PLACE, 0.65f, 1.45f + this.random.nextFloat() * 0.25f);
            if (this.level() instanceof ServerLevel serverLevel) {
                double yTop = this.getY() + 0.62 * getPlushieScale();
                serverLevel.sendParticles(ParticleTypes.HEART,
                        this.getX(), yTop, this.getZ(),
                        1, 0.12, 0.08, 0.12, 0.01);
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) {
            return false;
        }
        if (source.is(DamageTypes.GENERIC_KILL)) {
            this.discard();
            return true;
        }
        if (source.getEntity() instanceof Player player) {
            if (!this.level().isClientSide) {
                pickupByPlayer(player);
            }
            return true;
        }
        return false;
    }

    private void pickupByPlayer(Player player) {
        this.playSound(SoundEvents.WOOL_BREAK, 0.8f, 1.15f);
        if (!player.getAbilities().instabuild) {
            ItemStack drop = createPlushieStack();
            if (!drop.isEmpty()) {
                if (!player.getInventory().add(drop)) {
                    this.spawnAtLocation(drop);
                }
            }
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.CLOUD,
                    this.getX(), this.getY() + 0.25, this.getZ(),
                    4, 0.12, 0.12, 0.12, 0.02);
        }
        this.discard();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("PlushieId")) {
            setPlushieId(tag.getString("PlushieId"));
        }
        if (tag.contains("Billboard")) {
            setBillboard(tag.getBoolean("Billboard"));
        }
        if (tag.contains("PlushieScale")) {
            setPlushieScale(tag.getFloat("PlushieScale"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("PlushieId", getPlushieId());
        tag.putBoolean("Billboard", isBillboard());
        tag.putFloat("PlushieScale", getPlushieScale());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
