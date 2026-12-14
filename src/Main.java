import java.awt.*;
import java.util.ArrayList;
import javax.swing.*;

public class Main {

    // The level GamePanel that was frozen mid-play via the in-level "Save &
    // Quit" button. Kept alive (not garbage collected) so that choosing "Resume"
    // on the title screen re-attaches this exact panel and unpauses it,
    // continuing from the moment it was saved (opponents, Kaneya, countdown and
    // token states all preserved). This GUI reference can only live here (in
    // Main), but all the *decisions* about how/where to resume are delegated to
    // the window-free {@link GameSession} below so that logic is unit-testable.
    private static GamePanel pausedPanel = null;

    // Window-free holder of the Save & Resume decision logic (see GameSession).
    private static final GameSession session = new GameSession();

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
        createGUI();
    }

    /*
     * Declares the invokeLater()
     * Sets up the JFrame and shows the start (title) screen to begin. The frame
     * swaps its content as the player advances through screens and levels.
     */
    private static void createGUI() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("Hello? World?");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);

            // Show the start screen; the frame swaps its content as the game moves on.
            showStartScreen(frame);

            // Set up the frame parameters and make visible
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    /**
     * Builds and installs the start (title) screen. The "Instructions" and
     * "Start" buttons are present but intentionally have no action listeners
     * yet; their behavior is wired up in a later task.
     */
    private static void showStartScreen(JFrame frame) {
        frame.setTitle("Hello? World?");
        StartScreenPanel start = new StartScreenPanel();
        // Clicking "Start" begins a fresh run: any previous save is discarded and
        // the game loads Level 1.
        start.setStartCallback(() -> {
            // Starting a fresh game discards any in-progress level and save.
            SaveManager.clearSave();
            pausedPanel = null;
            session.clear();
            showLevel1(frame);
        });
        // Clicking "Resume" (only present when a save exists) continues the game.
        // The save is intentionally left in place so that if the player saves
        // again later it is simply overwritten.
        start.setResumeCallback(() -> resumeGame(frame));
        swapContent(frame, start);
    }

    /**
     * Resumes the saved game. If a level was frozen in-session via the in-level
     * "Save & Quit" button, that exact {@link #pausedPanel} is re-attached and
     * unpaused so play continues from the moment it stopped. Otherwise (e.g. the
     * app was restarted) the saved level is loaded fresh, preserving the
     * original level-up screen save & resume behavior.
     */
    private static void resumeGame(JFrame frame) {
        int savedLevel = SaveManager.loadLevel();
        // GameSession decides whether to reattach the frozen in-level snapshot
        // (which preserves the exact paused state) or load a fresh level.
        if (session.resumeFromSnapshot() && pausedPanel != null) {
            GamePanel panel = pausedPanel;
            // Clear the saved reference before re-attaching; the panel becomes
            // the active game again and is no longer "paused".
            pausedPanel = null;
            session.consumeSnapshot();
            swapContent(frame, panel);
            panel.resume();
            return;
        }
        showLevelForResume(frame, session.resumeTargetLevel(savedLevel));
    }

    /**
     * Dispatches to the correct level loader when resuming from a save. Falls
     * back to Level 1 for any unrecognized saved level so the player is never
     * stranded on the title screen.
     */
    private static void showLevelForResume(JFrame frame, int level) {
        switch (level) {
            case 2:
                showLevel2(frame);
                break;
            case 3:
                showLevel3(frame);
                break;
            case 1:
            default:
                showLevel1(frame);
                break;
        }
    }

    /**
     * Builds the Level 1 game panel and installs it in the frame. On level
     * completion (reaching the exit with all tokens, or Skip Level) it shows
     * the Level Up panel, whose "Next →" button loads Level 2.
     */
    private static void showLevel1(JFrame frame) {
        frame.setTitle("Kaneya - Level 1: The Purple Solar System");

        // Dark purple space background color (matches the theme)
        GamePanel panel = new GamePanel(Color.decode("#160a24"));

        // Build the static Level 1 scene (seeded maze + tokens + exit)
        Level1 level = new Level1();
        ArrayList<Sprite> sprites = level.buildSprites();
        for (Sprite s : sprites) {
            panel.addSprite(s);
            if (s instanceof Token) {
                panel.addToken((Token) s);
            }
        }

        // Add the controllable player (Kaneya) so arrow keys move them
        // smoothly through the maze with wall collision.
        panel.setPlayer(level.createPlayer());

        // Add the guard asteroid patrolling the row below the plaza token.
        // Touching it cuts to the black "pushed out of orbit" screen and then
        // restarts the same level (same flow as the Level 3 black-hole catch).
        panel.setAsteroid(level.createAsteroid());
        panel.setCaughtMessage("Asteroid pushed you out of orbit! Try again.");

        // Bottom-of-screen caption describing the level's objective.
        panel.setLevelLabel("Level 1: Don't run into the guard asteroid!");

        // Configure exit detection: when Kaneya reaches the exit with
        // score 3, show the Level Up panel replacing the game panel.
        int[] exitCell = level.getExitCell();
        panel.setExit(exitCell[0], exitCell[1], Level1.TILE,
                      level.getOffsetX(), level.getOffsetY());
        panel.setLevelCompleteCallback(() -> {
            LevelUpPanel levelUp = new LevelUpPanel();
            // Pressing "Next →" on the Level 1 completion screen loads Level 2.
            levelUp.setNextLevelCallback(() -> showLevel2(frame));
            // Pressing "Save & Quit" records Level 2 as the resume point and
            // returns to the title screen so the player can pick up here later.
            levelUp.setSaveQuitCallback(() -> {
                // Advancing past Level 1, so any frozen in-level snapshot is
                // discarded; the resume point becomes Level 2.
                pausedPanel = null;
                session.clear();
                SaveManager.saveLevel(2);
                showStartScreen(frame);
            });
            swapContent(frame, levelUp);
        });

        // In-level "Save & Quit": freeze this exact panel and remember it so
        // "Resume" continues from this precise moment rather than restarting.
        panel.setSaveQuitCallback(() -> {
            pausedPanel = panel;
            session.freezeSnapshot();
            SaveManager.saveLevel(1);
            showStartScreen(frame);
        });

        // Make the panel a fixed size that matches the background art
        panel.setPreferredSize(new Dimension(Level1.SCREEN_W, Level1.SCREEN_H));
        panel.setMaximumSize(panel.getPreferredSize());
        panel.setMinimumSize(panel.getPreferredSize());

        swapContent(frame, panel);
        // Give the panel keyboard focus so arrow keys move Kaneya right away.
        panel.requestFocusInWindow();
    }

    /**
     * Builds the Level 2 game panel and installs it in the frame. For now this
     * renders only the (more complex, braided) maze layout plus Kaneya at the
     * start so the grid can be approved. Tokens, exit, timer and the chasing
     * black hole are intentionally not added yet.
     */
    private static void showLevel2(JFrame frame) {
        frame.setTitle("Kaneya - Level 2: The Blue Solar System");

        GamePanel panel = new GamePanel(Color.decode("#101a3a"));

        // Build the static Level 2 maze scene (larger, braided layout + tokens).
        Level2 level = new Level2();
        for (Sprite s : level.buildSprites()) {
            panel.addSprite(s);
            if (s instanceof Token) {
                panel.addToken((Token) s);
            }
        }

        // Add the controllable player (Kaneya) at the maze start.
        panel.setPlayer(level.createPlayer());

        // 60-second countdown; starts the moment Kaneya first moves off the start.
        panel.setTimer(60);

        // Bottom-of-screen caption describing the level's objective.
        panel.setLevelLabel("Level 2: Collect all the tokens before time runs out!");

        // Configure exit detection: reaching the exit with all 3 tokens (and the
        // timer not expired) shows the Level 2 completion screen. GamePanel only
        // fires this when the player is on the exit tile with score 3 and the
        // countdown has not hit 0.
        int[] exitCell = level.getExitCell();
        panel.setExit(exitCell[0], exitCell[1], Level2.TILE,
                      level.getOffsetX(), level.getOffsetY());
        panel.setLevelCompleteCallback(() -> {
            // Identical to the Level 1 panel but revealing two collected map pieces.
            LevelUpPanel levelUp = new LevelUpPanel(
                new String[] {"Maze_Piece1 (1).png", "Maze_Piece2 (1).png"});
            // Pressing "Next →" on the Level 2 completion screen loads Level 3.
            levelUp.setNextLevelCallback(() -> showLevel3(frame));
            // Pressing "Save & Quit" records Level 3 as the resume point and
            // returns to the title screen so the player can pick up here later.
            levelUp.setSaveQuitCallback(() -> {
                // Advancing past Level 2, so any frozen in-level snapshot is
                // discarded; the resume point becomes Level 3.
                pausedPanel = null;
                session.clear();
                SaveManager.saveLevel(3);
                showStartScreen(frame);
            });
            swapContent(frame, levelUp);
        });

        // In-level "Save & Quit": freeze this exact panel and remember it so
        // "Resume" continues from this precise moment rather than restarting.
        panel.setSaveQuitCallback(() -> {
            pausedPanel = panel;
            session.freezeSnapshot();
            SaveManager.saveLevel(2);
            showStartScreen(frame);
        });

        panel.setPreferredSize(new Dimension(Level2.SCREEN_W, Level2.SCREEN_H));
        panel.setMaximumSize(panel.getPreferredSize());
        panel.setMinimumSize(panel.getPreferredSize());

        swapContent(frame, panel);
        panel.requestFocusInWindow();
    }

    /**
     * Builds the Level 3 game panel and installs it in the frame: the most
     * complex maze, the three off-path tokens, Kaneya at the start, and the
     * chasing black hole opponent. The black hole starts in the lower-left, moves
     * just slower than Kaneya (so it can corner but not outrun her), obeys the
     * same wall rules, and restarts the level ("Black Hole Alert! Try Again.")
     * if it catches her.
     */
    private static void showLevel3(JFrame frame) {
        frame.setTitle("Kaneya - Level 3: The Green Solar System");

        GamePanel panel = new GamePanel(Color.decode("#0f2a1a"));

        // Build the static Level 3 maze scene (largest, braided layout + exit).
        Level3 level = new Level3();
        for (Sprite s : level.buildSprites()) {
            panel.addSprite(s);
            if (s instanceof Token) {
                panel.addToken((Token) s);
            }
        }

        // Add the controllable player (Kaneya) at the maze start.
        panel.setPlayer(level.createPlayer());

        // Add the chasing black hole opponent (starts lower-left, slightly slower
        // than Kaneya, same wall rules). If it touches her, the level restarts
        // behind the "Black Hole Alert! Try Again." cut-away screen.
        panel.setBlackHole(level.createBlackHole());
        panel.setCaughtMessage("Black Hole Alert! Try Again.");

        // Bottom-of-screen caption describing the level's objective.
        panel.setLevelLabel("Level 3: Don't let the black hole catch up!");

        // Configure exit detection: GamePanel only fires the level-complete
        // callback when Kaneya is on the exit tile WITH all 3 tokens collected
        // (and the countdown not expired / not caught). That is the Level 3 win
        // condition, so reaching the exit with a full score shows the WIN screen.
        int[] exitCell = level.getExitCell();
        panel.setExit(exitCell[0], exitCell[1], Level3.TILE,
                      level.getOffsetX(), level.getOffsetY());
        panel.setLevelCompleteCallback(() -> {
            // Reaching the win stage ends the run: clear any saved progress and
            // any frozen in-level snapshot so the game fully resets and the
            // player never resumes into (or back to) a completed win screen.
            SaveManager.clearSave();
            pausedPanel = null;
            session.clear();
            // Identical layout to the level-up screen but titled "WIN!" with all
            // three map pieces revealed and a Reset Game button instead of "Next".
            WinPanel win = new WinPanel();
            // Pressing "Reset Game" returns to the start screen so the whole
            // game replays from the beginning.
            win.setResetCallback(() -> showStartScreen(frame));
            swapContent(frame, win);
        });

        // In-level "Save & Quit": freeze this exact panel and remember it so
        // "Resume" continues from this precise moment rather than restarting.
        panel.setSaveQuitCallback(() -> {
            pausedPanel = panel;
            session.freezeSnapshot();
            SaveManager.saveLevel(3);
            showStartScreen(frame);
        });

        panel.setPreferredSize(new Dimension(Level3.SCREEN_W, Level3.SCREEN_H));
        panel.setMaximumSize(panel.getPreferredSize());
        panel.setMinimumSize(panel.getPreferredSize());

        swapContent(frame, panel);
        panel.requestFocusInWindow();
    }

    /**
     * Replaces the frame's single child component with {@code next}, relayouts
     * the frame and gives focus to the new content if it is a game panel.
     *
     * Any outgoing {@link GamePanel} is disposed first so its ~60fps game loop
     * stops. This guarantees only one level ever runs at a time, preventing a
     * new game from being started while a previous one keeps ticking in the
     * background (which would otherwise leak timers and exhaust the heap).
     */
    private static void swapContent(JFrame frame, JComponent next) {
        Container content = frame.getContentPane();
        for (Component c : content.getComponents()) {
            if (c instanceof GamePanel) {
                ((GamePanel) c).dispose();
            }
            content.remove(c);
        }
        content.add(next);
        frame.revalidate();
        frame.repaint();
    }
}
