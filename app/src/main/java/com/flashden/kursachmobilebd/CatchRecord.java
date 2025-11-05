package com.flashden.kursachmobilebd;

import com.google.firebase.firestore.PropertyName;
import java.io.Serializable; // <-- ДОБАВИТЬ
import java.util.Date;

public class CatchRecord implements Serializable { // <-- ДОБАВИТЬ Serializable

    @PropertyName("image_url")
    private String imageUrl;

    @PropertyName("Type_of_fish")
    private String species;

    @PropertyName("Place")
    private String place;

    @PropertyName("Weight")
    private Double weight;

    @PropertyName("Long")
    private Double length;

    @PropertyName("Date_of_capture")
    private Date dateOfCapture;

    // ----- НОВЫЕ ПОЛЯ -----
    @PropertyName("Bait")
    private String bait;

    @PropertyName("Notes")
    private String notes;
    // -----------------------


    public CatchRecord() {}

    @PropertyName("image_url")
    public String getImageUrl() {
        return imageUrl;
    }

    @PropertyName("image_url")
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    @PropertyName("Type_of_fish")
    public String getSpecies() {
        return species;
    }

    @PropertyName("Type_of_fish")
    public void setSpecies(String species) {
        this.species = species;
    }

    @PropertyName("Place")
    public String getPlace() {
        return place;
    }

    @PropertyName("Place")
    public void setPlace(String place) {
        this.place = place;
    }

    @PropertyName("Weight")
    public Double getWeight() {
        return weight != null ? weight : 0.0;
    }

    @PropertyName("Weight")
    public void setWeight(Double weight) {
        this.weight = weight;
    }

    @PropertyName("Long")
    public Double getLength() {
        return length != null ? length : 0.0;
    }

    @PropertyName("Long")
    public void setLength(Double length) {
        this.length = length;
    }

    @PropertyName("Date_of_capture")
    public Date getDateOfCapture() {
        return dateOfCapture;
    }

    @PropertyName("Date_of_capture")
    public void setDateOfCapture(Date dateOfCapture) {
        this.dateOfCapture = dateOfCapture;
    }


    // ----- НОВЫЕ МЕТОДЫ GET/SET -----
    @PropertyName("Bait")
    public String getBait() {
        return bait;
    }
    @PropertyName("Bait")
    public void setBait(String bait) {
        this.bait = bait;
    }
    @PropertyName("Notes")
    public String getNotes() {
        return notes;
    }
    @PropertyName("Notes")
    public void setNotes(String notes) {
        this.notes = notes;
    }
    // ------------------------------------
}