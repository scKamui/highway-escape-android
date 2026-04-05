package com.example.highwayescape;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.MotionEvent;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.util.ArrayList;
import java.util.Random;

/*
Program Name: GameView.java

Description:
This class controls the main game loop for the Highway Escape game.
It is responsible for updating game objects, handling gameplay logic,
and drawing all elements of the game on the screen such as the player
car, traffic vehicles, potholes, and user interface elements.

Inputs:
Touch input from the player (screen taps) used to move the car
between lanes and interact with game menus.

Outputs:
Displays the game graphics including the road, vehicles,
health bar, score, and game over screen.

Called By:
MainActivity.java when the game view is created.

Calls:
update()
draw()
control()
restartGame()
onTouchEvent()


Assets and Credits

Vehicle sprite images used in Highway Escape were obtained
from free asset packs available on itch.io.

*/



public class GameView extends SurfaceView implements Runnable {

    // Used to save and load the best score
    private android.content.SharedPreferences prefs;
    private android.content.SharedPreferences.Editor editor;

    // Stores the highest score achieved by the player
    private int bestScore = 0;

    // This tells us whether the player has started the game yet
    boolean gameStarted = false;

    // Thread used to run the game loop
    private Thread gameThread = null;

    /*
     This controls whether the loop keeps running.

     volatile is used because this variable is shared between
     the main thread and the game thread.
    */
    private volatile boolean playing;

    // Objects needed for drawing
    private SurfaceHolder ourHolder;
    private Canvas canvas;
    private Paint paint;

    // Screen size
    private int screenX;
    private int screenY;

    Bitmap playerBitmap;
    Bitmap trafficBitmap;
    Bitmap truckBitmap;
    Bitmap bikeBitmap;

    // The player's car
    private PlayerCar playerCar;

    // List to store traffic cars
    private ArrayList<TrafficCar> trafficCars = new ArrayList<>();

    // Random object for lane selection later
    private Random random = new Random();

    // Store the x positions for each lane
    private int[] laneX = new int[4];


    // List of potholes on the road
    private ArrayList<Pothole> potholes = new ArrayList<>();

    // Player health system
    private int playerHealth = 100;
    private final int MAX_HEALTH = 100;

    // Screen shake timer for pothole impact
    private int shakeTimer = 0;

    // Small timer used to show crash flash before game over
    private int crashTimer = 0;

    // Player score
    int score = 0;

    // Used to animate the road lines moving downward
    int roadOffset = 0;

    // Controls how fast the road appears to move
    int roadSpeed = 20;

    // Controls how fast traffic moves as the game progresses
    float difficultyMultiplier = 1.0f;

    // Keeps track if the player has crashed
    boolean gameOver = false;

    // Rectangle used for the quit button on the Game Over screen
    private Rect quitButton;

    // Rectangle used for the replay button
    private Rect replayButton;

