package com.flashden.kursachmobilebd;

import android.content.Context;
import android.content.SharedPreferences;

public class UserDataManager {
    private static UserDataManager instance;
    private SharedPreferences prefs;

    private static final String PREF_NAME = "user_cache";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_FIRST_NAME = "first_name";
    private static final String KEY_LAST_NAME = "last_name";
    private static final String KEY_AGE = "age";
    private static final String KEY_GENDER = "gender";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_PROFILE_IMAGE_URL = "profile_image_url";

    private UserDataManager() {}

    public static synchronized UserDataManager getInstance() {
        if (instance == null) {
            instance = new UserDataManager();
        }
        return instance;
    }

    public void init(Context context) {
        if (prefs == null) {
            prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        }
    }

    // --- GETTERS (читаем из памяти) ---
    public String getUsername() { return prefs.getString(KEY_USERNAME, ""); }
    public String getFirstName() { return prefs.getString(KEY_FIRST_NAME, ""); }
    public String getLastName() { return prefs.getString(KEY_LAST_NAME, ""); }
    public String getAge() { return prefs.getString(KEY_AGE, ""); }
    public String getGender() { return prefs.getString(KEY_GENDER, ""); }
    public String getEmail() { return prefs.getString(KEY_EMAIL, ""); }
    public String getProfileImageUrl() { return prefs.getString(KEY_PROFILE_IMAGE_URL, ""); }

    // --- SETTERS (сохраняем в память) ---
    public void setUsername(String value) { prefs.edit().putString(KEY_USERNAME, value).apply(); }
    public void setFirstName(String value) { prefs.edit().putString(KEY_FIRST_NAME, value).apply(); }
    public void setLastName(String value) { prefs.edit().putString(KEY_LAST_NAME, value).apply(); }
    public void setAge(String value) { prefs.edit().putString(KEY_AGE, value).apply(); }
    public void setGender(String value) { prefs.edit().putString(KEY_GENDER, value).apply(); }
    public void setEmail(String value) { prefs.edit().putString(KEY_EMAIL, value).apply(); }
    public void setProfileImageUrl(String value) { prefs.edit().putString(KEY_PROFILE_IMAGE_URL, value).apply(); }

    public void clearData() {
        prefs.edit().clear().apply();
    }
}