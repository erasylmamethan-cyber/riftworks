package com.riftworks.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Осколочный дрон — 5 сердец, летает, бьёт очередью по полсердца за пулю.
 */
public class ShardDrone extends Monster implements RangedAttackMob {

    private static final int BURST_SIZE = 3;
    private static final int BURST_GAP = 4;
    /** Пауза между очередями. На 30 тиках четвёрка дронов выдавала 8 HP/с — это убивало за пару секунд. */
    private static final int BURST_INTERVAL = com.riftworks.entity.RiftPrefect.HARDCORE ? 30 : 40;

    private int burstRemaining;
    private int burstDelay;

    public ShardDrone(EntityType<? extends ShardDrone> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.40D)
                .add(Attributes.FLYING_SPEED, 0.65D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new RangedAttackGoal(this, 1.0D, BURST_INTERVAL, 18.0F));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        return navigation;
    }

    /** Цель заказывает очередь, а не одиночный выстрел. */
    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        this.burstRemaining = BURST_SIZE;
        this.burstDelay = 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();

        if (this.level.isClientSide || this.burstRemaining <= 0) {
            return;
        }

        if (--this.burstDelay <= 0) {
            this.fireSlug();
            this.burstRemaining--;
            this.burstDelay = BURST_GAP;
        }
    }

    private void fireSlug() {
        LivingEntity target = this.getTarget();
        if (target == null) {
            this.burstRemaining = 0;
            return;
        }

        EnergyBolt bolt = new EnergyBolt(this.level, this);
        bolt.configure(1.0F, 0xFFC83A, 0.6F);

        double dx = target.getX() - this.getX();
        double dy = target.getY(0.5D) - bolt.getY();
        double dz = target.getZ() - this.getZ();
        bolt.shoot(dx, dy, dz, 1.8F, 4.0F);

        this.level.addFreshEntity(bolt);
        this.playSound(SoundEvents.BLAZE_SHOOT, 0.5F, 1.9F);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        // дрон висит в воздухе — падать ему нечем
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return true;
    }
}
