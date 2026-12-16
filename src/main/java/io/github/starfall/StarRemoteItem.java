package io.github.starfall;

import io.github.starfall.strike.BeamStrike;
import io.github.starfall.strike.SevenStarsStrike;
import io.github.starfall.strike.StrikeManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

public class StarRemoteItem extends Item {
    private static final String MODE = "SevenStars";
    private static final double RANGE = 128.0;

    public StarRemoteItem(Properties properties) {
        super(properties);
    }

    private static boolean sevenStars(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(MODE);
    }

    private static Component skillName(ItemStack stack) {
        return Component.translatable(sevenStars(stack) ? "skill.starfall.seven" : "skill.starfall.beam");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer caster)) {
            return InteractionResultHolder.success(stack);
        }
        if (caster.isShiftKeyDown()) {
            stack.getOrCreateTag().putBoolean(MODE, !sevenStars(stack));
            caster.displayClientMessage(Component.translatable("message.starfall.mode", skillName(stack)), true);
            return InteractionResultHolder.consume(stack);
        }
        if (Config.OP_ONLY.get() && !caster.hasPermissions(2)) {
            return fail(caster, stack, "message.starfall.op_only");
        }
        if (caster.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (StrikeManager.isBusy(caster.getUUID())) {
            return fail(caster, stack, "message.starfall.busy");
        }
        HitResult hit = caster.pick(RANGE, 1.0F, false);
        if (hit.getType() == HitResult.Type.MISS) {
            return fail(caster, stack, "message.starfall.no_target");
        }

        Vec3 target = hit.getLocation();
        Vec3 forward = Vec3.directionFromRotation(0, caster.getYRot());
        StrikeManager.add(sevenStars(stack)
                ? new SevenStarsStrike(serverLevel, caster.getUUID(), target, forward)
                : new BeamStrike(serverLevel, caster.getUUID(), target, forward));
        caster.getCooldowns().addCooldown(this, Config.COOLDOWN_SECONDS.get() * 20);
        return InteractionResultHolder.consume(stack);
    }

    private static InteractionResultHolder<ItemStack> fail(ServerPlayer player, ItemStack stack, String key) {
        player.displayClientMessage(Component.translatable(key), true);
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("message.starfall.mode", skillName(stack)).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starfall.help").withStyle(ChatFormatting.GRAY));
    }
}
