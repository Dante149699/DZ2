package com.homework.spaceinvaders;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Класс хранит состояние игры и выполняет основные игровые действия.
public class GameModel {
    public static final int WIDTH = 800;
    public static final int HEIGHT = 600;

    public static final double DEFENSE_LINE = 500;

    // Координаты и размеры корабля игрока.
    public double playerX = WIDTH / 2.0 - 25;
    public final double playerY = 545;
    public final double playerWidth = 50;
    public final double playerHeight = 25;

    public int score = 0;
    public int lives = 3;

    public boolean gameOver = false;
    public boolean win = false;

    // Пока время не вышло, игрок не получает новый урон.
    public long invulnerableUntil = 0;

    public final List<Bullet> playerBullets = new ArrayList<>();
    public final List<Bullet> enemyBullets = new ArrayList<>();
    public final List<Enemy> enemies = new ArrayList<>();

    private final Random random = new Random();

    // Создаём одну волну врагов: 5 рядов по 8 врагов.
    public void createWave() {
        enemies.clear();

        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 8; col++) {
                enemies.add(new Enemy(100 + col * 75, 60 + row * 48));
            }
        }
    }

    // Полный сброс для новой партии.
    public void reset() {
        playerX = WIDTH / 2.0 - 25;
        score = 0;
        lives = 3;
        gameOver = false;
        win = false;
        invulnerableUntil = 0;
        enemyDirection = 1;

        playerBullets.clear();
        enemyBullets.clear();

        createWave();
    }

    // Двигаем корабль, не позволяя ему выйти за поле.
    public void movePlayer(double direction) {
        playerX += direction * 6;

        if (playerX < 0) {
            playerX = 0;
        }

        if (playerX + playerWidth > WIDTH) {
            playerX = WIDTH - playerWidth;
        }
    }

    // Создаём выстрел игрока.
    public void shoot() {
        if (!gameOver) {
            playerBullets.add(new Bullet(playerX + playerWidth / 2 - 3,
                    playerY - 12, 0, -8));
        }
    }

    // Обновление модели вызывается каждый кадр.
    public void update() {
        if (gameOver) {
            return;
        }

        moveEnemies();
        moveBullets();
        checkCollisions();
        enemyShoot();

        // Если враги дошли до линии обороны, игрок проиграл.
        for (Enemy enemy : enemies) {
            if (enemy.y + enemy.height >= DEFENSE_LINE) {
                finish(false);
                return;
            }
        }

        // Если врагов не осталось, игрок победил.
        if (enemies.isEmpty()) {
            finish(true);
        }
    }

    // Враги двигаются в одну сторону.
    // При касании края они меняют направление и опускаются.
    private void moveEnemies() {
        if (enemies.isEmpty()) {
            return;
        }

        double speed = 1.2;
        boolean changeDirection = false;

        for (Enemy enemy : enemies) {
            enemy.x += speed * enemyDirection;

            if (enemy.x <= 0 || enemy.x + enemy.width >= WIDTH) {
                changeDirection = true;
            }
        }

        if (changeDirection) {
            enemyDirection *= -1;

            for (Enemy enemy : enemies) {
                enemy.y += 18;
            }
        }
    }

    private int enemyDirection = 1;

    // Двигаем снаряды и удаляем те, которые вышли за поле.
    private void moveBullets() {
        for (Bullet bullet : playerBullets) {
            bullet.x += bullet.speedX;
            bullet.y += bullet.speedY;
        }

        for (Bullet bullet : enemyBullets) {
            bullet.x += bullet.speedX;
            bullet.y += bullet.speedY;
        }

        playerBullets.removeIf(b -> b.y < 0);
        enemyBullets.removeIf(b -> b.y > HEIGHT);
    }

    // Враги иногда стреляют случайным образом.
    private void enemyShoot() {
        if (!enemies.isEmpty() && random.nextDouble() < 0.025) {
            Enemy enemy = enemies.get(random.nextInt(enemies.size()));

            enemyBullets.add(new Bullet(
                    enemy.x + enemy.width / 2 - 3,
                    enemy.y + enemy.height,
                    0, 4
            ));
        }
    }

    // Проверяем попадания снарядов и столкновения.
    private void checkCollisions() {
        // Попадание снаряда игрока во врага.
        List<Bullet> bulletsToRemove = new ArrayList<>();
        List<Enemy> enemiesToRemove = new ArrayList<>();

        for (Bullet bullet : playerBullets) {
            for (Enemy enemy : enemies) {
                if (bullet.intersects(enemy.x, enemy.y, enemy.width, enemy.height)) {
                    bulletsToRemove.add(bullet);
                    enemiesToRemove.add(enemy);
                    score++;
                    break; // Один снаряд уничтожает не больше одного врага.
                }
            }
        }

        playerBullets.removeAll(bulletsToRemove);
        enemies.removeAll(enemiesToRemove);

        // Попадание в корабль игрока.
        long now = System.currentTimeMillis();

        if (now >= invulnerableUntil) {
            // Ищем первое попадание. Удаляем снаряд после цикла,
            // чтобы не изменять список прямо во время перебора.
            Bullet hitBullet = null;

            for (Bullet bullet : enemyBullets) {
                if (bullet.intersects(playerX, playerY, playerWidth, playerHeight)) {
                    hitBullet = bullet;
                    break;
                }
            }

            if (hitBullet != null) {
                enemyBullets.remove(hitBullet);
                lives--;
                invulnerableUntil = now + 1500; // 1,5 секунды неуязвимости.

                if (lives <= 0) {
                    finish(false);
                }
            }
        }
    }

    // Завершаем партию.
    public void finish(boolean playerWon) {
        if (gameOver) {
            return;
        }

        gameOver = true;
        win = playerWon;
    }

    // Вспомогательный класс снаряда.
    public static class Bullet {
        public double x;
        public double y;
        public double speedX;
        public double speedY;
        public final double width = 6;
        public final double height = 14;

        public Bullet(double x, double y, double speedX, double speedY) {
            this.x = x;
            this.y = y;
            this.speedX = speedX;
            this.speedY = speedY;
        }

        public boolean intersects(double otherX, double otherY,
                                  double otherWidth, double otherHeight) {
            return x < otherX + otherWidth &&
                    x + width > otherX &&
                    y < otherY + otherHeight &&
                    y + height > otherY;
        }
    }

    // Вспомогательный класс врага.
    public static class Enemy {
        public double x;
        public double y;
        public final double width = 32;
        public final double height = 25;

        public Enemy(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }
}
