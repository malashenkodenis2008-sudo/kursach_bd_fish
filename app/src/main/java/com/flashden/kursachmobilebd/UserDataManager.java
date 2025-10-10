package com.flashden.kursachmobilebd;

public class UserDataManager {
    private static UserDataManager instance;
    public String username;
    public String firstName;
    public String lastName;
    public String age;
    public String gender;
    private UserDataManager() {}

    public static synchronized UserDataManager getInstance() {
        if (instance == null) {
            instance = new UserDataManager();
        }
        return instance;
    }
    public void clearData() {
        username = null;
        firstName = null;
        lastName = null;
        age = null;
        gender = null;
    }
}