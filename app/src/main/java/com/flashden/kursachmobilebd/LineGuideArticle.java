package com.flashden.kursachmobilebd;

import com.google.firebase.firestore.PropertyName;

public class LineGuideArticle {

    @PropertyName("section_intro") public String sectionIntro;
    @PropertyName("section_mono") public String sectionMono;
    @PropertyName("section_copolymer") public String sectionCopolymer;
    @PropertyName("section_high_polymer") public String sectionHighPolymer;
    @PropertyName("section_fluoro") public String sectionFluoro;
    @PropertyName("section_braid") public String sectionBraid;
    @PropertyName("section_color") public String sectionColor;
    @PropertyName("section_strength") public String sectionStrength;
    @PropertyName("section_gravity") public String sectionGravity;

    public LineGuideArticle() {}
}