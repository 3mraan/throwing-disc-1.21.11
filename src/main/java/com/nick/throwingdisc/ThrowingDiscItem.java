package com.nick.throwingdisc;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ThrowingDiscItem extends Item {
	private final float attackDamage;
	private final float throwSpeed;

	public ThrowingDiscItem(Item.Properties properties, float attackDamage, float throwSpeed) {
		super(properties);
		this.attackDamage = attackDamage;
		this.throwSpeed = throwSpeed;
	}

	public float getAttackDamage() {
		return attackDamage;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);

		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.8F, 1.4F);

		if (level instanceof ServerLevel serverLevel) {
			ThrownDiscEntity disc = new ThrownDiscEntity(level, player, stack.copyWithCount(1),
					hand == InteractionHand.OFF_HAND);
			disc.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, throwSpeed, 0.0F);
			serverLevel.addFreshEntity(disc);
		}

		player.awardStat(Stats.ITEM_USED.get(this));
		player.getCooldowns().addCooldown(stack, 12);
		if (!player.getAbilities().instabuild) {
			stack.shrink(1);
		}
		return InteractionResult.SUCCESS;
	}
}
