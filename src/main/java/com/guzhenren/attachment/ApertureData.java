package com.guzhenren.attachment;

import com.guzhenren.api.AptitudeGrade;
import com.guzhenren.api.CultivationRank;
import com.guzhenren.api.GuPath;
import com.guzhenren.api.SubStage;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.data.AssembledKillerMove;
import com.guzhenren.registry.ModDataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.*;

/**
 * Dữ liệu Không Khiếu (Aperture) của người chơi:
 * Quản lý Tư Chất, Cảnh Giới, Chân Nguyên Hải, Ôn Dưỡng Khiếu Bích, Đạo Ngân, Cổ Trùng ký sinh, Túi Nuôi Cổ & Sát Chiêu.
 */
public class ApertureData implements INBTSerializable<CompoundTag> {
    public static final int GU_SLOTS = 8;
    public static final int FEED_POUCH_SLOTS = 6;

    private boolean awakened = false;
    private AptitudeGrade aptitudeGrade = AptitudeGrade.NONE;
    private int aptitudePercent = 0;
    private String extremePhysiqueId = "";

    private CultivationRank rank = CultivationRank.MORTAL;
    private SubStage subStage = SubStage.INITIAL;

    private float currentEssence = 0.0f;
    private float bonusMaxEssence = 0.0f;
    private float wallProgress = 0.0f;      // 0..100% để phá vách đột phá
    private float apertureStress = 0.0f;    // 0..100% áp lực Không Khiếu (100% gây rạn nứt/nổ khiếu!)
    private int liquorBuffTicks = 0;        // Hiệu ứng Tửu Trùng tinh luyện Chân Nguyên cao hơn 1 tiểu cảnh giới
    private int demonicScore = 0;           // Điểm Ma Đạo

    private final EnumMap<GuPath, Integer> daoMarks = new EnumMap<>(GuPath.class);
    private final NonNullList<ItemStack> storedGu = NonNullList.withSize(GU_SLOTS, ItemStack.EMPTY);
    private final NonNullList<ItemStack> feedPouch = NonNullList.withSize(FEED_POUCH_SLOTS, ItemStack.EMPTY);
    private final Set<ResourceLocation> unlockedRecipes = new HashSet<>();
    private final Set<String> imprintedBodyModifiers = new HashSet<>();
    private final List<AssembledKillerMove> killerMoves = new ArrayList<>();
    private int selectedKillerMoveIndex = 0;

    public ApertureData() {
        for (GuPath path : GuPath.values()) {
            daoMarks.put(path, 0);
        }
    }

    // ==================== KHAI KHIẾU & TƯ CHẤT ====================

    public boolean isAwakened() {
        return awakened;
    }

    public void awaken(RandomSource random, AptitudeGrade minFloor) {
        AptitudeGrade rolledGrade = AptitudeGrade.rollNaturalAwakening(random, minFloor);
        awakenWithGrade(rolledGrade, random);
    }

    public void awakenWithGrade(AptitudeGrade grade, RandomSource random) {
        if (grade == AptitudeGrade.NONE) {
            grade = AptitudeGrade.GRADE_D;
        }
        this.awakened = true;
        this.aptitudeGrade = grade;
        this.aptitudePercent = grade.rollPercent(random);
        this.extremePhysiqueId = grade == AptitudeGrade.TEN_EXTREME ? AptitudeGrade.rollExtremePhysique(random) : "";
        this.rank = CultivationRank.RANK_1;
        this.subStage = SubStage.INITIAL;
        this.wallProgress = 0.0f;
        this.apertureStress = 0.0f;
        this.currentEssence = getMaxEssence();
    }

    /**
     * Nâng Tư Chất Không Khiếu (ví dụ nhờ Huyết Lô Cổ!).
     */
    public void increaseAptitudePercent(int delta, RandomSource random) {
        if (!awakened) return;
        this.aptitudePercent = Math.clamp(this.aptitudePercent + delta, 20, 100);
        this.aptitudeGrade = AptitudeGrade.fromPercent(this.aptitudePercent);
        if (this.aptitudeGrade == AptitudeGrade.TEN_EXTREME && this.extremePhysiqueId.isEmpty()) {
            this.extremePhysiqueId = AptitudeGrade.rollExtremePhysique(random);
        }
        this.currentEssence = Math.min(this.currentEssence, getMaxEssence());
    }

