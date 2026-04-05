package com.example.highwayescape;

import android.graphics.Rect;

/*
Class Name: PlayerCar

Description:
Represents the player's vehicle in the Highway Escape game.
This class stores the position of the car, the lane it is in,
and its collision hitbox used for crash detection.

Inputs:
Lane movement commands from the player.

Outputs:
Updated car position and collision area.

Called By:
GameView during gameplay.

Calls:
updateHitbox()
*/

public class PlayerCar {

    // X and Y position of the car
    int x;
    int y;

    // Width and height of the car
    int width = 120;
    int height = 200;

    /*
     currentLane keeps track of which lane the player is in.

     We will use:
     lane 0 = far left
     lane 1 = left-middle
     lane 2 = right-middle
     lane 3 = far right
    */
    int currentLane = 1;

    // Rectangle used for collision detection
    Rect hitbox;

    /*
     Constructor

     screenX = width of the screen
     screenY = height of the screen

     The car starts near the bottom of the screen.
    */
    public PlayerCar(int screenX, int screenY) {

        x = screenX / 2;
        y = screenY - 300;

        // Create the hitbox
        hitbox = new Rect(x, y, x + width, y + height);
    }

    /*
     moveLeft()

     Moves the car one lane to the left,
     but only if it is not already in the far left lane.
    */
    public void moveLeft(int[] laneX) {
        if (currentLane > 0) {
            currentLane--;
            x = laneX[currentLane];
            updateHitbox();
        }
    }

    /*
     moveRight()

     Moves the car one lane to the right,
     but only if it is not already in the far right lane.
    */
    public void moveRight(int[] laneX) {
        if (currentLane < 3) {
            currentLane++;
            x = laneX[currentLane];
            updateHitbox();
        }
    }

    /*
     updateHitbox()

     Updates the rectangle used for collision detection.
     Must be called whenever the car moves.
    */
    public void updateHitbox() {
        hitbox.left = x;
        hitbox.top = y;
        hitbox.right = x + width;
        hitbox.bottom = y + height;
    }
}