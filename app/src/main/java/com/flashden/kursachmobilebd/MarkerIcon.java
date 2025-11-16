package com.flashden.kursachmobilebd;

public class MarkerIcon {
    private final String name;
    private final int iconResId;

    public MarkerIcon(String name, int iconResId) {
        this.name = name;
        this.iconResId = iconResId;
    }

    public String getName() {
        return name;
    }

    public int getIconResId() {
        return iconResId;
    }
}