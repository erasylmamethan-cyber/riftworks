package com.riftworks.entity;

import com.riftworks.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;

/**
 * Префект Разлома — босс на 50 сердец.
 * Быстрый, прыгучий, с постоянной регенерацией и сопротивлением,
 * стреляет энергозарядами на 4 сердца, а на низком здоровье поднимает дронов.
 */
public class RiftPrefect extends Monster implements RangedAttackMob {

    private static final float GUARD_SUMMON_THRESHOLD = 0.35F;
    private static final int GUARD_COUNT = 4;

    /**
     * Переключатель сложности. Здоровье, урон заряда и параметры дронов заданы
     * дизайном и не меняются ни в одном режиме — крутятся только эти четыре числа.
     * <p>
     * false — числа подобраны симуляцией: средний игрок в алмазе побеждает
     * примерно в 97% случаев на мощности 2 и выше, бой идёт 25–35 секунд.
     * <p>
     * true — исходный замысел. По симуляции проходится только кайтом:
     * при уклонении ниже 60% не спасает никакая точность, при идеальном
     * кайте — 90% побед за 27 секунд. Середины между этим нет.
     */
    public static final boolean HARDCORE = false;

    private static final int BOLT_INTERVAL = HARDCORE ? 35 : 55;
    private static final int REGENERATION_AMPLIFIER = HARDCORE ? 2 : 1;   // III против II
    private static final int RESISTANCE_AMPLIFIER = HARDCORE ? 1 : 0;     // II против I
    private static final double ARMOR_VALUE = HARDCORE ? 8.0D : 4.0D;

    private final ServerBossEvent bossEvent =
            new ServerBossEvent(this.getDisplayName(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);

    private boolean summonedGuard;

    public RiftPrefect(EntityType<? extends RiftPrefect> type, Level level) {
        super(type, level);
        this.xpReward = 120;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.38D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.ARMOR, ARMOR_VALUE)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new RangedAttackGoal(this, 1.0D, BOLT_INTERVAL, 24.0F));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Прыгает заметно выше игрока. */
    @Override
    protected float getJumpPower() {
        return 0.78F;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData data,
                                        @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        this.applySignatureEffects();
        return result;
    }

    private void applySignatureEffects() {
        this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Integer.MAX_VALUE,
                REGENERATION_AMPLIFIER, false, false, false));
        this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Integer.MAX_VALUE,
                RESISTANCE_AMPLIFIER, false, false, false));
        this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Integer.MAX_VALUE, 1, false, false, false));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();

        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        // эффекты восстанавливаются, если их чем-то сняли
        if (this.tickCount % 100 == 0 && !this.hasEffect(MobEffects.REGENERATION)) {
            this.applySignatureEffects();
        }

        if (!this.summonedGuard && this.getHealth() < this.getMaxHealth() * GUARD_SUMMON_THRESHOLD) {
            this.summonedGuard = true;
            this.summonGuard();
        }
    }

    private void summonGuard() {
        if (!(this.level instanceof ServerLevel server)) {
            return;
        }

        for (int i = 0; i < GUARD_COUNT; i++) {
            ShardDrone drone = ModEntities.SHARD_DRONE.get().create(server);
            if (drone == null) {
                continue;
            }

            double angle = (Math.PI * 2.0D / GUARD_COUNT) * i;
            drone.moveTo(this.getX() + Math.cos(angle) * 3.0D,
                    this.getY() + 2.5D,
                    this.getZ() + Math.sin(angle) * 3.0D,
                    this.getYRot(), 0.0F);
            drone.finalizeSpawn(server, server.getCurrentDifficultyAt(drone.blockPosition()),
                    MobSpawnType.MOB_SUMMONED, null, null);
            drone.setTarget(this.getTarget());
            server.addFreshEntity(drone);
        }

        server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                this.getX(), this.getY() + 1.5D, this.getZ(), 80, 1.5D, 1.0D, 1.5D, 0.1D);
        this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.5F, 0.8F);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        EnergyBolt bolt = new EnergyBolt(this.level, this);
        bolt.configure(8.0F, 0x6CFF8A, 1.4F);

        double dx = target.getX() - this.getX();
        double dy = target.getY(0.5D) - bolt.getY();
        double dz = target.getZ() - this.getZ();
        bolt.shoot(dx, dy, dz, 1.6F, 2.0F);

        this.level.addFreshEntity(bolt);
        this.playSound(SoundEvents.BLAZE_SHOOT, 1.2F, 0.9F);
    }

    // ------------------------------------------------------------------ полоса босса

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    // ------------------------------------------------------------------ прочее

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("SummonedGuard", this.summonedGuard);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.summonedGuard = tag.getBoolean("SummonedGuard");
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }
}