    public AptitudeGrade getAptitudeGrade() {
        return aptitudeGrade;
    }

    public int getAptitudePercent() {
        return aptitudePercent;
    }

    public String getExtremePhysiqueId() {
        return extremePhysiqueId;
    }

    // ==================== CẢNH GIỚI & CHÂN NGUYÊN ====================

    public CultivationRank getRank() {
        return rank;
    }

    public void setRank(CultivationRank rank) {
        this.rank = rank;
    }

    public SubStage getSubStage() {
        return subStage;
    }

    public void setSubStage(SubStage subStage) {
        this.subStage = subStage;
    }

    public float getMaxEssence() {
        if (!awakened || rank == CultivationRank.MORTAL) return 0.0f;
        return aptitudePercent + bonusMaxEssence;
    }

    public float getCurrentEssence() {
        return currentEssence;
    }

    public void setCurrentEssence(float value) {
        this.currentEssence = Math.clamp(value, 0.0f, getMaxEssence());
    }

    public void restoreEssence(float amount) {
        setCurrentEssence(this.currentEssence + amount);
    }

    public boolean consumeEssence(float amount) {
        if (currentEssence + 0.001f < amount) {
            return false;
        }
        setCurrentEssence(currentEssence - amount);
        return true;
    }

    /**
     * Tính chi phí Chân Nguyên thực tế khi dùng Cổ Trùng ở một Chuyển nhất định.
     * Nếu Cổ Sư dùng cổ cao hơn Chuyển của mình, tiêu hao tăng gấp bội theo tỷ lệ phẩm chất Chân Nguyên!
     * Ngược lại, Cổ Sư cao chuyển dùng cổ thấp chuyển tốn cực ít Chân Nguyên.
     */
    public float calculateEffectiveEssenceCost(CultivationRank guRank, GuPath guPath, float baseCost) {
        if (!awakened || rank == CultivationRank.MORTAL) return Float.MAX_VALUE;
        float userQuality = rank.getEssenceQualityFactor() * getEffectiveSubStage().getEssencePurityMultiplier();
        float guQuality = Math.max(1.0f, guRank.getEssenceQualityFactor());
        float rankRatio = guQuality / Math.max(0.5f, userQuality);
        float conflictPenalty = computeEssenceConflictPenalty(guPath);
        return Math.max(0.5f, baseCost * rankRatio * conflictPenalty);
    }

    public SubStage getEffectiveSubStage() {
        if (liquorBuffTicks > 0 && !subStage.isPeak()) {
            return subStage.next();
        }
        return subStage;
    }

    public int getLiquorBuffTicks() {
        return liquorBuffTicks;
    }

    public void setLiquorBuffTicks(int ticks) {
        this.liquorBuffTicks = Math.max(0, ticks);
    }

    // ==================== ÔN DƯỠNG KHIẾU BÍCH & ĐỘT PHÁ ====================

    public float getWallProgress() {
        return wallProgress;
    }

    public void setWallProgress(float wallProgress) {
        this.wallProgress = Math.clamp(wallProgress, 0.0f, 100.0f);
    }

    /**
     * Tiêu hao Chân Nguyên cọ rửa Khiếu Bích. Tư chất càng cao tốc độ phá vách càng nhanh;
     * Đinh/Bính Đẳng khi chạm Đỉnh Phong đại cảnh giới sẽ rất tốn sức nếu không có Xá Lợi Cổ / Tửu Trùng.
     */
    public boolean cultivateWall(float essenceToSpend) {
        if (!awakened || rank == CultivationRank.MORTAL) return false;
        if (rank == CultivationRank.RANK_5 && subStage == SubStage.PEAK && wallProgress >= 100.0f) {
            return false;
        }
        float actualSpend = Math.min(currentEssence, essenceToSpend);
        if (actualSpend < 1.0f) return false;
        consumeEssence(actualSpend);

        float difficulty = rank.getLevel() * (subStage.isPeak() ? 2.2f : 1.0f);
        float aptitudeFactor = Math.max(0.35f, aptitudePercent / 60.0f);
        if (liquorBuffTicks > 0) {
            aptitudeFactor *= 1.35f;
        }
        float gain = (actualSpend * 0.45f * aptitudeFactor) / difficulty;
        this.wallProgress = Math.clamp(this.wallProgress + gain, 0.0f, 100.0f);
        // Ôn dưỡng giúp giải tỏa nhẹ áp lực Thập Tuyệt Thể
        this.apertureStress = Math.max(0.0f, this.apertureStress - 1.5f);
        return true;
    }

