package com.flashden.kursachmobilebd;

// Простой класс для хранения данных о приманке
public class Lure {
    private final String name;
    private final int imageResId;

    public Lure(String name, int imageResId) {
        this.name = name;
        this.imageResId = imageResId;
    }

    public String getName() {
        return name;
    }

    public int getImageResId() {
        return imageResId;
    }
}