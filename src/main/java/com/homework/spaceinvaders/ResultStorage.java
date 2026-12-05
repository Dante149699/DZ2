package com.homework.spaceinvaders;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Отдельный класс для сохранения результатов партий.
public class ResultStorage {

    public static void save(int score, String result) throws IOException {
        // Дата и время берутся из системы в момент завершения игры.
        String date = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
        );

        // true означает добавление строки, а не перезапись файла.
        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter("results.txt", true))) {

            writer.write(date + " Score: " + score
                    + " Game: SpaceInvaders Result: " + result);
            writer.newLine();
        }
    }
}
