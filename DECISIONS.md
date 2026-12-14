Vihitha Kumar 
Twist: Save and Resume, a pause menu will have an option to save the entire state of the game and resume later from that exact moment. 
Decomposition (Step : Oracle):
1. Level 1 Maze Layout generated: Eyes
2. Kaneya (Player) renders + animation + arrow-key movement: Eyes (& focus trap)
3. Maze walls block, Tokens collect and update score: Test
4. Level 1 Guard Asteroid Movement (Patrols) + Lose Condition: Eyes + Test
5. Victory Condition + Restart: Test/Run
6. Level 2 Maze Layout Generated: Eyes
7. Timer set to 60 secs + Lose condition (Timer runs out): Eyes + Test/Run
8. Victory Condition + Restart: Test/Run
9. Level 3 Maze Layout Generated: Eyes
10. Timer set to 90 secs + Black Hole Opponent Movement (Chases) + Lose Condition: Eyes + Test
11. Title Screen + Ending Screen + Level Up Screens: Eyes + Test
13. Pause Menu: Test
12. Twist: Save and Resume from the Level Up Screen: Test
13. Twist: Save and Resume from within each level.

Tour (Requirement: Where to see it):
1. 2 kinds of opponents: Level 1 guard asteroid patrols and protects a token, level 3 black hole chases player until maze exit.
2. 3 kinds of things in the world: Maze walls block, must collect all tokens to beat level, doors open to give you a piece of the map, to use to beat the game as a whole.
3. 3 stages: Level 1, 2, 3. Press Pause to access Pause menu, and then arrow button to skip to the next level.
4. Animation: Kaneya has a 2-frame walk cycle, Guard has a 2-frame walk cycle, Black Hole's shimmer changes
5. Twist: Save and Resume, from any point in the game.

Decision Log:
Entry 1: Rendering and Coding Asteroid Free Movement

Prompt: refer to game_context.md for context. render the asteroid in, and make it patrol the row of floor tiles below the token kinda fast.
Result: ACCEPTED the first diff; Agent created Asteroid.java, a new Sprite implementation for the Asteroid guard, and had him patrol back and forth at 3.5px/tick. Then wired Asteroid into the level through Level1.createAsteroid() method that it created. Updated GamePanel and Main accordingly. Did not touch any other files.
Verified By: Ran java Main.java, Asteroid faced the wrong way both ways when walking, agent had reported successful flipping of image. 
Went Wrong: Knowledge gap. Told it the symptom (“he walks opposite facing, flip the images as they are now”), Fixed the facing in Asteroid.draw(), checked over the changes to see whether it actually flipped the images, then ran again, and it faced correctly.

Entry 2: Add Token Collision Detection and Score Display

Prompt: refer to game_context.md for context
add in collision detection to the tokens scattered around the map, so that as kaneya touches them, they pick up. write text at the top of the screen saying score: # and update this display based on how many tokens have been picked up.
Result: ACCEPTED the first diff; Agent added a collected flag to Token.java to mark tokens as picked up, added logic to draw() to skip rendering if the token was marked as collected, and added isCollected(), markCollected(), and overlaps(left, right, top, bottom) to Token.java. Also added getBounds() to Player.java for collision detection. To keep track of score, added Arraylist<Token> tokens and int score field to GamePanel.java, and a checkTokenPickups() method, writing logic to increment score and tokens when tokens collected. Wired necessary logic in Main.java.
Verified by: Ran java Main.java, ran Kaneya into the tokens, collected properly, and score updated correctly.
Went Wrong: Nothing. 

Entry 3: Write JUnit Tests for Maze Exit Logic

Prompt: refer to game_context.md for context. write junit test cases for the exit logic for level1, ie you can only exit if the player collected 3/3 tokens in the level. any less and it would fail.
Result: REJECTED the first diff; Agent bruteforced the tests, instead of truly checking the logic behind them. Added too many redundant tests that could be wrapped up into 1 if it was actually checking logic. Re-prompted: “so dont just bruteforce the tests, go in and combine exitdenied with zero, one, and two tokens into 1 thats just exitdenied with less than three tokens.”, ACCEPTED the next diff; Agent combined redundant tests into 1 to actually test logic.
Verified By: Looking over the tests to make sure they were actually accurate.
Went Wrong: Nothing (the second diff).

Entry 4: Building Level 2 Maze and Rendering in Kaneya

