Entry: Building Level 2 Maze and Rendering in Kaneya

Original Prompt: refer to game_context.md. build my game's level 2 maze. it should come up when the user presses the next level button on the level up page for level 1. level 2 should have a more complex maze than level 1, with multiple paths that look like the 'correct' path to reach the exit. also render in kaneya at the start. do not render the tokens in or any of the additional things yet (we will do that later, once the maze layout has been approved).

Agent’s Steps:
- Added a braid() method to Maze.java to remove dead-end paths to make multiple potential exit paths, adding to the complexity
- Created Level2.java and made a bigger, more complex maze compared to Level1.java using that braid method, and added in Kaneya to the start.
// Callback fired when the player clicks "Next →" on the level-up screen.
    private Runnable nextLevelCallback;
    /**
     * Registers a callback invoked when the "Next →" button is pressed. Wired
     * by Main to swap the level-up screen for the next level's GamePanel.
     */
    public void setNextLevelCallback(Runnable r) {
        this.nextLevelCallback = r;
    }

- Added a next level callback to LevelUpPanel to load in level 2 at the appropriate place
- Connected the Next -> button to the callback to call level 2 when pressed.
// Clicking "Next →" hands control back to Main, which swaps this screen
        // for the next level (Level 2).
        nextBtn.addActionListener(e -> {
            if (nextLevelCallback != null) {
                nextLevelCallback.run();
            }
        });
- Added logic to Main.java to support level transitions
- Compiled main sources to check for errors, and checked to make sure exit was still reachable. 

My verification: 
I ran java Main.java and clicked on the next level button. It failed at first due to a mistake I made on my end, but unknowingly, I told the agent that something was wrong. Before it changed anything, I double-checked and spotted my mistake, so I denied any changes. After that, I scanned the maze and concluded that it was a bit too simple still, and the braid method that the agent had produced took out many of the dead ends that would have made the maze more complicated. To recover, I re-prompted the agent, making sure I was as specific as possible with what I wanted it to change: “add in a few more dead-end paths to the maze layout, its still a bit too easy, especially with the tokens being close to the path”. It added in a growDeadEnds method and lowered the braid probability, making the maze more visually and playably complex. I was satisfied with the results this time. 
Comments for growDeadEnds method:
 /**
     * Grows {@code count} extra cul-de-sac branches into the maze to pad it with
     * tempting dead-end false paths. Each branch starts at a random interior
     * floor cell and walks a short, straight-ish dig into surrounding walls,
     * opening a corridor that terminates in a dead end (or joins existing floor
     * incidentally). Because branches start and end on the grid, connectivity of
     * the real solution path is preserved.
     *
     * @param count number of branches to attempt
     * @param minLen minimum / maximum branch length (in tiles)
     * @param seed   deterministic seed so the layout is reproducible
     */

Next time, I would make sure to be specific in the original prompt with what exactly I'm looking for with more technical terms. The first prompt, I just said that I wanted the level 2 maze to be 'more' complex than level 1, with multiple correct paths, but I could have been more specific to wanting more tempting dead-ends from the get-go. I also think I should double-check any local errors before jumping to blame the Agent-generated code, since I wasted ~10 minutes trying to check the agent's code instead of an error on my end.
