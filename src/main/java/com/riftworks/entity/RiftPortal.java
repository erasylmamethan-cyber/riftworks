package com.riftworks.entity;

import com.riftworks.item.GunTier;
import com.riftworks.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.function.Function;

/**
 * Сущность портала. Хранит координаты и измерение второго конца; связывание двустороннее,
 * поэтому каждый портал знает про своего напарника и телепортирует в обе стороны.
 */
public class RiftPortal extends Entity {

    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(RiftPortal.class, EntityDataSerializers.INT);

    /** Под этим ключом в persistentData лежит момент времени, до которого сущность нельзя телепортировать снова. */
    public static final String COOLDOWN_TAG = "riftworks:portal_cooldown";

    private static final long COOLDOWN_TICKS = 60L;

    @Nullable
    private BlockPos targetPos;
    @Nullable
    private ResourceKey<Level> targetDim;
    private int lifetime = 3600;

    public RiftPortal(EntityType<? extends RiftPortal> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    // ------------------------------------------------------------------ создание

    /** Открывает «вход» без второго конца — он появится после ввода координат. */
    public static RiftPortal open(ServerLevel level, BlockPos pos, Direction face, GunTier tier, float yRot) {
        RiftPortal portal = new RiftPortal(ModEntities.RIFT_PORTAL.get(), level);
        portal.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, alignYaw(face, yRot), 0.0F);
        portal.setColor(tier.getColor());
        portal.lifetime = tier.getPortalLifetime();
        level.addFreshEntity(portal);
        level.playSound(null, pos, SoundEvents.PORTAL_TRIGGER, SoundSource.PLAYERS, 0.5F, 1.7F);
        return portal;
    }

    /** Связывает два портала друг с другом. После этого они работают в обе стороны. */
    public static void link(RiftPortal a, RiftPortal b) {
        a.setTarget(b.blockPosition(), b.level.dimension());
        b.setTarget(a.blockPosition(), a.level.dimension());
    }

    private static float alignYaw(Direction face, float playerYRot) {
        if (face.getAxis().isVertical()) {
            return playerYRot;
        }
        return face.getOpposite().toYRot();
    }

    // ------------------------------------------------------------------ состояние

    public void setTarget(BlockPos pos, ResourceKey<Level> dim) {
        this.targetPos = pos.immutable();
        this.targetDim = dim;
    }

    public boolean isLinked() {
        return this.targetPos != null && this.targetDim != null;
    }

    public void setColor(int color) {
        this.entityData.set(DATA_COLOR, color);
    }

    public int getColor() {
        return this.entityData.get(DATA_COLOR);
    }