Prompt: refer to game_context.md. build my game's level 2 maze. it should come up when the user presses the next level button on the level up page for level 1. level 2 should have a more complex maze than level 1, with multiple paths that look like the 'correct' path to reach the exit. also render in kaneya at the start. do not render the tokens in or any of the additional things yet (we will do that later, once the maze layout has been approved).
Result: ACCEPTED first diff; Agent added a braid() method to Maze.java that added lots of loops to the maze, making more potential paths to confuse the user, created Level2.java and rendered in the grid and player, added a setNextLevelCallback() method to LevelUpPanel.java to connect Level 2 to the next button, and added showLevel2() to Main.java and a swapContent helper. 
Verified by: Ran java Main.java, clicked next level, worked fine. I wanted the maze to be a little more complex, it still felt too simple.
Went Wrong: Spec gap. Re-prompted (“add in a few more dead-end paths to the maze layout, its still a bit too easy, especially with the tokens being close to the path”). Agent lowered braid probability (less loops, more dead ends), and added a growDeadEnds() method to Maze.java for more dead ends, and wired that into Level 2. Accepted after this, it looked and felt more complex.

Entry 5: Creating Game Start Screen and Instructions and Start Buttons

Prompt: refer to game context.md for context. create my game's start screen, using the startupscreen png as the background. add in the text 'Hello? World?' in big letters under the picture of the planet, and below that add 2 buttons: instructions, and start. for the instructions button: add this as a popup that you can close by pressing an x button in the top corner. in the popup add this text: (Popup Text). 
Result: ACCEPTED the first diff; Agent created StartScreenPanel.java and added all necessary GUI implementations, and updated Main.java to load this screen upon launch. Also added InstructionsDialog.java to come up when button pressed.
Verified By: Ran java Main.java, appeared before Level 1, clicked on Instructions button, couldn’t see all the text (was getting awkwardly cut off).
Went Wrong: Knowledge gap. Told it the symptom (“the text doesnt fit in the instructions popup, ensure all letters are present”). Went wrong again, so re-prompted again (“still not fitting, split into new lines if necessary”). This time it pre-split each line in InstructionsDialog.java, tried again, and it worked.

Entry 6: Resetting game after win

Prompt: refer to game context.md for context. now connect the reset game button on the win panel to restart the whole game from the beginning (start screen).
Result: ACCEPTED the first diff; Agent added resetCallback field to WinPanel.java and setResetCallback(Runnable) method to connect to start screen again. Also wired in necessary logic into Main.java through win.setResetCallback(() -> showStartScreen(frame)). 
Verified By: Ran java Main.java, clicked reset on the win screen, brought me back to a completely reset game. 
Went Wrong: Nothing.

Entry 7: Twist: Save and Resume Part 1

Prompt: refer to game context.md and decisions.md for context. add in a button to the level up screens for saving and resuming the game where the player left off. at each level up page, it should return the user to that level when restarted until the win stage, at which point the user should reset the game and the state of the game is completely reset (the user will not return again to the win stage).
Result: ACCEPTED the first diff; Agent created SaveManager.java, a helper that saves game state, and updated LevelUpPanel, StartScreenPanel, and Main accordingly.
Verified By: Ran java Main.java, saved and quit from each level up screen, but saw that it also let you start a new game when you had one going, which exhausted the heap space.
Went Wrong: Knowledge gap-ish. Added this prompt (“add a feature where you cant start a new game if you have one running so that you dont run out of heap space.”). Agent tried to add safeguards, didn’t really get the logic I was trying to say, so had to re-prompt (“so that didnt change anything, i meant when you save and quit and go back to the start screen, i shouldnt be able to press start and start a new game”). This time it worked well.

Entry 8: Twist Save and Resume Part 2

Prompt: now add a second save and resume feature, but for each level's gameplay. so when i click it it should do all the same things as the level up screen one does (start doesnt work anymore, etc.). when its pressed in a level the level should pause exactly how it is (any timers going should PAUSE not reset, any opponents should freeze in their current spots, kaneya should also freeze in her current spot, and the tokens collected should remain collected and the tokens yet to be collected should remain uncollected, and when resume is clicked, the level should NOT reset all the way and return to its state before clicking the button. this should appear on each level
Result: ACCEPTED first diff; added pausedPanel/pausedLevel fields to Main.java that freeze the game in place when save and quit is pressed. Wired necessary logic into resumeGame to reattach saved panel and level information and call resume() to continue. If restarted fully, starts at the level stopped at. 
Verified By: Ran java Main.java and tested by looking at the results, but also asked Agent to write JUnit test cases (“write junit test cases testing the logic for the save and resume feature--5 of them. before generating, tell me what youre going to test so i can approve it”). Added No save, Level-up screen save, Win-stage No save, In-level correctly pauses, and In-level resume correctly resumes exactly where left off. 
Went wrong: Nothing.


