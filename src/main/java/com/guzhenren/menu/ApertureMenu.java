package com.guzhenren.menu;

import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.network.ModNetworking;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModMenus;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Container Menu thực thụ cho Nội Thị Không Khiếu:
 * Cho phép Kéo-Thả (Drag & Drop) và Shift-Click trực tiếp giữa Hành trang người chơi,
 * 8 Ô Cổ Trùng lơ lửng trong Chân Nguyên Hải và 6 Ô Túi Nuôi Cổ Tự Động.
 */
public class ApertureMenu extends AbstractContainerMenu {
    /*
     * Bố cục chuẩn pixel cho bảng 320 x 228 (viền 7px, nội dung an toàn trong [10, 310] x [10, 219]):
     *  - Nửa trên (y 10..126): Cầu Không Khiếu r=46 tâm (62,66) | cột giữa x>=118 | cột nút x 222..310
     *  - Kim tuyến phân cách y=129
     *  - Nửa dưới: Đạo Ngân [10..75] | Hành trang 9x18 [79..241] | Chân Nguyên [245..310]
     * Toạ độ dưới đây là góc trên-trái của item 16x16 (khung slot 18x18 vẽ ở -1,-1).
     */
    public static final int SPHERE_CENTER_X = 62;
    public static final int SPHERE_CENTER_Y = 66;
    public static final int SPHERE_ORBIT_RADIUS = 29;

    public static final int FEED_GRID_X = 120;
    public static final int FEED_GRID_Y = 84;
    public static final int FEED_SPACING = 18;

    public static final int PLAYER_INV_X = 80;
    public static final int PLAYER_INV_Y = 144;
    public static final int HOTBAR_Y = 202;

    private final Player player;
    private final ApertureData aperture;
    private int activeTab;