    public void setLifetime(int ticks) {
        this.lifetime = ticks;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_COLOR, 0x4CE04C);
    }

    // ------------------------------------------------------------------ тик

    @Override
    public void tick() {
        super.tick();

        if (this.level.isClientSide) {
            this.spawnIdleParticles();
            return;
        }

        if (--this.lifetime <= 0) {
            this.collapse();
            return;
        }

        if (!this.isLinked()) {
            return;
        }

        this.transportEntities();

        if (this.tickCount % 5 == 0) {
            this.transportFluid();
        }
    }

    private void spawnIdleParticles() {
        int color = this.getColor();
        double r = ((color >> 16) & 0xFF) / 255.0D;
        double g = ((color >> 8) & 0xFF) / 255.0D;
        double b = (color & 0xFF) / 255.0D;
        for (int i = 0; i < 2; i++) {
            double ox = (this.random.nextDouble() - 0.5D) * 1.8D;
            double oy = this.random.nextDouble() * 2.8D;
            double oz = (this.random.nextDouble() - 0.5D) * 1.8D;
            this.level.addParticle(ParticleTypes.END_ROD,
                    this.getX() + ox, this.getY() + oy, this.getZ() + oz,
                    r * 0.02D, g * 0.02D, b * 0.02D);
        }
    }

    private void transportEntities() {
        AABB box = this.getBoundingBox().inflate(0.3D);
        long now = this.level.getGameTime();

        for (Entity entity : this.level.getEntities(this, box, e -> !(e instanceof RiftPortal))) {
            long until = entity.getPersistentData().getLong(COOLDOWN_TAG);

            if (now < until) {
                // Сущность прибывает ровно в хитбокс портала-напарника. Если просто
                // ждать истечения кулдауна, всё, что не отошло в сторону за три
                // секунды, улетает обратно — и так по кругу. Продлеваем кулдаун,
                // пока сущность остаётся внутри.
                entity.getPersistentData().putLong(COOLDOWN_TAG, now + COOLDOWN_TICKS);
                continue;
            }

            this.transport(entity);
        }
    }

    private void transport(Entity entity) {
        ServerLevel dest = this.destination();
        if (dest == null || this.targetPos == null) {
            return;
        }

        Vec3 to = Vec3.atBottomCenterOf(this.targetPos).add(0.0D, 0.3D, 0.0D);
        entity.getPersistentData().putLong(COOLDOWN_TAG, this.level.getGameTime() + COOLDOWN_TICKS);

        this.level.playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.BLOCKS, 0.6F, 1.4F);

        if (entity instanceof ServerPlayer player) {
            player.teleportTo(dest, to.x, to.y, to.z, player.getYRot(), player.getXRot());
            player.fallDistance = 0.0F;
            return;
        }

        if (dest == this.level) {
            entity.teleportTo(to.x, to.y, to.z);
            entity.fallDistance = 0.0F;
        } else {
            entity.changeDimension(dest, new DirectTeleporter(to));
        }
    }

    /** Вода и лава, затёкшие в портал, выливаются с другой стороны. */
    private void transportFluid() {
        ServerLevel dest = this.destination();
        if (dest == null || this.targetPos == null) {
            return;
        }

        AABB box = this.getBoundingBox();
        BlockPos min = new BlockPos(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ));
        BlockPos max = new BlockPos(Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ));

        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            FluidState fluid = this.level.getFluidState(pos);
            if (fluid.isEmpty() || !fluid.isSource()) {
                continue;
            }

            Block poured = fluid.getType().isSame(Fluids.LAVA) ? Blocks.LAVA : Blocks.WATER;
            this.level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), 3);

            BlockPos out = this.targetPos.above();
            if (dest.isEmptyBlock(out)) {
                dest.setBlock(out, poured.defaultBlockState(), 3);
                dest.playSound(null, out, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            return;
        }
    }

    @Nullable
    private ServerLevel destination() {
        if (this.targetDim == null || this.level.isClientSide) {
            return null;
        }
        return this.level.getServer() == null ? null : this.level.getServer().getLevel(this.targetDim);
    }

    private void collapse() {
        if (this.level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    this.getX(), this.getY() + 1.2D, this.getZ(), 40, 0.6D, 1.0D, 0.6D, 0.05D);
            server.playSound(null, this.blockPosition(), SoundEvents.PORTAL_TRAVEL,
                    SoundSource.BLOCKS, 0.4F, 1.8F);
        }
        this.discard();
    }

    // ------------------------------------------------------------------ свойства сущности

    @Override
    public boolean isPickable() {
        return false;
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
    public boolean fireImmune() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.lifetime = tag.getInt("Lifetime");
        this.setColor(tag.getInt("Color"));
        if (tag.contains("TargetX")) {
            this.targetPos = new BlockPos(tag.getInt("TargetX"), tag.getInt("TargetY"), tag.getInt("TargetZ"));
        }
        if (tag.contains("TargetDim")) {
            this.targetDim = ResourceKey.create(net.minecraft.core.Registry.DIMENSION_REGISTRY,
                    new ResourceLocation(tag.getString("TargetDim")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Lifetime", this.lifetime);
        tag.putInt("Color", this.getColor());
        if (this.targetPos != null) {
            tag.putInt("TargetX", this.targetPos.getX());
            tag.putInt("TargetY", this.targetPos.getY());
            tag.putInt("TargetZ", this.targetPos.getZ());
        }
        if (this.targetDim != null) {
            tag.putString("TargetDim", this.targetDim.location().toString());
        }
    }

    @Override
    public Packet<?> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    /** Переносит сущность в другое измерение без поиска портала Нижнего мира. */
    private record DirectTeleporter(Vec3 target) implements ITeleporter {
        @Override
        public Entity placeEntity(Entity entity, ServerLevel currentWorld, ServerLevel destWorld,
                                  float yaw, Function<Boolean, Entity> repositionEntity) {
            Entity moved = repositionEntity.apply(false);
            moved.teleportTo(this.target.x, this.target.y, this.target.z);
            moved.fallDistance = 0.0F;
            return moved;
        }
    }
}
