package com.guzhenren.content.entity;

import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * Cổ Trùng Hoang Dã (Wild Gu Entity):
 * Bay lơ lửng phát sáng ngoài tự nhiên; Cổ Sư chuột phải để thu phục (nhận Cổ Hoang Dã cần luyện hóa 0%).
 */
public class WildGuEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> DATA_GU_STACK =
            SynchedEntityData.defineId(WildGuEntity.class, EntityDataSerializers.ITEM_STACK);

    private static final List<Supplier<GuWormItem>> COMMON_WILD_POOL = List.of(
            ModItems.MOONLIGHT_GU,
            ModItems.BLACK_BOAR_GU,
            ModItems.WHITE_BOAR_GU,
            ModItems.BLOOD_MARK_GU,
            ModItems.GALE_WHEEL_GU,
            ModItems.VITALITY_LEAF_GU,
            ModItems.FIRE_SEED_GU,
            ModItems.FROST_BREATH_GU,
            ModItems.LIQUOR_WORM_GU,
            ModItems.WOLF_ENSLAVEMENT_GU,
            ModItems.HOPE_GU,
            ModItems.WHITE_JADE_GU,
            ModItems.MOON_SHADOW_GU,
            ModItems.WHIRLING_MOON_GU,
            ModItems.BLOOD_BLADE_GU,
            ModItems.BROWN_BEAR_STRENGTH_GU,
            ModItems.EARTH_HEARING_EAR_GRASS_GU,
            ModItems.SPIRIT_FLASH_GU
    );

    private int lifeTicks = 0;
    private float wanderAngle = 0.0f;

    public WildGuEntity(EntityType<? extends WildGuEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
        this.wanderAngle = level.random.nextFloat() * Mth.TWO_PI;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_GU_STACK, new ItemStack(ModItems.MOONLIGHT_GU.get()));
    }

    public ItemStack getGuStack() {
        ItemStack st = this.entityData.get(DATA_GU_STACK);
        return st.isEmpty() ? new ItemStack(ModItems.MOONLIGHT_GU.get()) : st;
    }

    public void setGuStack(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        copy.set(ModDataComponents.GU_INSTANCE, GuInstanceData.WILD_CAPTURED);
        this.entityData.set(DATA_GU_STACK, copy);
    }

    public void rollRandomWildGu() {
        GuWormItem picked = COMMON_WILD_POOL.get(this.random.nextInt(COMMON_WILD_POOL.size())).get();
        setGuStack(new ItemStack(picked));
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;

        if (!this.level().isClientSide && lifeTicks > 3600) {
            this.discard();
            return;
        }

        // Bay lượn nhẹ nhàng trên không
        wanderAngle += (this.random.nextFloat() - 0.5f) * 0.25f;
        double targetVx = Mth.cos(wanderAngle) * 0.045;
        double targetVz = Mth.sin(wanderAngle) * 0.045;
        double bobVy = Mth.sin((this.tickCount + this.getId()) * 0.12f) * 0.025;

        // Giữ độ cao cách mặt đất 1.0 - 2.5 block
        if (!this.level().getBlockState(this.blockPosition().below()).isAir()) {
            bobVy += 0.03;
        } else if (this.level().getBlockState(this.blockPosition().below(3)).isAir()) {
            bobVy -= 0.025;
        }

        Vec3 vel = this.getDeltaMovement().scale(0.8).add(targetVx * 0.25, bobVy, targetVz * 0.25);
        this.setDeltaMovement(vel);
        this.move(MoverType.SELF, this.getDeltaMovement());

        if (this.level().isClientSide && this.tickCount % 5 == 0) {
            this.level().addParticle(ParticleTypes.END_ROD,
                    this.getX() + (this.random.nextDouble() - 0.5) * 0.35,
                    this.getY() + 0.35 + (this.random.nextDouble() - 0.5) * 0.25,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 0.35,
                    0.0, 0.02, 0.0);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(this.level() instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        return captureBy(serverPlayer, serverLevel) ? InteractionResult.CONSUME : InteractionResult.SUCCESS;
    }

    public boolean captureBy(ServerPlayer player, ServerLevel level) {
        ItemStack guStack = getGuStack().copy();
        guStack.set(ModDataComponents.GU_INSTANCE, GuInstanceData.WILD_CAPTURED);

        ApertureData ap = ModAttachments.getAperture(player);
        int guRank = (guStack.getItem() instanceof GuWormItem gu) ? gu.getDefaultRank().getLevel() : 1;
        float chance;
        if (!ap.isAwakened()) {
            chance = guStack.is(ModItems.HOPE_GU.get()) ? 1.0f : 0.45f;
        } else if (ap.getRank().getLevel() >= guRank) {
            chance = 1.0f;
        } else {
            chance = 0.60f;
        }

        if (level.random.nextFloat() <= chance) {
            if (!player.getInventory().add(guStack)) {
                player.drop(guStack, false);
            }
            level.playSound(null, this.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, 1.35f);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.3, this.getZ(), 14, 0.3, 0.3, 0.3, 0.05);
            player.displayClientMessage(Component.translatable("message.guzhenren.wild_gu_captured", guStack.getHoverName()), true);
            this.discard();
            return true;
        } else {
            // Cổ hoang dã vùng vẫy bay né sang hướng khác
            Vec3 flee = this.position().subtract(player.position()).normalize().scale(0.55);
            this.setDeltaMovement(flee.x, 0.32, flee.z);
            level.playSound(null, this.blockPosition(), SoundEvents.BEE_HURT, SoundSource.NEUTRAL, 0.8f, 1.5f);
            level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.3, this.getZ(), 8, 0.2, 0.2, 0.2, 0.04);
            player.displayClientMessage(Component.translatable("message.guzhenren.wild_gu_escaped"), true);
            return false;
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("GuStack")) {
            ItemStack.parse(this.registryAccess(), tag.getCompound("GuStack")).ifPresent(this::setGuStack);
        }
        this.lifeTicks = tag.getInt("LifeTicks");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ItemStack st = getGuStack();
        if (!st.isEmpty()) {
            tag.put("GuStack", st.save(this.registryAccess()));
        }
        tag.putInt("LifeTicks", this.lifeTicks);
    }
}
