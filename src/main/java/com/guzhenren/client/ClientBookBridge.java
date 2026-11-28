package com.guzhenren.client;

public final class ClientBookBridge {
    private static Runnable openBookAction = () -> {};

    private ClientBookBridge() {}

    public static void setOpenBookAction(Runnable action) {
        openBookAction = action;
    }

    public static void openFallbackBook() {
        openBookAction.run();
    }
}
