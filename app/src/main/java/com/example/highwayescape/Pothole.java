package com.example.highwayescape;

import android.graphics.Rect;

/*
 Pothole

 This class represents a pothole hazard on the road.

 Potholes spawn in a lane ahead of the player and move downward
 along with the road. If the player drives over one, the player
 loses health and the screen shakes briefly.
*/
public class Pothole {

    // Position of the pothole
    int x;
    int y;

    // Size of the pothole
    int width = 100;
    int height = 60;

    // Hitbox used for collision detection
    Rect hitbox;

    /*
     Constructor

     x = lane position
     y = starting vertical position
    */
    public Pothole(int x, int y) {
        this.x = x;
        this.y = y;

        hitbox = new Rect(x, y, x + width, y + height);
    }

    /*
     updateHitbox()

     Updates the pothole hitbox after movement.
    */
    public void updateHitbox() {
        hitbox.left = x;
        hitbox.top = y;
        hitbox.right = x + width;
        hitbox.bottom = y + height;
    }
}