package com.riftworks.item;

import com.riftworks.entity.EnergyBolt;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Импульсный бластер. Мощность 1–5 крутится колесом мыши (Shift + колесо),
 * урон идёт от 2 до 10 сердец, перезарядка растёт вместе с мощностью.
 */
public class PulseBlasterItem extends Item {

    public static final int MIN_POWER = 1;
    public static final int MAX_POWER = 5;
    private static final String TAG_POWER = "Power";

    /** 4 единицы урона = 2 сердца на первой мощности, 20 = 10 сердец на пятой. */
    private static final float DAMAGE_PER_POWER = 4.0F;

    public PulseBlasterItem(Properties properties) {
        super(properties);
    }

    public static int getPower(ItemStack stack) {
        if (stack.hasTag()) {
            int stored = stack.getOrCreateTag().getInt(TAG_POWER);
            if (stored >= MIN_POWER && stored <= MAX_POWER) {
                return stored;
            }
        }
        return 3;
    }

    public static void setPower(ItemStack stack, int power) {
        stack.getOrCreateTag().putInt(TAG_POWER, Mth.clamp(power, MIN_POWER, MAX_POWER));
    }

    /** Крутит мощность по кругу и возвращает новое значение. */
    public static int cyclePower(ItemStack stack, int delta) {
        int next = Mth.clamp(getPower(stack) + delta, MIN_POWER, MAX_POWER);
        setPower(stack, next);
        return next;
    }

    public static float damageFor(int power) {
        return power * DAMAGE_PER_POWER;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        int power = getPower(stack);

        if (!level.isClientSide) {
            EnergyBolt bolt = new EnergyBolt(level, player);
            bolt.configure(damageFor(power), 0xFFC83A, 0.5F + power * 0.18F);
            bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.2F, 0.6F);
            level.addFreshEntity(bolt);

            stack.hurtAndBreak(power, player, p -> p.broadcastBreakEvent(hand));
            level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                    SoundSource.PLAYERS, 0.9F, 1.6F - power * 0.08F);
        }

        player.getCooldowns().addCooldown(this, 8 + power * 5);
        player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int power = getPower(stack);
        tooltip.add(Component.translatable("riftworks.tip.power", power, MAX_POWER)
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("riftworks.tip.damage", String.format("%.1f", damageFor(power) / 2.0F))
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("riftworks.tip.wheel").withStyle(ChatFormatting.DARK_GRAY));
    }
}
