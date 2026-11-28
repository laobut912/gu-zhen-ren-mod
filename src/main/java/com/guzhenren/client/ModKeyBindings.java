package com.guzhenren.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * Hệ thống phím tắt điều khiển Cổ Sư trên Client.
 */
public final class ModKeyBindings {
    public static final String CATEGORY = "key.categories.guzhenren";

    public static final KeyMapping OPEN_APERTURE = new KeyMapping(
            "key.guzhenren.open_aperture",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            CATEGORY
    );

    public static final KeyMapping CULTIVATE_WALL = new KeyMapping(
            "key.guzhenren.cultivate_wall",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            CATEGORY
    );

    public static final KeyMapping CAST_KILLER_MOVE = new KeyMapping(
            "key.guzhenren.cast_killer_move",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY
    );

    public static final KeyMapping CYCLE_KILLER_MOVE = new KeyMapping(
            "key.guzhenren.cycle_killer_move",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            CATEGORY
    );

    public static final KeyMapping CAST_GU_1 = new KeyMapping(
            "key.guzhenren.cast_gu_1",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            CATEGORY
    );

    public static final KeyMapping CAST_GU_2 = new KeyMapping(
            "key.guzhenren.cast_gu_2",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_X,
            CATEGORY
    );

    public static final KeyMapping CAST_GU_3 = new KeyMapping(
            "key.guzhenren.cast_gu_3",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            CATEGORY
    );

    public static final KeyMapping CAST_GU_4 = new KeyMapping(
            "key.guzhenren.cast_gu_4",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            CATEGORY
    );

    private ModKeyBindings() {}
}
