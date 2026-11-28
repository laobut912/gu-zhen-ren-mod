package com.guzhenren.client;

/**
 * Cầu nối an toàn giữa khối dùng chung (Common) và giao diện Client, không nạp class đồ họa trên Dedicated Server.
 */
public final class ClientScreenHelper {
    private static Runnable openRefinementCallback = () -> {};

    private ClientScreenHelper() {}

    public static void setOpenRefinementCallback(Runnable callback) {
        openRefinementCallback = callback;
    }

    public static void openApertureScreenRefinementTab() {
        openRefinementCallback.run();
    }
}
