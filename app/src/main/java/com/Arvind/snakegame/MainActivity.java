package com.Arvind.snakegame;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MainActivity extends AppCompatActivity implements SurfaceHolder.Callback {

    private SurfaceView surfaceView;
    private SurfaceHolder surfaceHolder;
    private GameThread gameThread;

    // Game variables
    private final List<int[]> snake = new ArrayList<>();
    private final int[] food = new int[2];
    // 0: right, 1: down, 2: left, 3: up
    private int direction = 0;
    private int score = 0;
    private boolean isPlaying = false;
    private static final int BLOCK_SIZE = 50;
    private int screenWidth, screenHeight;

    private GestureDetector gestureDetector;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        surfaceView = findViewById(R.id.surfaceView);
        surfaceView.getHolder().addCallback(this);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        gestureDetector = new GestureDetector(this, new SwipeListener());
        surfaceView.setOnTouchListener((v, event) -> {
            gestureDetector.onTouchEvent(event);
            return true;
        });
    }

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
        surfaceHolder = holder;
        // Wait for surface to be ready to get dimensions if needed, or get them from view
        screenWidth = surfaceView.getWidth();
        screenHeight = surfaceView.getHeight();
        initGame();
        resume();
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {
        screenWidth = width;
        screenHeight = height;
    }

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        pause();
    }

    private void initGame() {
        snake.clear();
        // Start position
        snake.add(new int[]{5, 5});
        snake.add(new int[]{4, 5});
        snake.add(new int[]{3, 5});
        direction = 0;
        score = 0;
        spawnFood();
    }

    private void spawnFood() {
        Random random = new Random();
        // Avoid division by zero if surface is not ready
        if (BLOCK_SIZE == 0) return;
        
        int maxX = screenWidth / BLOCK_SIZE;
        int maxY = screenHeight / BLOCK_SIZE;
        
        if (maxX > 0 && maxY > 0) {
            food[0] = random.nextInt(maxX);
            food[1] = random.nextInt(maxY);
        }
    }

    private void resume() {
        isPlaying = true;
        gameThread = new GameThread();
        gameThread.start();
    }

    private void pause() {
        isPlaying = false;
        try {
            if (gameThread != null) {
                gameThread.join();
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    private class GameThread extends Thread {
        @Override
        public void run() {
            while (isPlaying) {
                update();
                draw();
                try {
                    Thread.sleep(150); // Control game speed
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private void update() {
        if (snake.isEmpty()) return;

        int[] head = snake.get(0);
        int newX = head[0];
        int newY = head[1];

        switch (direction) {
            case 0: newX++; break; // Right
            case 1: newY++; break; // Down
            case 2: newX--; break; // Left
            case 3: newY--; break; // Up
        }

        // Wall collision detection
        int maxX = screenWidth / BLOCK_SIZE;
        int maxY = screenHeight / BLOCK_SIZE;

        // Wrap around or Game Over? Let's do Game Over for now, or wrap around.
        // Game Over:
        if (newX < 0 || newX >= maxX || newY < 0 || newY >= maxY) {
            initGame();
            return;
        }

        // Self collision
        for (int[] part : snake) {
            if (part[0] == newX && part[1] == newY) {
                initGame();
                return;
            }
        }

        snake.add(0, new int[]{newX, newY});

        // Check food
        if (newX == food[0] && newY == food[1]) {
            score++;
            spawnFood();
        } else {
            snake.remove(snake.size() - 1);
        }
    }

    private void draw() {
        if (surfaceHolder == null || !surfaceHolder.getSurface().isValid()) {
            return;
        }

        Canvas canvas = surfaceHolder.lockCanvas();
        if (canvas == null) return;
        
        try {
            canvas.drawColor(Color.BLACK); // Clear screen

            Paint paint = new Paint();

            // Draw Food
            paint.setColor(Color.RED);
            canvas.drawRect(food[0] * BLOCK_SIZE, food[1] * BLOCK_SIZE,
                    (food[0] + 1) * BLOCK_SIZE, (food[1] + 1) * BLOCK_SIZE, paint);

            // Draw Snake
            paint.setColor(Color.GREEN);
            for (int[] part : snake) {
                canvas.drawRect(part[0] * BLOCK_SIZE, part[1] * BLOCK_SIZE,
                        (part[0] + 1) * BLOCK_SIZE, (part[1] + 1) * BLOCK_SIZE, paint);
            }

            // Draw Score
            paint.setColor(Color.WHITE);
            paint.setTextSize(60);
            canvas.drawText("Score: " + score, 50, 100, paint);
            
            // Draw Instructions
            paint.setTextSize(40);
            canvas.drawText("Swipe to move", 50, 160, paint);
        } finally {
            surfaceHolder.unlockCanvasAndPost(canvas);
        }
    }

    private class SwipeListener extends GestureDetector.SimpleOnGestureListener {
        private static final int SWIPE_THRESHOLD = 100;
        private static final int SWIPE_VELOCITY_THRESHOLD = 100;

        @Override
        public boolean onDown(@NonNull MotionEvent e) {
            return true;
        }

        @Override
        public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
            boolean result = false;
            try {
                float diffY = e2.getY() - e1.getY();
                float diffX = e2.getX() - e1.getX();
                if (Math.abs(diffX) > Math.abs(diffY)) {
                    if (Math.abs(diffX) > SWIPE_THRESHOLD && Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                        if (diffX > 0) {
                            onSwipeRight();
                        } else {
                            onSwipeLeft();
                        }
                        result = true;
                    }
                } else {
                    if (Math.abs(diffY) > SWIPE_THRESHOLD && Math.abs(velocityY) > SWIPE_VELOCITY_THRESHOLD) {
                        if (diffY > 0) {
                            onSwipeBottom();
                        } else {
                            onSwipeTop();
                        }
                        result = true;
                    }
                }
            } catch (Exception exception) {
                exception.printStackTrace();
            }
            return result;
        }

        public void onSwipeRight() {
            if (direction != 2) direction = 0;
        }

        public void onSwipeLeft() {
            if (direction != 0) direction = 2;
        }

        public void onSwipeTop() {
            if (direction != 1) direction = 3;
        }

        public void onSwipeBottom() {
            if (direction != 3) direction = 1;
        }
    }
}