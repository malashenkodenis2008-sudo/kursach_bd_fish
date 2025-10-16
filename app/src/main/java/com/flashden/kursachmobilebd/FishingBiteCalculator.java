package com.flashden.kursachmobilebd;

import java.util.Arrays;
import java.util.List;

public class FishingBiteCalculator {

    public static List<Fish> getAllFish() {
        return Arrays.asList(
                new Fish("Берш (Волжский судак)", R.drawable.bersh_volzhskiy_sudak),
                new Fish("Большеротый окунь", R.drawable.bolsherotiy_okun),
                new Fish("Бычок", R.drawable.bychok),
                new Fish("Вобла", R.drawable.vobla),
                new Fish("Вырезуб (Кутум)", R.drawable.vyrezub_kutum),
                new Fish("Вьюн", R.drawable.vyun),
                new Fish("Голавль", R.drawable.golavl),
                new Fish("Голец", R.drawable.golets),
                new Fish("Горбуша", R.drawable.gorbusha),
                new Fish("Густера", R.drawable.gustera),
                new Fish("Дорада (Золотистый спар)", R.drawable.dorada_zolotistiy_spar),
                new Fish("Елец", R.drawable.elets),
                new Fish("Ерш", R.drawable.ersh),
                new Fish("Жерех", R.drawable.zhereh),
                new Fish("Змееголов", R.drawable.zmeegolov),
                new Fish("Камбала", R.drawable.kambala),
                new Fish("Канальный сомик", R.drawable.kanalniy_somik),
                new Fish("Карась", R.drawable.karas),
                new Fish("Карп", R.drawable.karp),
                new Fish("Кета", R.drawable.keta),
                new Fish("Кижуч", R.drawable.kizhuch),
                new Fish("Корюшка", R.drawable.koryushka),
                new Fish("Краппи", R.drawable.krappi),
                new Fish("Красноперка", R.drawable.krasnoperka),
                new Fish("Красный горбыль", R.drawable.krasniy_gorbyl),
                new Fish("Кумжа", R.drawable.kumzha),
                new Fish("Лаврак (Сибас)", R.drawable.lavrak_sibas),
                new Fish("Ленок", R.drawable.lenok),
                new Fish("Лещ", R.drawable.lesch),
                new Fish("Линь", R.drawable.lin),
                new Fish("Лобан", R.drawable.loban),
                new Fish("Луфарь", R.drawable.lufar),
                new Fish("Малоротый окунь", R.drawable.malorotiy_okun),
                new Fish("Маринка (Акбалык)", R.drawable.marinka_akbalyk),
                new Fish("Мойва", R.drawable.moyva),
                new Fish("Навага", R.drawable.navaga),
                new Fish("Налим", R.drawable.nalim),
                new Fish("Нерка", R.drawable.nerka),
                new Fish("Овечья голова", R.drawable.ovechya_golova),
                new Fish("Окунь", R.drawable.okun),
                new Fish("Омуль", R.drawable.omul),
                new Fish("Пеленгас", R.drawable.pelengas),
                new Fish("Пескарь", R.drawable.peskar),
                new Fish("Плотва", R.drawable.plotva),
                new Fish("Подуст", R.drawable.podust),
                new Fish("Полосатый лаврак", R.drawable.polosatiy_lavrak),
                new Fish("Ротан", R.drawable.rotan),
                new Fish("Рыбец", R.drawable.rybets),
                new Fish("Ряпушка", R.drawable.ryapushka),
                new Fish("Сазан", R.drawable.sazan),
                new Fish("Сарган", R.drawable.sargan),
                new Fish("Сельдь", R.drawable.seld),
                new Fish("Серый луциан", R.drawable.seryy_lutsian),
                new Fish("Сиг", R.drawable.sig),
                new Fish("Синежаберный солнечник", R.drawable.sinezhabernyy_solnechnik),
                new Fish("Синец", R.drawable.sinets),
                new Fish("Скумбрия", R.drawable.skumbriya),
                new Fish("Снук", R.drawable.snuk),
                new Fish("Сом", R.drawable.som),
                new Fish("Сопа", R.drawable.sopa),
                new Fish("Ставрида", R.drawable.stavrida),
                new Fish("Судак", R.drawable.sudak),
                new Fish("Таймень", R.drawable.taymen),
                new Fish("Тарань", R.drawable.taran),
                new Fish("Темный горбыль", R.drawable.temnyy_gorbyl),
                new Fish("Толстолобик", R.drawable.tolstolobik),
                new Fish("Треска", R.drawable.treska),
                new Fish("Угорь", R.drawable.ugor),
                new Fish("Уклейка", R.drawable.ukleyka),
                new Fish("Усач", R.drawable.usach),
                new Fish("Форель", R.drawable.forel),
                new Fish("Хариус", R.drawable.harius),
                new Fish("Чавыча", R.drawable.chavycha),
                new Fish("Чехонь", R.drawable.chehon),
                new Fish("Щука", R.drawable.schuka),
                new Fish("Язь", R.drawable.yaz)
        );
    }

