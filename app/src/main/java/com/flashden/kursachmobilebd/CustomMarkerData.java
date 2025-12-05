package com.flashden.kursachmobilebd;

import org.osmdroid.util.GeoPoint;
import java.io.Serializable;
import java.util.Date;

public class CustomMarkerData implements Serializable {
    // Храним координаты как double, чтобы не зависеть от библиотек при сериализации
    private final double latitude;
    private final double longitude;

    private final String title;
    private final String snippet;
    private final int iconResId;
    private final String iconType;
    private final String documentId;
    private final Date creationDate;

    // Конструктор, принимающий GeoPoint (OSM)
    public CustomMarkerData(GeoPoint position, String title, String snippet, int iconResId, String iconType, String documentId, Date creationDate) {
        this.latitude = position.getLatitude();
        this.longitude = position.getLongitude();
        this.title = title;
        this.snippet = snippet;
        this.iconResId = iconResId;
        this.iconType = iconType;
        this.documentId = documentId;
        this.creationDate = creationDate;
    }

    // Упрощенный конструктор
    public CustomMarkerData(GeoPoint position, String title, String snippet, int iconResId, String iconType) {
        this(position, title, snippet, iconResId, iconType, null, null);
    }

    // Метод возвращает GeoPoint для использования в OSM
    public GeoPoint getPosition() {
        return new GeoPoint(latitude, longitude);
    }

    public String getTitle() { return title; }
    public String getSnippet() { return snippet; }
    public int getIconResId() { return iconResId; }
    public String getIconType() { return iconType; }
    public String getDocumentId() { return documentId; }
    public Date getCreationDate() { return creationDate; }
}