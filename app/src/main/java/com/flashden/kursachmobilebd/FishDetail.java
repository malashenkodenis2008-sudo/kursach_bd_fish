package com.flashden.kursachmobilebd;

import com.google.firebase.firestore.PropertyName;

public class FishDetail {

    @PropertyName("common_name_fk")
    public String commonNameFk;

    @PropertyName("appearance_desc")
    public String appearanceDesc;

    @PropertyName("diet_desc")
    public String dietDesc;

    @PropertyName("lifestyle_desc")
    public String lifestyleDesc;

    @PropertyName("reproduction_desc")
    public String reproductionDesc;

    @PropertyName("fishing_features_desc")
    public String fishingFeaturesDesc;

    // Пустой конструктор для Firestore
    public FishDetail() {}
}