    /**
     * Thực hiện phá vách đột phá khi wallProgress == 100%.
     */
    public boolean tryBreakthrough() {
        if (!awakened || wallProgress < 99.9f) return false;
        if (rank == CultivationRank.RANK_5 && subStage == SubStage.PEAK) {
            return false;
        }
        if (!subStage.isPeak()) {
            this.subStage = subStage.next();
        } else {
            // Đột phá Đại Cảnh Giới! Kiểm tra trần tư chất nếu không có Bản Mệnh Cổ hỗ trợ
            boolean hasVitalGu = findVitalGuSlot().isPresent();
            if (aptitudeGrade == AptitudeGrade.GRADE_D && rank.getLevel() >= 2 && !hasVitalGu) {
                // Tư chất Đinh Đẳng không có Bản Mệnh Cổ trợ lực bị dội ngược bình cảnh!
                this.wallProgress = 75.0f;
                this.apertureStress = Math.min(100.0f, this.apertureStress + 20.0f);
                return false;
            }
            this.rank = rank.next();
            this.subStage = SubStage.INITIAL;
        }
        this.wallProgress = 0.0f;
        this.apertureStress = Math.max(0.0f, this.apertureStress - 35.0f);
        this.currentEssence = getMaxEssence();
        return true;
    }

    /**
     * Đột phá tức thì 1 tiểu cảnh giới (dành cho Xá Lợi Cổ).
     */
    public boolean instantMinorBreakthrough(CultivationRank targetRank) {
        if (!awakened || this.rank != targetRank || this.subStage.isPeak()) {
            return false;
        }
        this.subStage = this.subStage.next();
        this.wallProgress = 0.0f;
        this.currentEssence = getMaxEssence();
        return true;
    }

    // ==================== ÁP LỰC KHÔNG KHIẾU & ĐẠO NGÂN ====================

    public float getApertureStress() {
        return apertureStress;
    }

    public void addApertureStress(float delta) {
        this.apertureStress = Math.clamp(this.apertureStress + delta, 0.0f, 100.0f);
    }

    public int getDaoMarks(GuPath path) {
        return daoMarks.getOrDefault(path, 0);
    }

    public void addDaoMarks(GuPath path, int delta) {
        int current = getDaoMarks(path);
        daoMarks.put(path, Math.max(0, current + delta));
    }

    public Map<GuPath, Integer> getAllDaoMarks() {
        return Collections.unmodifiableMap(daoMarks);
    }

    /**
     * Cộng hưởng & Bài xích Đạo Ngân:
     * Đạo Ngân cùng Lưu Phái tăng +1.2% uy lực mỗi điểm (tối đa +120% ở Phàm Cảnh);
     * Đạo Ngân khác Lưu Phái (có tính bài xích) làm giảm hiệu suất.
     */
    public float computePathPowerMultiplier(GuPath path) {
        int sameMarks = getDaoMarks(path);
        float bonus = Math.min(1.2f, sameMarks * 0.012f);
        if (!path.conflictsWithOtherPaths()) {
            return 1.0f + bonus;
        }
        int conflictingMarks = 0;
        for (Map.Entry<GuPath, Integer> entry : daoMarks.entrySet()) {
            if (entry.getKey() != path && entry.getKey().conflictsWithOtherPaths()) {
                conflictingMarks += entry.getValue();
            }
        }
        float penalty = Math.min(0.45f, Math.max(0, conflictingMarks - sameMarks) * 0.008f);
        return Math.max(0.55f, 1.0f + bonus - penalty);
    }

    public float computeEssenceConflictPenalty(GuPath path) {
        if (!path.conflictsWithOtherPaths()) return 1.0f;
        int sameMarks = getDaoMarks(path);
        int otherMarks = 0;
        for (Map.Entry<GuPath, Integer> entry : daoMarks.entrySet()) {
            if (entry.getKey() != path && entry.getKey().conflictsWithOtherPaths()) {
                otherMarks += entry.getValue();
            }
        }
        if (otherMarks <= sameMarks) return 1.0f;
        return 1.0f + Math.min(0.75f, (otherMarks - sameMarks) * 0.01f);
    }

    public int getDemonicScore() {
        return demonicScore;
    }