    public static int calculateBiteScore(WeatherApiResponse.Day dayWeather, String fishName) {
        if (dayWeather == null) return 0;
        int score = 2;
        float temp = dayWeather.maxtempC;
        String condition = dayWeather.condition.text.toLowerCase();
        if (temp > 10 && temp < 25) score++;
        if (temp < 5 || temp > 30) score--;
        if (condition.contains("пасмурно") || condition.contains("облачно")) score++;
        if (condition.contains("ясно")) score--;
        if (condition.contains("гроза")) score++;

        switch (fishName) {
            case "Щука": case "Судак": case "Окунь": case "Берш (Волжский судак)": case "Большеротый окунь": case "Малоротый окунь": case "Жерех":
                if (temp < 20) score++;
                if (condition.contains("дождь")) score++;
                break;
            case "Карась": case "Карп": case "Сазан": case "Линь": case "Толстолобик":
                if (temp > 18) score++;
                if (temp < 12) score -= 2;
                if (condition.contains("небольшой дождь")) score++;
                break;
            case "Лещ": case "Плотва": case "Густера": case "Вобла": case "Красноперка": case "Синец": case "Сопа": case "Тарань": case "Язь":
                if (temp > 15 && temp < 24) score++;
                if (condition.contains("ясно")) score--;
                break;
            case "Налим":
                if (temp < 12) score += 2;
                if (temp > 18) score -= 2;
                if (condition.contains("снег") || condition.contains("дождь")) score++;
                break;
            case "Сом": case "Канальный сомик":
                if (temp > 22) score += 2;
                if (condition.contains("гроза")) score += 2;
                break;
            case "Форель": case "Кумжа": case "Хариус": case "Голец": case "Ленок": case "Таймень":
                if (temp < 16) score += 2;
                if (temp > 22) score -= 2;
                if (condition.contains("пасмурно")) score++;
                break;
            case "Горбуша": case "Кета": case "Кижуч": case "Нерка": case "Чавыча": case "Омуль":
                if (temp > 8 && temp < 18) score++;
                break;
            case "Ротан": case "Бычок":
                score = Math.max(score, 3);
                break;
            case "Угорь":
                if (temp > 18) score++;
                if (condition.contains("дождь")) score++;
                break;
            case "Голавль": case "Елец":
                if (temp > 17 && temp < 26) score++;
                break;
            case "Ерш": case "Пескарь":
                if (temp > 25) score--;
                break;
            case "Уклейка": case "Чехонь":
                if (temp > 16) score++;
                break;
            case "Вьюн": case "Вырезуб (Кутум)": case "Змееголов": case "Краппи": case "Маринка (Акбалык)": case "Подуст": case "Рыбец": case "Сиг": case "Усач":
                if (temp > 14 && temp < 24) score++;
                break;
            case "Дорада (Золотистый спар)": case "Камбала": case "Красный горбыль": case "Лаврак (Сибас)": case "Лобан": case "Луфарь": case "Мойва": case "Навага": case "Овечья голова": case "Пеленгас": case "Полосатый лаврак": case "Сарган": case "Сельдь": case "Серый луциан": case "Синежаберный солнечник": case "Скумбрия": case "Снук": case "Ставрида": case "Темный горбыль": case "Треска":
                if (temp > 15 && temp < 26) score++;
                break;
            case "Корюшка": case "Ряпушка":
                if (temp < 18) score++;
                break;
            default:
                break;
        }
        return Math.max(0, Math.min(5, score));
    }
}