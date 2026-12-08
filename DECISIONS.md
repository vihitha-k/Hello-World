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
12. Twist: Save and Resume: Test

Tour (Requirement: Where to see it):
1. 2 kinds of opponents: Level 1 guard asteroid patrols and protects a token, level 3 black hole chases player until maze exit.
2. 3 kinds of things in the world: Maze walls block, must collect all tokens to beat level, doors open to give you a piece of the map, to use to beat the game as a whole.
3. 3 stages: Level 1, 2, 3. Press Pause to access Pause menu, and then arrow button to skip to the next level.
4. Animation: Kaneya has a 2-frame walk cycle, Guard has a 2-frame walk cycle, Black Hole's shimmer changes
5. Twist: Save and Resume, from any point in the game.