    public void addDemonicScore(int delta) {
        this.demonicScore = Math.max(0, this.demonicScore + delta);
    }

    // ==================== CỔ TRÙNG KÝ SINH & BẢN MỆNH CỔ ====================

    public NonNullList<ItemStack> getStoredGu() {
        return storedGu;
    }

    public NonNullList<ItemStack> getFeedPouch() {
        return feedPouch;
    }

    public int countStoredGu() {
        int count = 0;
        for (ItemStack stack : storedGu) {
            if (!stack.isEmpty()) count++;
        }
        return count;
    }

    public OptionalInt findVitalGuSlot() {
        for (int i = 0; i < storedGu.size(); i++) {
            ItemStack stack = storedGu.get(i);
            if (!stack.isEmpty()) {
                GuInstanceData inst = stack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                if (inst.vitalGu()) {
                    return OptionalInt.of(i);
                }
            }
        }
        return OptionalInt.empty();
    }

    public boolean bindVitalGu(int slot) {
        if (slot < 0 || slot >= storedGu.size()) return false;
        ItemStack target = storedGu.get(slot);
        if (target.isEmpty()) return false;
        GuInstanceData targetData = target.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        if (!targetData.isFullyRefined()) return false;

        // Xóa cờ Bản Mệnh cũ nếu chưa có hoặc chuyển đổi khi thăng cấp hợp luyện
        for (int i = 0; i < storedGu.size(); i++) {
            ItemStack s = storedGu.get(i);
            if (!s.isEmpty()) {
                GuInstanceData d = s.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                s.set(ModDataComponents.GU_INSTANCE, d.withVital(i == slot));
            }
        }
        return true;
    }

    // ==================== CỔ PHƯƠNG & SÁT CHIÊU ====================

    public Set<ResourceLocation> getUnlockedRecipes() {
        return unlockedRecipes;
    }

    public boolean unlockRecipe(ResourceLocation id) {
        return unlockedRecipes.add(id);
    }

    public List<AssembledKillerMove> getKillerMoves() {
        return killerMoves;
    }

    public int getSelectedKillerMoveIndex() {
        return selectedKillerMoveIndex;
    }

    public void setSelectedKillerMoveIndex(int idx) {
        if (killerMoves.isEmpty()) {
            this.selectedKillerMoveIndex = 0;
        } else {
            this.selectedKillerMoveIndex = Math.floorMod(idx, killerMoves.size());
        }
    }

    public void addOrReplaceKillerMove(AssembledKillerMove move) {
        if (killerMoves.size() < 3) {
            killerMoves.add(move);
            selectedKillerMoveIndex = killerMoves.size() - 1;
        } else {
            int idx = Math.clamp(selectedKillerMoveIndex, 0, 2);
            killerMoves.set(idx, move);
        }
    }

    public void removeKillerMove(int index) {
        if (index >= 0 && index < killerMoves.size()) {
            killerMoves.remove(index);
            if (selectedKillerMoveIndex >= killerMoves.size()) {
                selectedKillerMoveIndex = Math.max(0, killerMoves.size() - 1);
            }
        }
    }

    // ==================== LƯU TRỮ NBT ====================

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Awakened", awakened);
        tag.putString("AptitudeGrade", aptitudeGrade.getSerializedName());
        tag.putInt("AptitudePercent", aptitudePercent);
        tag.putString("ExtremePhysique", extremePhysiqueId);
        tag.putString("Rank", rank.getSerializedName());
        tag.putString("SubStage", subStage.getSerializedName());
        tag.putFloat("CurrentEssence", currentEssence);
        tag.putFloat("BonusMaxEssence", bonusMaxEssence);
        tag.putFloat("WallProgress", wallProgress);
        tag.putFloat("ApertureStress", apertureStress);
        tag.putInt("LiquorBuffTicks", liquorBuffTicks);
        tag.putInt("DemonicScore", demonicScore);

        CompoundTag daoTag = new CompoundTag();
        for (Map.Entry<GuPath, Integer> entry : daoMarks.entrySet()) {
            if (entry.getValue() > 0) {
                daoTag.putInt(entry.getKey().getSerializedName(), entry.getValue());
            }
        }
        tag.put("DaoMarks", daoTag);

        CompoundTag guInvTag = new CompoundTag();
        ContainerHelper.saveAllItems(guInvTag, storedGu, provider);
        tag.put("StoredGu", guInvTag);

