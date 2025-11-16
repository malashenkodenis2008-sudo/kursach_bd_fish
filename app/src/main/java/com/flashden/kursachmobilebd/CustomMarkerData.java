package com.flashden.kursachmobilebd;

import com.google.android.gms.maps.model.LatLng;
import java.io.Serializable;
import java.util.Date;

public class CustomMarkerData implements Serializable {
    private final LatLng position;
    private final String title;
    private final String snippet;
    private final int iconResId;
    private final String iconType;
    private final String documentId; // <-- НОВОЕ ПОЛЕ
    private final Date creationDate; // <-- НОВОЕ ПОЛЕ

    public CustomMarkerData(LatLng position, String title, String snippet, int iconResId, String iconType, String documentId, Date creationDate) {
        this.position = position;
        this.title = title;
        this.snippet = snippet;
        this.iconResId = iconResId;
        this.iconType = iconType;
        this.documentId = documentId;
        this.creationDate = creationDate;
    }

    // Оставим старый конструктор для обратной совместимости при создании
    public CustomMarkerData(LatLng position, String title, String snippet, int iconResId, String iconType) {
        this(position, title, snippet, iconResId, iconType, null, null);
    }


    public LatLng getPosition() {
        return position;
    }

    public String getTitle() {
        return title;
    }

    public String getSnippet() {
        return snippet;
    }

    public int getIconResId() {
        return iconResId;
    }

    public String getIconType() {
        return iconType;
    }

    public String getDocumentId() { return documentId; } // <-- НОВЫЙ GETTER

    public Date getCreationDate() { return creationDate; } // <-- НОВЫЙ GETTER
}