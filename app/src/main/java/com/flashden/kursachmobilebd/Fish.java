package com.flashden.kursachmobilebd;

public class Fish {
    private final String name;
    private final int imageResId;

    // Конструктор теперь принимает int
    public Fish(String name, int imageResId) {
        this.name = name;
        this.imageResId = imageResId;
    }

    public String getName() {
        return name;
    }

    // Метод теперь возвращает int
    public int getImageResId() {
        return imageResId;
    }
}