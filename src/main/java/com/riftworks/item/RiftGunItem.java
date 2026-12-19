package com.riftworks.item;

import com.riftworks.entity.RiftPortal;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Разломник. Выстрел ставит «вход», после чего открывается окно ввода координат,
 * где задаётся точка и измерение для «выхода». Оба портала связываются между собой.
 */
public class RiftGunItem extends Item {

    private static final String TAG_PENDING = "PortalA";

    private final GunTier tier;

    public RiftGunItem(GunTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public GunTier getTier() {
        return this.tier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        BlockHitResult hit = raycast(level, player, this.tier.getRange());
        if (hit.getType() != HitResult.Type.BLOCK) {
            if (level.isClientSide) {
                player.displayClientMessage(
                        Component.translatable("riftworks.msg.no_surface").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        BlockPos anchor = hit.getBlockPos().relative(hit.getDirection());

        if (level instanceof ServerLevel server) {
            RiftPortal portal = RiftPortal.open(server, anchor, hit.getDirection(), this.tier, player.getYRot());

            CompoundTag pending = new CompoundTag();
            pending.putInt("X", anchor.getX());
            pending.putInt("Y", anchor.getY());
            pending.putInt("Z", anchor.getZ());
            pending.putString("Dim", server.dimension().location().toString());
            pending.putUUID("Id", portal.getUUID());
            stack.getOrCreateTag().put(TAG_PENDING, pending);

            player.getCooldowns().addCooldown(this, this.tier.getCooldownTicks());
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));

            server.playSound(null, player.blockPosition(), SoundEvents.ENDER_EYE_LAUNCH,
                    SoundSource.PLAYERS, 0.8F, 1.5F);
        } else {
            drawBeam(level, player, hit.getLocation());
            final BlockPos target = anchor;
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.riftworks.client.ClientHooks.openRiftScreen(this.tier, target));
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static BlockHitResult raycast(Level level, Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.x * range, look.y * range, look.z * range);
        return level.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    private void drawBeam(Level level, Player player, Vec3 end) {
        Vec3 start = player.getEyePosition().add(player.getViewVector(1.0F).scale(0.6D));
        Vec3 delta = end.subtract(start);
        int steps = Math.max(4, (int) (delta.length() * 2.0D));
        for (int i = 0; i < steps; i++) {
            double t = i / (double) steps;
            level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    start.x + delta.x * t, start.y + delta.y * t, start.z + delta.z * t,
                    0.0D, 0.0D, 0.0D);
        }
    }

    // ------------------------------------------------------------------ связывание

    /**
     * Вызывается с сервера после ввода координат: создаёт второй портал и связывает пару.
     *
     * @return текст ошибки, либо null если всё получилось
     */
    @Nullable
    public static Component completeLink(ServerPlayer player, BlockPos target, ResourceKey<Level> targetDim) {
        ItemStack stack = findPendingGun(player);
        if (stack.isEmpty()) {
            return Component.translatable("riftworks.msg.no_pending");
        }

        RiftGunItem gun = (RiftGunItem) stack.getItem();
        CompoundTag pending = stack.getOrCreateTag().getCompound(TAG_PENDING);

        MinecraftServer server = player.getServer();
        if (server == null) {
            return Component.translatable("riftworks.msg.no_pending");
        }

        ResourceKey<Level> dimA = dimensionKey(pending.getString("Dim"));
        ServerLevel levelA = server.getLevel(dimA);
        ServerLevel levelB = server.getLevel(targetDim);
        if (levelA == null || levelB == null) {
            return Component.translatable("riftworks.msg.bad_dimension");
        }

        if (!gun.tier.allowsCrossDimension() && !targetDim.equals(dimA)) {
            return Component.translatable("riftworks.msg.same_dimension_only");
        }

        if (target.getY() < levelB.getMinBuildHeight() || target.getY() > levelB.getMaxBuildHeight()) {
            return Component.translatable("riftworks.msg.bad_height");
        }

        Entity found = levelA.getEntity(pending.getUUID("Id"));
        if (!(found instanceof RiftPortal portalA)) {
            return Component.translatable("riftworks.msg.entrance_gone");
        }

        RiftPortal portalB = RiftPortal.open(levelB, target, Direction.UP, gun.tier, player.getYRot());
        portalB.setLifetime(gun.tier.getPortalLifetime());
        RiftPortal.link(portalA, portalB);

        stack.getOrCreateTag().remove(TAG_PENDING);
        return null;
    }

    private static ItemStack findPendingGun(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof RiftGunItem
                    && stack.getOrCreateTag().contains(TAG_PENDING)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public static ResourceKey<Level> dimensionKey(String id) {
        return ResourceKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(id));
    }

    // ------------------------------------------------------------------ подсказка

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("riftworks.tip.range", (int) this.tier.getRange())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("riftworks.tip.lifetime", this.tier.getPortalLifetime() / 20)
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(this.tier.allowsCrossDimension()
                        ? "riftworks.tip.cross_yes"
                        : "riftworks.tip.cross_no")
                .withStyle(this.tier.allowsCrossDimension() ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return this.tier == GunTier.PRIME;
    }
}
