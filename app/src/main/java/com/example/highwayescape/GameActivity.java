package com.example.highwayescape;

import android.app.Activity;
import android.graphics.Point;
import android.os.Bundle;
import android.view.Display;

/*
Program Name: GameActivity.java

Description:
This class starts the Highway Escape game. It creates the GameView
object that contains the main game loop and displays it on the screen.
The Activity also manages the game lifecycle by pausing and resuming
the game thread when the app is minimized or reopened.

Inputs:
Screen dimensions obtained from the Android device display.

Outputs:
Displays the GameView which renders the entire game on the screen.

Called By:
Android operating system when the application launches.

Calls:
GameView()
setContentView()
pause()
resume()
*/

public class GameActivity extends Activity {

    // This will hold our custom game view
    private com.example.highwayescape.GameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        /*
         We need to know the size of the device screen so the game
         can place objects correctly (cars, road, traffic, etc.)
        */

        Display display = getWindowManager().getDefaultDisplay();

        // Point object will store width and height of the screen
        Point size = new Point();

        // getSize() fills the Point object with screen dimensions
        display.getSize(size);

        /*
         Now we create our GameView object.

         We pass:
         - this (the context of the app)
         - screen width
         - screen height
        */
        gameView = new GameView(this, size.x, size.y);

        /*
         setContentView() tells Android what to draw on the screen.

         Instead of using an XML layout, we are directly using
         our GameView class which will draw the entire game.
        */
        setContentView(gameView);
    }

    /*
     onPause() is called when the app is minimized
     or the user switches to another app.

     We pause the game thread so it doesn't keep running
     in the background.
    */
    @Override
    protected void onPause() {
        super.onPause();
        gameView.pause();
    }

    /*
     onResume() is called when the user returns to the game.

     We restart the game thread here.
    */
    @Override
    protected void onResume() {
        super.onResume();
        gameView.resume();
    }
}