        CompoundTag feedTag = new CompoundTag();
        ContainerHelper.saveAllItems(feedTag, feedPouch, provider);
        tag.put("FeedPouch", feedTag);

        ListTag recipeList = new ListTag();
        for (ResourceLocation rl : unlockedRecipes) {
            recipeList.add(StringTag.valueOf(rl.toString()));
        }
        tag.put("UnlockedRecipes", recipeList);

        ListTag bodyModList = new ListTag();
        for (String mod : imprintedBodyModifiers) {
            bodyModList.add(StringTag.valueOf(mod));
        }
        tag.put("ImprintedBodyModifiers", bodyModList);

        ListTag moveList = new ListTag();
        for (AssembledKillerMove move : killerMoves) {
            moveList.add(move.save());
        }
        tag.put("KillerMoves", moveList);
        tag.putInt("SelectedKillerMove", selectedKillerMoveIndex);

        return tag;
    }

    public boolean hasBodyModifier(String id) {
        return imprintedBodyModifiers.contains(id);
    }

    public void addBodyModifier(String id) {
        imprintedBodyModifiers.add(id);
    }

    public Set<String> getImprintedBodyModifiers() {
        return Collections.unmodifiableSet(imprintedBodyModifiers);
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        this.awakened = tag.getBoolean("Awakened");
        this.aptitudeGrade = AptitudeGrade.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, StringTag.valueOf(tag.getString("AptitudeGrade")))
                .result().orElse(AptitudeGrade.NONE);
        this.aptitudePercent = tag.getInt("AptitudePercent");
        this.extremePhysiqueId = tag.getString("ExtremePhysique");
        this.rank = CultivationRank.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, StringTag.valueOf(tag.getString("Rank")))
                .result().orElse(CultivationRank.MORTAL);
        this.subStage = SubStage.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, StringTag.valueOf(tag.getString("SubStage")))
                .result().orElse(SubStage.INITIAL);
        this.currentEssence = tag.getFloat("CurrentEssence");
        this.bonusMaxEssence = tag.getFloat("BonusMaxEssence");
        this.wallProgress = tag.getFloat("WallProgress");
        this.apertureStress = tag.getFloat("ApertureStress");
        this.liquorBuffTicks = tag.getInt("LiquorBuffTicks");
        this.demonicScore = tag.getInt("DemonicScore");

        for (GuPath path : GuPath.values()) {
            daoMarks.put(path, 0);
        }
        if (tag.contains("DaoMarks", Tag.TAG_COMPOUND)) {
            CompoundTag daoTag = tag.getCompound("DaoMarks");
            for (GuPath path : GuPath.values()) {
                if (daoTag.contains(path.getSerializedName())) {
                    daoMarks.put(path, daoTag.getInt(path.getSerializedName()));
                }
            }
        }

        Collections.fill(storedGu, ItemStack.EMPTY);
        if (tag.contains("StoredGu", Tag.TAG_COMPOUND)) {
            ContainerHelper.loadAllItems(tag.getCompound("StoredGu"), storedGu, provider);
        }

        Collections.fill(feedPouch, ItemStack.EMPTY);
        if (tag.contains("FeedPouch", Tag.TAG_COMPOUND)) {
            ContainerHelper.loadAllItems(tag.getCompound("FeedPouch"), feedPouch, provider);
        }

        unlockedRecipes.clear();
        if (tag.contains("UnlockedRecipes", Tag.TAG_LIST)) {
            ListTag list = tag.getList("UnlockedRecipes", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                ResourceLocation rl = ResourceLocation.tryParse(list.getString(i));
                if (rl != null) unlockedRecipes.add(rl);
            }
        }

        imprintedBodyModifiers.clear();
        if (tag.contains("ImprintedBodyModifiers", Tag.TAG_LIST)) {
            ListTag list = tag.getList("ImprintedBodyModifiers", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                imprintedBodyModifiers.add(list.getString(i));
            }
        }

        killerMoves.clear();
        if (tag.contains("KillerMoves", Tag.TAG_LIST)) {
            ListTag list = tag.getList("KillerMoves", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                killerMoves.add(AssembledKillerMove.load(list.getCompound(i)));
            }
        }
        this.selectedKillerMoveIndex = tag.getInt("SelectedKillerMove");
    }
}
