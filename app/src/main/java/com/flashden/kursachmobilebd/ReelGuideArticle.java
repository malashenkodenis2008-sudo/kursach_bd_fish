package com.flashden.kursachmobilebd;

import com.google.firebase.firestore.PropertyName;

public class ReelGuideArticle {

    @PropertyName("section_intro")
    public String sectionIntro;
    @PropertyName("section_spinning_reels")
    public String sectionSpinningReels;
    @PropertyName("section_inertial_reels")
    public String sectionInertialReels;
    @PropertyName("section_multiplier_reels")
    public String sectionMultiplierReels;
    @PropertyName("section_characteristics")
    public String sectionCharacteristics;

    public ReelGuideArticle() {}
}