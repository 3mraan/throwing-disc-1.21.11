package com.nick.throwingdisc;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ThrownDiscEntity extends ThrowableProjectile implements ItemSupplier {
	private static final EntityDataAccessor<Boolean> DATA_RETURNING =
			SynchedEntityData.defineId(ThrownDiscEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK =
			SynchedEntityData.defineId(ThrownDiscEntity.class, EntityDataSerializers.ITEM_STACK);

	private static final int INITIAL_FLIGHT_TICKS = 16;
	private static final int RICOCHET_BONUS_TICKS = 14;
	private static final int MAX_RICOCHETS = 4;
	private static final int MAX_LIFETIME_TICKS = 160;
	private static final double RETURN_SPEED = 1.15D;

	private int remainingFlightTicks = INITIAL_FLIGHT_TICKS;
	private int ricochetCount = 0;
	private float damage = 7.0F;
	private boolean offHand = false;
	private final Set<UUID> hitEntitiesThisPass = new HashSet<>();

	public ThrownDiscEntity(EntityType<? extends ThrownDiscEntity> type, Level level) {
		super(type, level);
		this.setNoGravity(true);
	}

	public ThrownDiscEntity(Level level, LivingEntity owner, ItemStack stack, boolean offHand) {
		super(ThrowingDisc.THROWN_DISC_ENTITY, owner.getX(), owner.getEyeY() - 0.12D, owner.getZ(), level);
		this.setOwner(owner);
		this.setItem(stack);
		this.offHand = offHand;
		if (stack.getItem() instanceof ThrowingDiscItem discItem) {
			this.damage = discItem.getAttackDamage();
		}
		this.setNoGravity(true);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_RETURNING, false);
		builder.define(DATA_ITEM_STACK, new ItemStack(Items.MUSIC_DISC_13));
	}

	@Override
	public ItemStack getItem() {
		return this.entityData.get(DATA_ITEM_STACK);
	}

	public void setItem(ItemStack stack) {
		this.entityData.set(DATA_ITEM_STACK,
				stack.isEmpty() ? new ItemStack(Items.MUSIC_DISC_13) : stack.copyWithCount(1));
	}

	@Override
	protected double getDefaultGravity() {
		return 0.0D;
	}

	public boolean isReturning() {
		return this.entityData.get(DATA_RETURNING);
	}

	private void startReturning() {
		if (!isReturning()) {
			this.entityData.set(DATA_RETURNING, true);
			this.hitEntitiesThisPass.clear();
			this.level().playSound(null, getX(), getY(), getZ(),
					SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.6F, 1.4F);
		}
	}

	@Override
	public void tick() {
		Entity owner = getOwner();

		if (this.level() instanceof ServerLevel) {
			if (this.tickCount > MAX_LIFETIME_TICKS) {
				dropAndDiscard();
				return;
			}

			if (!isReturning()) {
				this.remainingFlightTicks--;
				if (this.remainingFlightTicks <= 0) {
					startReturning();
				}
			} else {
				if (owner == null || !owner.isAlive() || owner.level() != this.level()) {
					dropAndDiscard();
					return;
				}
				Vec3 target = owner.position().add(0.0D, owner.getBbHeight() * 0.6D, 0.0D);
				Vec3 toOwner = target.subtract(this.position());
				double distance = toOwner.length();
				if (distance < 1.5D || this.getBoundingBox().inflate(0.45D).intersects(owner.getBoundingBox())) {
					giveBackToOwner(owner);
					return;
				}
				this.setDeltaMovement(toOwner.normalize().scale(RETURN_SPEED));
			}
		}

		HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
		if (hit.getType() == HitResult.Type.ENTITY) {
			this.onHit(hit);
		} else if (hit.getType() == HitResult.Type.BLOCK) {
			this.onHit(hit);
			if (!this.isRemoved()) {
				this.updateRotation();
				return;
			}
		}

		Vec3 newPos = this.position().add(this.getDeltaMovement());
		this.setPos(newPos);
		this.updateRotation();
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		if (entity == this.getOwner()) {
			return false;
		}
		return super.canHitEntity(entity) && !hitEntitiesThisPass.contains(entity.getUUID());
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		Entity target = result.getEntity();
		Entity owner = this.getOwner();
		if (this.level() instanceof ServerLevel serverLevel) {
			hitEntitiesThisPass.add(target.getUUID());
			target.hurtServer(serverLevel, this.damageSources().thrown(this, owner), this.damage);
			this.level().playSound(null, getX(), getY(), getZ(),
					SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.9F, 1.35F);
		}
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		if (this.level() instanceof ServerLevel serverLevel) {
			Vec3 normal = Vec3.atLowerCornerOf(result.getDirection().getUnitVec3i());
			Vec3 velocity = this.getDeltaMovement();
			double dot = velocity.dot(normal);
			if (dot < 0.0D) {
				this.level().playSound(null, getX(), getY(), getZ(),
						SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.25F, 1.9F);
				this.setPos(result.getLocation().add(normal.scale(0.06D)));

				if (!isReturning() && ricochetCount < MAX_RICOCHETS) {
					ricochetCount++;
					remainingFlightTicks += RICOCHET_BONUS_TICKS;
					hitEntitiesThisPass.clear();
					Vec3 reflected = velocity.subtract(normal.scale(2.0D * dot)).scale(0.95D);
					this.setDeltaMovement(reflected);
					serverLevel.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(),
							3, 0.05D, 0.05D, 0.05D, 0.02D);
				} else if (!isReturning()) {
					startReturning();
				} else {
					dropAndDiscard();
				}
			}
		}
	}

	private void giveBackToOwner(Entity owner) {
		if (owner instanceof Player player) {
			ItemStack stack = getItem().copy();
			InteractionHand hand = offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
			if (player.getAbilities().instabuild) {
				if (player.getItemInHand(hand).isEmpty()) {
					player.setItemInHand(hand, stack);
				}
			} else if (player.getItemInHand(hand).isEmpty()) {
				player.setItemInHand(hand, stack);
			} else if (!player.getInventory().add(stack)) {
				player.drop(stack, false);
			}
			this.level().playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.65F, 1.4F);
		}
		this.discard();
	}

	private void dropAndDiscard() {
		if (this.level() instanceof ServerLevel serverLevel) {
			this.spawnAtLocation(serverLevel, getItem().copy());
		}
		this.discard();
	}
}