    /*
     Constructor

     context = app context
     x = screen width
     y = screen height

     We save the screen size and prepare the drawing tools.
    */
    public GameView(Context context, int x, int y) {
        super(context);

        /*
         Load saved score data.
         SharedPreferences lets us store simple values like
         the best score even after the app closes.
        */
        prefs = context.getSharedPreferences("HighwayEscapeData", Context.MODE_PRIVATE);
        editor = prefs.edit();

        /*
         Load the saved best score.
         If there is no saved score yet, use 0 as the default.
        */
        bestScore = prefs.getInt("bestScore", 0);

        // Save screen dimensions
        screenX = x;
        screenY = y;

        // Get the surface holder used for drawing
        ourHolder = getHolder();

        // Paint is used to draw colors, shapes, and text
        paint = new Paint();

        playerBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.playercar);
        trafficBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.trafficcar);
        truckBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.truck);
        bikeBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.bike);


        /*
        Create the quit button rectangle.

        The button will appear on the Game Over screen.
        */
        quitButton = new Rect(
                screenX / 2 - 200,
                screenY / 2 + 220,
                screenX / 2 + 200,
                screenY / 2 + 320
        );

        /*
        Create the replay button rectangle.
        */
        replayButton = new Rect(
                screenX / 2 - 200,
                screenY / 2 + 120,
                screenX / 2 + 200,
                screenY / 2 + 200
        );

        /*
         Set lane positions.

         We divide the screen into 4 lanes.
         These x positions will be used for:
         - player movement
         - traffic car spawning
        */
        laneX[0] = screenX / 8;
        laneX[1] = screenX / 8 * 3;
        laneX[2] = screenX / 8 * 5;
        laneX[3] = screenX / 8 * 7;

        /*
         Create the player car.

         The player starts near the bottom of the screen.
        */
        playerCar = new PlayerCar(screenX, screenY);

        /*
         Move the player car into one of the middle lanes
         so it starts in a good position.
        */
        playerCar.x = laneX[1];
        playerCar.currentLane = 1;
        playerCar.updateHitbox();


        playerBitmap = Bitmap.createScaledBitmap(playerBitmap, playerCar.width, playerCar.height, false);
        trafficBitmap = Bitmap.createScaledBitmap(trafficBitmap, playerCar.width, playerCar.height, false);
        truckBitmap = Bitmap.createScaledBitmap(truckBitmap, playerCar.width, playerCar.height, false);
        bikeBitmap = Bitmap.createScaledBitmap(bikeBitmap, playerCar.width, playerCar.height, false);

        /*
         Create some traffic cars.

         For now we will make 3 traffic cars and place them
         in random lanes above the screen.
        */
        for (int i = 0; i < 3; i++) {
            int lane = random.nextInt(4);

            TrafficCar car = new TrafficCar(screenX, laneX[lane]);

            /*
             Move each traffic car higher so they don't overlap immediately.

             Using -600 spacing gives the road a cleaner start.
            */
            car.y = -600 * (i + 1);
            car.updateHitbox();

            trafficCars.add(car);
        }

        /*
        Create a few potholes above the screen.

        These act as environmental hazards that the player
        must avoid while driving.
        */
        int lane = random.nextInt(4);
        Pothole pothole = new Pothole(laneX[lane] - 50, -1000);
        pothole.updateHitbox();
        potholes.add(pothole);
    }

    /*
    Function Name: run()

    Description:
    Runs the main game loop for Highway Escape. The loop continuously
    updates the game state, draws the graphics on the screen, and
    controls the frame rate while the game is running.

    Inputs:
    None directly. Uses the current game state and object positions.

    Outputs:
    Updates the game display each frame and keeps the game running
    until the playing variable is set to false.

    Called By:
    The game thread created in the resume() method.

    Calls:
    update()
    draw()
    control()
    */
    @Override
    public void run() {
        while (playing) {
            update();
            draw();
            control();
        }
    }

    /*
    Function Name: update()

    Description:
    Updates the main game logic during each frame. This includes
    moving traffic vehicles, moving potholes, increasing difficulty,
    updating the player's score, checking collisions, and reducing
    player health when damage occurs.

    Inputs:
    None directly. Uses the current positions of the player car,
    traffic vehicles, potholes, and the current game state.

    Outputs:
    Updates object positions, score, player health, and game state.
    If the player's health reaches zero, the gameOver state becomes true.

    Called By:
    run() during each iteration of the game loop.

    Calls:
    Rect.intersects()
    isLaneSafe()
    resetPosition()
    updateHitbox()
    */
    private void update() {

        // Do not update anything until the player starts the game
        if (!gameStarted) {
            return;
        }

        // If the player has run out of health, stop the game
        if (gameOver) {
            return;
        }

        // Increase score as the player survives longer
        score++;

        /*
         Animate the road lines.

         This creates the illusion that the player's car
         is moving forward down the highway.
        */
        roadOffset += roadSpeed;

        if (roadOffset > 200) {
            roadOffset = 0;
        }

        /*
         Increase game difficulty as the player's score increases.

         The higher the score gets, the faster traffic cars move.
         This makes the game gradually more challenging.
        */
        difficultyMultiplier = 1.0f + (score / 500f);

        /*
        Increase the road marker speed as difficulty increases.

        This keeps the road movement matching the faster traffic,
        so the cars do not look like they are moving backward.
        */
        roadSpeed = (int)(20 * difficultyMultiplier);

        for (TrafficCar car : trafficCars) {

            /*
             Move the traffic car downward using both:
             - its own base speed
             - the difficulty multiplier

             This means all vehicles get faster over time,
             but they still keep their own individual speed differences.
            */
            car.y += (int)(car.speed * difficultyMultiplier);

            // Update the hitbox after the car moves
            car.updateHitbox();

            /*
             Check collision between the player car and traffic cars.

             If the rectangles overlap, the game ends.
            */
            if (Rect.intersects(playerCar.hitbox, car.hitbox)) {

                // Start crash effect
                crashTimer = 20;

                // Traffic collision causes heavy damage
                playerHealth -= 50;

                // End the game if health reaches zero
                if (playerHealth <= 0) {
                    playerHealth = 0;
                    gameOver = true;

                    if (score > bestScore) {
                        bestScore = score;
                        editor.putInt("bestScore", bestScore);
                        editor.apply();
                    }
                }

                // Respawn the traffic vehicle above the screen after collision
                int lane = random.nextInt(4);
                int startY = -(random.nextInt(2000) + 600);
                car.resetPosition(laneX[lane], startY);
            }

            /*
             If a traffic car goes off the bottom of the screen,
             send it back above the screen in a random lane.

             We place it farther above the screen so traffic spacing
             feels more natural and less crowded.
            */
            if (car.y > screenY) {

                int lane;
                int attempts = 0;

                 /*
                 Try to find a lane that does not already have a car
                  too close to the top of the screen.

                   We limit the number of attempts so the loop does not
                   run forever if traffic gets crowded.
                    */
                do {
                    lane = random.nextInt(4);
                    attempts++;
                }
                while (!isLaneSafe(lane, 500) && attempts < 10);

                // Random starting height above the screen
                int startY = -(random.nextInt(2000) + 600);

                car.resetPosition(laneX[lane], startY);
            }

        }

        /*
        Update potholes.

        Potholes move downward like hazards on the road.
        If the player hits one, the player loses health
        and the screen shakes briefly.
        */
        for (Pothole pothole : potholes) {

            // Move pothole downward with the road
            pothole.y += roadSpeed;
            pothole.updateHitbox();

            // Check collision with player
            if (Rect.intersects(playerCar.hitbox, pothole.hitbox)) {

                // Player takes pothole damage
                playerHealth -= 20;

                // Trigger screen shake effect
                shakeTimer = 10;

                // Respawn pothole above screen
                int lane = random.nextInt(4);
                pothole.x = laneX[lane] - pothole.width / 2;
                pothole.y = -(random.nextInt(2500) + 1000);
                pothole.updateHitbox();

                // End game if health reaches zero
                if (playerHealth <= 0) {
                    playerHealth = 0;
                    gameOver = true;

                    if (score > bestScore) {
                        bestScore = score;
                        editor.putInt("bestScore", bestScore);
                        editor.apply();
                    }
                }
            }

            // Respawn pothole if it leaves the screen
            if (pothole.y > screenY) {
                int lane = random.nextInt(4);
                pothole.x = laneX[lane] - pothole.width / 2;
                pothole.y = -(random.nextInt(2500) + 1000);
                pothole.updateHitbox();
            }
        }
    }

        /*
    Function Name: draw()

    Description:
    Draws all visual elements of the game on the screen. This includes
    the road background, lane markings, potholes, traffic vehicles,
    player car, health bar, score display, and game over interface.

    Inputs:
    Uses the current game state, object positions, score, and health values.

    Outputs:
    Renders the game graphics to the screen using the Canvas object.

    Called By:
    run() during each frame of the game loop.

    Calls:
    canvas.drawBitmap()
    canvas.drawRect()
    canvas.drawText()
    canvas.drawOval()
    */
    private void draw() {
        if (ourHolder.getSurface().isValid()) {

            // Lock the canvas so we can safely draw
            canvas = ourHolder.lockCanvas();

            /*
            Screen shake effect.
            If the player recently hit a pothole, the screen
            shifts slightly for a short time to show impact.
            */
            if (shakeTimer > 0) {
                int shakeX = random.nextInt(21) - 10;
                int shakeY = random.nextInt(21) - 10;
                canvas.translate(shakeX, shakeY);
                shakeTimer--;
            }

            /*
            Draw the road background.
            Dark gray works well for a highway.
            */
            canvas.drawColor(Color.rgb(50, 50, 50));

            /*
            Draw lane divider lines.
            These vertical white dashed lines divide the road
            into 4 lanes and help create the driving effect.
            */
            paint.setColor(Color.WHITE);
            paint.setStrokeWidth(8);

            /*
            Draw dashed moving lane markers.
            The roadOffset makes the dashes move downward,
            creating the illusion that the player is driving forward.
            */
            for (int i = -200; i < screenY; i += 200) {

                canvas.drawLine(screenX / 4, i + roadOffset,
                        screenX / 4, i + 120 + roadOffset, paint);

                canvas.drawLine(screenX / 2, i + roadOffset,
                        screenX / 2, i + 120 + roadOffset, paint);

                canvas.drawLine((screenX / 4) * 3, i + roadOffset,
                        (screenX / 4) * 3, i + 120 + roadOffset, paint);
            }

            /*
            Draw potholes.
            Potholes are drawn on the road before vehicles so that
            cars appear above them instead of underneath them.
            */
            paint.setColor(Color.BLACK);

            for (Pothole pothole : potholes) {
                canvas.drawOval(
                        pothole.x,
                        pothole.y,
                        pothole.x + pothole.width,
                        pothole.y + pothole.height,
                        paint
                );
            }

            /*
            Draw the player car image.
            We now use the player car bitmap instead of a rectangle.
            */
            canvas.drawBitmap(
                    playerBitmap,
                    playerCar.x,
                    playerCar.y,
                    null
            );

        /*
         Draw all traffic vehicles.

         Each traffic type uses a different bitmap:
         - car = trafficBitmap
         - truck = truckBitmap
         - motorcycle = bikeBitmap
        */
            for (TrafficCar car : trafficCars) {

                Bitmap vehicleBitmap;

                if (car.type.equals("car")) {
                    vehicleBitmap = trafficBitmap;
                }
                else if (car.type.equals("truck")) {
                    vehicleBitmap = truckBitmap;
                }
                else {
                    vehicleBitmap = bikeBitmap;
                }

                canvas.drawBitmap(
                        vehicleBitmap,
                        car.x,
                        car.y,
                        null
                );
            }


            /*
            Draw health bar at the top center.
            The bar shows the current health of the player's car.
            */
            if (gameStarted && !gameOver) {

                int barWidth = 300;
                int barHeight = 30;
                int barX = (screenX / 2) - (barWidth / 2);
                int barY = 40;

                // Draw health bar background
                paint.setColor(Color.DKGRAY);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawRect(barX, barY, barX + barWidth, barY + barHeight, paint);

                // Change color depending on health level
                if (playerHealth > 60) {
                    paint.setColor(Color.GREEN);
                }
                else if (playerHealth > 30) {
                    paint.setColor(Color.YELLOW);
                }
                else {
                    paint.setColor(Color.RED);
                }

                // Draw current health
                canvas.drawRect(
                        barX,
                        barY,
                        barX + (barWidth * playerHealth / MAX_HEALTH),
                        barY + barHeight,
                        paint
                );

                // Draw border
                paint.setColor(Color.WHITE);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3);
                canvas.drawRect(barX, barY, barX + barWidth, barY + barHeight, paint);

                // Draw health text
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(28);
                canvas.drawText(playerHealth + "%", screenX / 2, barY + 24, paint);

                paint.setTextAlign(Paint.Align.LEFT);
            }

            /*
            If the game has not started yet, draw a start screen.
            We use a dark overlay so the title text is easy to see.
            */
            if (!gameStarted) {

                // Draw a semi-transparent dark overlay
                paint.setColor(Color.argb(180, 0, 0, 0));
                canvas.drawRect(0, 0, screenX, screenY, paint);

                // Draw centered text
                paint.setColor(Color.WHITE);
                paint.setTextAlign(Paint.Align.CENTER);

                // Draw title
                paint.setTextSize(100);
                canvas.drawText("HIGHWAY ESCAPE", screenX / 2, screenY / 2 - 80, paint);

                // Draw start instruction
                paint.setTextSize(50);
                canvas.drawText("Tap to Start", screenX / 2, screenY / 2 + 20, paint);

                // Draw best score
                paint.setTextSize(40);
                canvas.drawText("Best: " + bestScore, screenX / 2, screenY / 2 + 100, paint);

                // Set text alignment back to left for future drawing
                paint.setTextAlign(Paint.Align.LEFT);
            }

            /*
            Draw the current score and the best score
            while the game is running.
            */
            if (gameStarted && !gameOver) {
                paint.setColor(Color.WHITE);
                paint.setTextSize(50);
                paint.setTextAlign(Paint.Align.LEFT);

                // Draw current score
                canvas.drawText("Score: " + score, 40, 80, paint);

                // Draw best score below it
                canvas.drawText("Best: " + bestScore, 40, 140, paint);
            }

            /*
            If the game is over, draw a dark overlay and
            display the Game Over message in the center.

            The overlay makes the text easier to read.
            */
            if (gameOver) {

                // Draw a semi-transparent dark overlay
                paint.setColor(Color.argb(180, 0, 0, 0));
                canvas.drawRect(0, 0, screenX, screenY, paint);

                // Draw centered text
                paint.setColor(Color.WHITE);
                paint.setTextAlign(Paint.Align.CENTER);

                // Main Game Over message
                paint.setTextSize(100);
                canvas.drawText("GAME OVER", screenX / 2, screenY / 2 - 80, paint);

                // Draw final score
                paint.setTextSize(60);
                canvas.drawText("Score: " + score, screenX / 2, screenY / 2 + 20, paint);

                // Draw best score
                canvas.drawText("Best: " + bestScore, screenX / 2, screenY / 2 + 90, paint);

                /*
                Draw Replay Button
                */
                paint.setColor(Color.GREEN);
                canvas.drawRect(replayButton, paint);

                paint.setColor(Color.WHITE);
                paint.setTextSize(40);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("REPLAY", screenX / 2, screenY / 2 + 170, paint);

            /*
             Draw Quit Button
            */
                paint.setColor(Color.RED);
                canvas.drawRect(quitButton, paint);

                paint.setColor(Color.WHITE);
                paint.setTextSize(40);
                paint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("QUIT", screenX / 2, screenY / 2 + 285, paint);

                // Set alignment back to left for future drawing
                paint.setTextAlign(Paint.Align.LEFT);
            }

            /*
            Crash flash effect.

            When the player crashes we briefly flash the screen red.
            */
            if (crashTimer > 0) {

                paint.setColor(Color.argb(150, 255, 0, 0));
                canvas.drawRect(0, 0, screenX, screenY, paint);

                crashTimer--;
            }

            // Unlock and display the frame
            ourHolder.unlockCanvasAndPost(canvas);
        }
    }

    /*
    Function Name: onTouchEvent()

    Description:
    Handles player touch input during the game. Touching the screen
    can start the game, move the player car left or right between lanes,
    or activate replay and quit buttons when the game is over.

    Inputs:
    MotionEvent event – contains the position and type of screen touch.

    Outputs:
    Updates the player car lane position or triggers game actions.

    Called By:
    Android system when the user touches the screen.

    Calls:
    playerCar.moveLeft()
    playerCar.moveRight()
    restartGame()
    */
    @Override
    public boolean onTouchEvent(MotionEvent event) {

        if (event.getAction() == MotionEvent.ACTION_DOWN) {

            /*
             If the game has not started yet,
             tapping the screen will begin the game.
            */
            if (!gameStarted) {
                gameStarted = true;
                return true;
            }

            if (gameOver) {

                int touchX = (int) event.getX();
                int touchY = (int) event.getY();

                // If player taps replay button
                if (replayButton.contains(touchX, touchY)) {
                    restartGame();
                }

                // If player taps quit button
                else if (quitButton.contains(touchX, touchY)) {
                    ((android.app.Activity)getContext()).finish();
                }

                return true;
            }

            /*
             If the game is running, tapping the left half
             of the screen moves the player left.
            */
            if (event.getX() < screenX / 2) {
                playerCar.moveLeft(laneX);
            }
            /*
             If the tap is on the right half of the screen,
             move the player right.
            */
            else {
                playerCar.moveRight(laneX);
            }
        }

        return true;
    }

    /*
     control()

     This pauses the loop very briefly.
     About 17 ms gives us roughly 60 FPS.
    */
    private void control() {
        try {
            Thread.sleep(17);
        } catch (InterruptedException e) {
        }
    }

    /*
    Function Name: pause()

    Description:
    Stops the game loop safely when the game is paused or the
    application is minimized.

    Inputs:
    None

    Outputs:
    Stops the game thread and prevents the game from continuing
    to update.

    Called By:
    MainActivity when the game activity is paused.

    Calls:
    Thread.join()
    */
    public void pause() {
        playing = false;

        if (gameThread != null) {
            try {
                gameThread.join();
            } catch (InterruptedException e) {
            }
            gameThread = null;
        }
    }

    /*
    Function Name: resume()

    Description:
    Restarts the game loop when the application returns to the
    foreground. A new game thread is created if one is not already running.

    Inputs:
    None

    Outputs:
    Starts the game loop and allows the game to update and draw again.

    Called By:
    MainActivity when the game activity resumes.

    Calls:
    Thread.start()
    */
    public void resume() {
        if (gameThread == null || !gameThread.isAlive()) {
            playing = true;
            gameThread = new Thread(this);
            gameThread.start();
        }
    }

    /*
    Function Name: restartGame()

    Description:
    Resets the game after the player loses. This restores the game
    to its starting state by resetting the score, player health,
    difficulty level, road animation, and positions of traffic
    vehicles and potholes.


    Outputs:
    Resets the game state so the player can begin a new game.

    Called By:
    onTouchEvent() when the replay button is pressed.

    Calls:
    resetPosition()
    updateHitbox()
    */
    private void restartGame() {

        // Reset score
        score = 0;

        // Reset game state
        gameOver = false;
        gameStarted = true;

        // Reset player health
        playerHealth = MAX_HEALTH;

        // Reset screen shake
        shakeTimer = 0;

        // Reset road animation
        roadOffset = 0;

        // Reset difficulty back to normal
        difficultyMultiplier = 1.0f;
        roadSpeed = 20;

        // Put player back in the starting lane
        playerCar.currentLane = 1;
        playerCar.x = laneX[1];
        playerCar.updateHitbox();

        // Reset all traffic cars above the screen
        for (int i = 0; i < trafficCars.size(); i++) {
            int lane = random.nextInt(4);

            /*
             Start each traffic car above the screen again
             so the game begins cleanly.
            */
            int startY = -((i + 1) * 600);

            trafficCars.get(i).resetPosition(laneX[lane], startY);
        }

        // Reset all potholes above the screen
        for (int i = 0; i < potholes.size(); i++) {
            int lane = random.nextInt(4);
            potholes.get(i).x = laneX[lane];
            potholes.get(i).y = -((i + 1) * 1000);
            potholes.get(i).updateHitbox();
        }
    }

    /*
    Function Name: isLaneSafe()

    Description:
    Checks whether a lane is safe for spawning a new traffic vehicle.
    A lane is considered unsafe if another vehicle is already too
    close to the top of the screen in that same lane.

    Inputs:
    laneIndex – the lane being checked
    minDistance – the minimum spacing required between vehicles

    Outputs:
    Returns true if the lane is safe for spawning a vehicle,
    otherwise returns false.

    Called By:
    update() when respawning traffic vehicles.

    Calls:
    None
    */
    private boolean isLaneSafe(int laneIndex, int minDistance) {

        int lanePosition = laneX[laneIndex];

        for (TrafficCar otherCar : trafficCars) {

        /*
         Check if another car is already in the same lane
         and still close to the top of the screen.
        */
            if (otherCar.x == lanePosition && otherCar.y < minDistance) {
                return false;
            }
        }

        return true;
    }
}