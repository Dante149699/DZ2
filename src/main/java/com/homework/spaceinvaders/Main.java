package com.homework.spaceinvaders;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.scene.media.AudioClip;

import java.io.IOException;
import java.net.URL;

// Главный класс: создаёт окно, рисует игру и обрабатывает клавиши.
public class Main extends Application {

    private final GameModel game = new GameModel();

    private Canvas canvas;
    private GraphicsContext gc;

    private boolean started = false;
    private boolean paused = false;
    private boolean leftPressed = false;
    private boolean rightPressed = false;

    // Защита от повторной записи результата и повторного звука.
    private boolean resultSaved = false;
    private boolean soundPlayed = false;

    private String message = "";

    private AudioClip endSound;

    @Override
    public void start(Stage stage) {
        canvas = new Canvas(GameModel.WIDTH, GameModel.HEIGHT);
        gc = canvas.getGraphicsContext2D();

        StackPane root = new StackPane(canvas);
        Scene scene = new Scene(root);

        scene.setOnKeyPressed(event -> {
            KeyCode key = event.getCode();

            if (key == KeyCode.LEFT) {
                leftPressed = true;
            } else if (key == KeyCode.RIGHT) {
                rightPressed = true;
            } else if (key == KeyCode.SPACE) {
                if (started && !paused && !game.gameOver) {
                    game.shoot();
                }
            } else if (key == KeyCode.ENTER) {
                if (!started || game.gameOver) {
                    newGame();
                }
            } else if (key == KeyCode.P) {
                if (started && !game.gameOver) {
                    paused = !paused;
                }
            } else if (key == KeyCode.ESCAPE) {
                stage.close();
            }
        });

        scene.setOnKeyReleased(event -> {
            if (event.getCode() == KeyCode.LEFT) {
                leftPressed = false;
            }
            if (event.getCode() == KeyCode.RIGHT) {
                rightPressed = false;
            }
        });

        // Загружаем звук из ресурсов проекта.
        try {
            URL soundUrl = getClass().getResource("/end.wav");
            if (soundUrl != null) {
                endSound = new AudioClip(soundUrl.toExternalForm());
            }
        } catch (Exception e) {
            endSound = null;
        }

        stage.setTitle("Космические захватчики");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();

        // Игровой цикл JavaFX. Он не блокирует интерфейс.
        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (started && !paused && !game.gameOver) {
                    if (leftPressed) {
                        game.movePlayer(-1);
                    }
                    if (rightPressed) {
                        game.movePlayer(1);
                    }

                    game.update();
                    checkGameEnd();
                }

                draw();
            }
        };

        timer.start();
        draw();
    }

    // Начинаем новую партию и сбрасываем старые данные.
    private void newGame() {
        game.reset();
        started = true;
        paused = false;
        leftPressed = false;
        rightPressed = false;
        resultSaved = false;
        soundPlayed = false;
        message = "";
    }

    // После завершения сохраняем результат и один раз запускаем звук.
    private void checkGameEnd() {
        if (!game.gameOver) {
            return;
        }

        if (!resultSaved) {
            String result = game.win ? "Win" : "Loss";

            try {
                ResultStorage.save(game.score, result);
                message = "Результат сохранён в results.txt";
            } catch (IOException e) {
                message = "Не удалось сохранить results.txt";
            }

            resultSaved = true;
        }

        if (!soundPlayed) {
            if (endSound != null) {
                endSound.play();
            } else {
                message += " | Звук недоступен";
            }

            soundPlayed = true;
        }
    }

    // Рисуем все элементы игры.
    private void draw() {
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, GameModel.WIDTH, GameModel.HEIGHT);

        gc.setFont(Font.font("Arial", 18));
        gc.setFill(Color.WHITE);

        if (!started) {
            drawStartScreen();
            return;
        }

        // Счёт и жизни.
        gc.fillText("Счёт: " + game.score, 20, 28);
        gc.fillText("Жизни: " + game.lives, 680, 28);

        // Линия обороны.
        gc.setStroke(Color.ORANGE);
        gc.setLineWidth(2);
        gc.strokeLine(0, GameModel.DEFENSE_LINE,
                GameModel.WIDTH, GameModel.DEFENSE_LINE);
        gc.fillText("Линия обороны", 10, GameModel.DEFENSE_LINE - 8);

        // Игрок.
        boolean invisible = System.currentTimeMillis() < game.invulnerableUntil;
        if (!invisible || System.currentTimeMillis() % 250 < 125) {
            gc.setFill(Color.LIMEGREEN);
            gc.fillRect(game.playerX, game.playerY,
                    game.playerWidth, game.playerHeight);
            gc.fillRect(game.playerX + 20, game.playerY - 10, 10, 10);
        }

        // Враги.
        gc.setFill(Color.RED);
        for (GameModel.Enemy enemy : game.enemies) {
            gc.fillRect(enemy.x, enemy.y, enemy.width, enemy.height);
        }

        // Снаряды игрока.
        gc.setFill(Color.YELLOW);
        for (GameModel.Bullet bullet : game.playerBullets) {
            gc.fillRect(bullet.x, bullet.y, bullet.width, bullet.height);
        }

        // Снаряды врагов.
        gc.setFill(Color.ORANGE);
        for (GameModel.Bullet bullet : game.enemyBullets) {
            gc.fillRect(bullet.x, bullet.y, bullet.width, bullet.height);
        }

        if (paused) {
            drawCenterText("ПАУЗА", "Нажмите P, чтобы продолжить");
        }

        if (game.gameOver) {
            String result = game.win ? "ПОБЕДА!" : "ПОРАЖЕНИЕ";
            drawCenterText(result,
                    "Счёт: " + game.score + " | ENTER — новая игра | ESC — выход");
            gc.setFont(Font.font("Arial", 14));
            gc.setFill(Color.LIGHTGRAY);
            gc.fillText(message, 150, 440);
        }
    }

    // Стартовый экран с правилами и управлением.
    private void drawStartScreen() {
        gc.setFill(Color.LIMEGREEN);
        gc.setFont(Font.font("Arial", 34));
        gc.fillText("КОСМИЧЕСКИЕ ЗАХВАТЧИКИ", 125, 150);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", 19));
        gc.fillText("Уничтожьте всех врагов и защитите свой корабль.", 135, 220);
        gc.fillText("Стрелки влево и вправо — движение корабля", 190, 280);
        gc.fillText("Пробел — выстрел", 300, 315);
        gc.fillText("P — пауза", 330, 350);
        gc.fillText("Враги не должны достичь оранжевой линии обороны.", 125, 400);

        gc.setFill(Color.YELLOW);
        gc.fillText("Нажмите ENTER, чтобы начать игру", 220, 490);
    }

    // Текст по центру экрана.
    private void drawCenterText(String title, String subtitle) {
        gc.setFill(Color.color(0, 0, 0, 0.75));
        gc.fillRect(100, 220, 600, 190);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", 36));
        gc.fillText(title, 270, 290);

        gc.setFont(Font.font("Arial", 18));
        gc.fillText(subtitle, 150, 345);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
