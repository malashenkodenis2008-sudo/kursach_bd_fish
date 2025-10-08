package com.flashden.kursachmobilebd;

// Этот класс будет хранить данные пользователя, пока приложение запущено
public class UserDataManager {

    private static UserDataManager instance;

    // Здесь хранятся данные
    public String username;
    public String firstName;
    public String lastName;
    public String age;
    public String gender;

    // Этот метод нужен, чтобы у нас всегда был только один "мозг"
    public static synchronized UserDataManager getInstance() {
        if (instance == null) {
            instance = new UserDataManager();
        }
        return instance;
    }

    // Метод для очистки данных при выходе из аккаунта
    public void clearData() {
        username = null;
        firstName = null;
        lastName = null;
        age = null;
        gender = null;
    }
}