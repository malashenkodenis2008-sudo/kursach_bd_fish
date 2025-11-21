package com.flashden.kursachmobilebd;
import com.google.firebase.firestore.PropertyName;
public class FishInfo {
    @PropertyName("latin_name")
    public String latinName;
    @PropertyName("common_name")
    public String commonName;
    @PropertyName("spawning_info")
    public String spawningInfo;
    @PropertyName("diet")
    public String diet;
    @PropertyName("max_length")
    public String maxLength;
    @PropertyName("max_weight")
    public String maxWeight;
    @PropertyName("life_span")
    public String lifeSpan;
    @PropertyName("calories")
    public String calories;
    @PropertyName("protein")
    public String protein;
    @PropertyName("fat")
    public String fat;
    @PropertyName("roe_size")
    public String roeSize;
    @PropertyName("image_name")
    public String imageName;

    // Пустой конструктор обязателен для Firestore
    public FishInfo() {}
}