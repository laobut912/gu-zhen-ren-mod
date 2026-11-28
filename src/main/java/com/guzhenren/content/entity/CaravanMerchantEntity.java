package com.guzhenren.content.entity;

import com.guzhenren.component.GuInstanceData;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Thương Nhân Cổ Sư (Caravan Gu Master Merchant):
 * Du hành trong thế giới mở, giao dịch Cổ Tài, Cổ Trùng, Cổ Phương Trúc Giản và Xá Lợi Cổ bằng Nguyên Thạch.
 */
public class CaravanMerchantEntity extends AbstractVillager {
    public CaravanMerchantEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(2, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.55));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0f));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isAlive() && !this.isTrading() && !this.isBaby()) {
            if (!this.level().isClientSide) {
                this.setTradingPlayer(player);
                this.openTradingScreen(player, Component.translatable("entity.guzhenren.caravan_merchant"), 1);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = this.getOffers();
        Item stone = ModItems.PRIMEVAL_STONE.get();

        // 1. Đổi tiền tệ khoáng sản -> Nguyên Thạch
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(stone, 3), 16, 2, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(Items.GOLD_INGOT, 2), new ItemStack(stone, 3), 16, 2, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(Items.DIAMOND, 1), new ItemStack(stone, 8), 12, 4, 0.05f));

        // 2. Cổ Tài nuôi cổ & hợp luyện
        offers.add(new MerchantOffer(new ItemCost(stone, 2), new ItemStack(ModItems.MOON_ORCHID_PETAL.get(), 4), 16, 2, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(stone, 2), new ItemStack(ModItems.FINE_WINE.get(), 2), 16, 2, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(stone, 3), new ItemStack(ModItems.BLOOD_ESSENCE.get(), 3), 16, 2, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(stone, 3), new ItemStack(ModItems.BEAST_TENDON.get(), 3), 16, 2, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(stone, 6), new ItemStack(ModItems.GU_RECIPE_SCROLL.get(), 1), 8, 5, 0.05f));

        // 3. Cổ Trùng cơ bản & phụ trợ
        offers.add(new MerchantOffer(new ItemCost(stone, 4), wildStack(ModItems.HOPE_GU.get()), 4, 5, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(stone, 5), wildStack(ModItems.LIQUOR_WORM_GU.get()), 4, 5, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(stone, 6), wildStack(ModItems.MOONLIGHT_GU.get()), 4, 5, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(stone, 8), wildStack(ModItems.VITALITY_LEAF_GU.get()), 4, 5, 0.05f));

        // 4. Xá Lợi Cổ (Thanh Đồng -> Hoàng Kim)
        offers.add(new MerchantOffer(new ItemCost(stone, 12), tamedStack(ModItems.BRONZE_RELIC_GU.get()), 3, 8, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(stone, 24), tamedStack(ModItems.RED_STEEL_RELIC_GU.get()), 2, 10, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(stone, 40), tamedStack(ModItems.WHITE_SILVER_RELIC_GU.get()), 2, 12, 0.05f));
        offers.add(new MerchantOffer(new ItemCost(stone, 64), tamedStack(ModItems.YELLOW_GOLD_RELIC_GU.get()), 1, 15, 0.05f));
    }

    private static ItemStack wildStack(Item item) {
        ItemStack st = new ItemStack(item);
        st.set(ModDataComponents.GU_INSTANCE, GuInstanceData.WILD_CAPTURED);
        return st;
    }

    private static ItemStack tamedStack(Item item) {
        ItemStack st = new ItemStack(item);
        st.set(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        return st;
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        // Không cần XP nông dân vanilla
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    @Nullable
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WANDERING_TRADER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WANDERING_TRADER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WANDERING_TRADER_DEATH;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean isYesSound) {
        return isYesSound ? SoundEvents.WANDERING_TRADER_YES : SoundEvents.WANDERING_TRADER_NO;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.WANDERING_TRADER_YES;
    }
}
