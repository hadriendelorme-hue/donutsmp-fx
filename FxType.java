package com.donutfx;

public enum FxType {
    DONATION("DONATION RECEIVED", 0xFFD700, 0xFF8C00),
    SALE("AUCTION SOLD", 0x3DFF7A, 0x0B8F3A),
    ORDER("ORDER DELIVERED", 0x4DB8FF, 0x1E4FD8);

    public final String title;
    public final int color;
    public final int dark;

    FxType(String title, int color, int dark) {
        this.title = title;
        this.color = color;
        this.dark = dark;
    }
}
