package com.example.highwayescape;

import android.graphics.Rect;
import java.util.Random;

/*
Class Name: TrafficCar

Description:
Represents traffic vehicles that the player must avoid.
Each vehicle moves downward toward the player and is
respawned above the screen after leaving the road.

Inputs:
Lane assignment and speed values.

Outputs:
Updated position and hitbox used for collision detection.

Called By:
GameView during game updates.

Calls:
resetPosition()
updateHitbox()
*/

public class TrafficCar {

    // Position of the vehicle
    int x;
    int y;

    // Size of the vehicle
    int width;
    int height;

    // Speed of the vehicle
    int speed;

    // Type of vehicle: car, truck, or motorcycle
    String type;

    // Rectangle used for collision detection
    Rect hitbox;

    // Random object used for choosing type and speed
    Random random;

    /*
     Constructor

     screenX = screen width
     laneX = x position for the lane where the vehicle will spawn
    */
    public TrafficCar(int screenX, int laneX) {

        random = new Random();

        x = laneX;
        y = -200;

        // Randomly choose what kind of vehicle this will be
        setVehicleType();

        // Create hitbox
        hitbox = new Rect(x, y, x + width, y + height);
    }

    /*
     setVehicleType()

     Randomly decides whether this traffic object is:
     - a car
     - a truck
     - a motorcycle

     Each type has its own size and speed.
    */
    private void setVehicleType() {

        int vehicleChoice = random.nextInt(3);

        // Type 0 = car
        if (vehicleChoice == 0) {
            type = "car";
            width = 120;
            height = 200;
            speed = random.nextInt(6) + 12; // medium speed
        }

        // Type 1 = truck
        else if (vehicleChoice == 1) {
            type = "truck";
            width = 140;
            height = 260;
            speed = random.nextInt(4) + 9; // slower
        }

        // Type 2 = motorcycle
        else {
            type = "motorcycle";
            width = 80;
            height = 160;
            speed = random.nextInt(8) + 15; // faster
        }
    }

    /*
     update()

     Moves the traffic vehicle downward.
    */
    public void update() {
        y += speed;
        updateHitbox();
    }

    /*
     resetPosition()

     Sends the traffic vehicle back above the screen
     so it can come down again as a new obstacle.

     laneX = new lane position
     startY = new y position above the screen
    */
    public void resetPosition(int laneX, int startY) {
        x = laneX;
        y = startY;

        // Randomly choose a new type each time it respawns
        setVehicleType();

        updateHitbox();
    }

    /*
     updateHitbox()

     Updates the rectangle used for collision detection.
    */
    public void updateHitbox() {
        hitbox.left = x;
        hitbox.top = y;
        hitbox.right = x + width;
        hitbox.bottom = y + height;
    }
}