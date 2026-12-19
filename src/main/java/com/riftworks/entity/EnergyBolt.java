package com.riftworks.entity;

import com.riftworks.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Универсальный энергозаряд: им стреляют и бластер, и Префект, и дроны.
 * Урон и цвет задаются при выстреле, поэтому хватает одного типа сущности.
 */
public class EnergyBolt extends ThrowableProjectile {

    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(EnergyBolt.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(EnergyBolt.class, EntityDataSerializers.FLOAT);

    private float damage = 4.0F;

    public EnergyBolt(EntityType<? extends EnergyBolt> type, Level level) {
        super(type, level);
    }

    public EnergyBolt(Level level, LivingEntity shooter) {
        super(ModEntities.ENERGY_BOLT.get(), shooter, level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_COLOR, 0x6CFF8A);
        this.entityData.define(DATA_SCALE, 1.0F);
    }

    public EnergyBolt configure(float damage, int color, float scale) {
        this.damage = damage;
        this.entityData.set(DATA_COLOR, color);
        this.entityData.set(DATA_SCALE, scale);
        return this;
    }

    public int getColor() {
        return this.entityData.get(DATA_COLOR);
    }

    public float getScale() {
        return this.entityData.get(DATA_SCALE);
    }

    /** Энергия не падает. */
    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level.isClientSide) {
            this.level.addParticle(ParticleTypes.END_ROD,
                    this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
        } else if (this.tickCount > 120) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level.isClientSide) {
            return;
        }

        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (target == owner) {
            return;
        }

        // thrown, а не indirectMagic: магический урон игнорирует броню, из-за чего
        // ни броня игрока, ни броня Префекта не значили ровным счётом ничего.
        target.hurt(DamageSource.thrown(this, owner), this.damage);
        this.burst();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level.isClientSide) {
            this.burst();
        }
    }

    private void burst() {
        if (this.level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX(), this.getY(), this.getZ(), 12, 0.15D, 0.15D, 0.15D, 0.05D);
            server.playSound(null, this.blockPosition(), SoundEvents.FIRECHARGE_USE,
                    SoundSource.HOSTILE, 0.7F, 1.6F);
        }
        this.discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", this.damage);
        tag.putInt("Color", this.getColor());
        tag.putFloat("Scale", this.getScale());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.damage = tag.getFloat("Damage");
        this.entityData.set(DATA_COLOR, tag.getInt("Color"));
        this.entityData.set(DATA_SCALE, tag.getFloat("Scale"));
    }

    @Override
    public Packet<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