    public ApertureMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, extraData != null ? extraData.readVarInt() : 0);
    }

    public ApertureMenu(int containerId, Inventory playerInventory, int initialTab) {
        super(ModMenus.APERTURE_MENU.get(), containerId);
        this.player = playerInventory.player;
        this.aperture = ModAttachments.getAperture(this.player);
        this.activeTab = Math.clamp(initialTab, 0, 2);

        Container guContainer = createListBackedContainer(aperture.getStoredGu(), 1, true);
        Container feedContainer = createListBackedContainer(aperture.getFeedPouch(), 64, false);

        // 1. Ô Cổ Trùng #0 (Tâm Không Khiếu) + Ô #1..7 (Vòng Thất Tinh xoay quanh Chân Nguyên Hải)
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            int sx = getGuSlotX(i);
            int sy = getGuSlotY(i);
            this.addSlot(new Slot(guContainer, i, sx, sy) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return aperture.isAwakened() && stack.getItem() instanceof GuWormItem;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }

                @Override
                public boolean mayPickup(Player p) {
                    ItemStack st = getItem();
                    if (st.isEmpty()) return false;
                    return !st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).vitalGu();
                }

                @Override
                public boolean isActive() {
                    return activeTab == 0;
                }
            });
        }

        // 2. 6 Ô Túi Nuôi Cổ Tự Động (lưới 3x2 ở cột giữa)
        for (int i = 0; i < ApertureData.FEED_POUCH_SLOTS; i++) {
            int col = i % 3;
            int row = i / 3;
            this.addSlot(new Slot(feedContainer, i, FEED_GRID_X + col * FEED_SPACING, FEED_GRID_Y + row * FEED_SPACING) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return !(stack.getItem() instanceof GuWormItem);
                }

                @Override
                public boolean isActive() {
                    return activeTab == 0;
                }
            });
        }

        // 3. 27 Ô Hành Trang Chính của Người Chơi (luôn hiển thị ở nửa dưới)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, PLAYER_INV_X + col * 18, PLAYER_INV_Y + row * 18));
            }
        }

        // 4. 9 Ô Thanh Hotbar của Người Chơi
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, PLAYER_INV_X + col * 18, HOTBAR_Y));
        }
    }

    public static int getGuSlotX(int slotIndex) {
        if (slotIndex == 0) {
            return SPHERE_CENTER_X - 8;
        }
        float angle = -((float) Math.PI / 2f) + (slotIndex - 1) * ((float) Math.PI * 2f / 7f);
        return SPHERE_CENTER_X + Math.round(Mth.cos(angle) * SPHERE_ORBIT_RADIUS) - 8;
    }

    public static int getGuSlotY(int slotIndex) {
        if (slotIndex == 0) {
            return SPHERE_CENTER_Y - 8;
        }
        float angle = -((float) Math.PI / 2f) + (slotIndex - 1) * ((float) Math.PI * 2f / 7f);
        return SPHERE_CENTER_Y + Math.round(Mth.sin(angle) * SPHERE_ORBIT_RADIUS) - 8;
    }

    public int getActiveTab() {
        return activeTab;
    }

    public void setActiveTab(int tab) {
        this.activeTab = Math.clamp(tab, 0, 2);
    }

    @Override
    public boolean clickMenuButton(Player pPlayer, int id) {
        if (id >= 0 && id <= 2) {
            this.activeTab = id;
            this.broadcastChanges();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player pPlayer, int index) {
        Slot sourceSlot = this.slots.get(index);
        if (sourceSlot == null || !sourceSlot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack copyStack = sourceStack.copy();

        final int guEnd = ApertureData.GU_SLOTS; // 8
        final int feedEnd = guEnd + ApertureData.FEED_POUCH_SLOTS; // 14
        final int playerInvEnd = this.slots.size(); // 50

        if (index < feedEnd) {
            // Chuyển từ Không Khiếu hoặc Túi Nuôi Cổ -> Hành trang người chơi
            if (!sourceSlot.mayPickup(pPlayer)) {
                return ItemStack.EMPTY;
            }
            if (!this.moveItemStackTo(sourceStack, feedEnd, playerInvEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Chuyển từ Hành trang người chơi -> Không Khiếu (nếu là Cổ Trùng) hoặc Túi Nuôi Cổ (nếu là thức ăn/nguyên liệu)
            if (activeTab != 0) {
                return ItemStack.EMPTY;
            }
            if (sourceStack.getItem() instanceof GuWormItem) {
                if (!aperture.isAwakened() || !this.moveItemStackTo(sourceStack, 0, guEnd, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (!this.moveItemStackTo(sourceStack, guEnd, feedEnd, false)) {
                    return ItemStack.EMPTY;
                }
            }
        }

        if (sourceStack.isEmpty()) {
            sourceSlot.setByPlayer(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        return copyStack;
    }

    @Override
    public boolean stillValid(Player pPlayer) {
        return pPlayer.isAlive();
    }

    private Container createListBackedContainer(NonNullList<ItemStack> backingList, int maxStack, boolean isGuStorage) {
        return new Container() {
            @Override
            public int getContainerSize() {
                return backingList.size();
            }

            @Override
            public boolean isEmpty() {
                for (ItemStack s : backingList) {
                    if (!s.isEmpty()) return false;
                }
                return true;
            }

            @Override
            public ItemStack getItem(int slot) {
                return slot >= 0 && slot < backingList.size() ? backingList.get(slot) : ItemStack.EMPTY;
            }

            @Override
            public ItemStack removeItem(int slot, int amount) {
                if (slot < 0 || slot >= backingList.size() || backingList.get(slot).isEmpty() || amount <= 0) {
                    return ItemStack.EMPTY;
                }
                ItemStack result = backingList.get(slot).split(amount);
                setChanged();
                return result;
            }

            @Override
            public ItemStack removeItemNoUpdate(int slot) {
                if (slot < 0 || slot >= backingList.size()) return ItemStack.EMPTY;
                ItemStack prev = backingList.get(slot);
                backingList.set(slot, ItemStack.EMPTY);
                return prev;
            }

            @Override
            public void setItem(int slot, ItemStack stack) {
                if (slot >= 0 && slot < backingList.size()) {
                    backingList.set(slot, stack);
                    if (stack.getCount() > getMaxStackSize()) {
                        stack.setCount(getMaxStackSize());
                    }
                    setChanged();
                }
            }

            @Override
            public int getMaxStackSize() {
                return maxStack;
            }

            @Override
            public void setChanged() {
                if (player instanceof ServerPlayer serverPlayer) {
                    if (isGuStorage && aperture.isAwakened() && aperture.findVitalGuSlot().isEmpty()) {
                        for (int i = 0; i < backingList.size(); i++) {
                            ItemStack st = backingList.get(i);
                            if (!st.isEmpty() && st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).isFullyRefined()) {
                                aperture.bindVitalGu(i);
                                serverPlayer.sendSystemMessage(Component.translatable("message.guzhenren.vital_gu_auto_bound", st.getHoverName()));
                                break;
                            }
                        }
                    }
                    ModNetworking.syncAperture(serverPlayer);
                }
            }

            @Override
            public boolean stillValid(Player p) {
                return p.isAlive();
            }

            @Override
            public void clearContent() {
                for (int i = 0; i < backingList.size(); i++) {
                    backingList.set(i, ItemStack.EMPTY);
                }
                setChanged();
            }
        };
    }
}
