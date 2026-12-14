import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * KaneyaTests class
 * JUnit 5 tests for Level 1 of the space-themed maze game. Covers the
 * generated maze layout (connectivity, token placement) and the exit rule:
 * Kaneya may only complete the level when standing on the exit tile WITH all
 * 3 map-fragment tokens collected; any lower score is denied.
 *
 * @author Vihitha Kumar
 * @version December 12, 2026
 */
class KaneyaTests {

    // --- Maze layout tests (formerly MazeTest) ---

    private final Level1 level = new Level1();
    private final Maze maze = level.getMaze();

    @Test
    @DisplayName("Grid is an odd-sized rectangle derived from the logical cells")
    void testGridDimensions() {
        assertEquals(2 * maze.cellsW + 1, maze.gridW);
        assertEquals(2 * maze.cellsH + 1, maze.gridH);
    }

    @Test
    @DisplayName("Exit is reachable from start via a shortest path")
    void testExitReachable() {
        int[] start = level.getStartCell();
        int[] exit = level.getExitCell();
        int dist = maze.distFromStart(exit[0], exit[1]);
        assertTrue(dist > 0, "exit must be reachable and not equal to start");
    }

    @Test
    @DisplayName("Every floor cell is connected to the start (no isolated pockets)")
    void testAllFloorsConnected() {
        for (int r = 0; r < maze.gridH; r++) {
            for (int c = 0; c < maze.gridW; c++) {
                if (maze.isFloor(r, c)) {
                    assertTrue(maze.distFromStart(r, c) >= 0,
                            "floor cell (" + r + "," + c + ") is unreachable");
                }
            }
        }
    }

    @Test
    @DisplayName("Exactly three tokens are placed, all on walkable floor")
    void testTokensOnFloor() {
        List<int[]> tokens = level.getTokenCells();
        assertEquals(3, tokens.size());
        Set<String> seen = new HashSet<>();
        for (int[] t : tokens) {
            assertTrue(maze.isFloor(t[0], t[1]), "token placed on a wall");
            assertTrue(seen.add(t[0] + "," + t[1]), "duplicate token cell");
        }
    }


    // --- Exit rule tests ---

    private GamePanel panel;
    private Player player;

    @BeforeEach
    void setUp() {
        panel = new GamePanel(Color.BLACK);
        player = level.createPlayer();
        panel.setPlayer(player);
        // Place the exit tile directly under Kaneya's start cell so the
        // geometry check always passes; only the token score may gate it.
        int[] start = level.getStartCell();
        panel.setExit(start[0], start[1], Level1.TILE,
                      level.getOffsetX(), level.getOffsetY());
    }

    /**
     * Drops {@code count} tokens on top of the player and runs one pickup
     * pass, so the panel's internal score equals {@code count}.
     */
    private void collectTokens(int count) throws Exception {
        double[] b = player.getBounds();
        double cx = (b[0] + b[2]) / 2.0;
        double cy = (b[1] + b[3]) / 2.0;
        for (int i = 0; i < count; i++) {
            // Nudge each token 1px so the cells never coincide.
            int px = (int) (cx - Level1.TILE / 2.0) + i;
            int py = (int) (cy - Level1.TILE / 2.0) + i;
            panel.addToken(new Token("Level1_Token.png", px, py, Level1.TILE));
        }
        invokeNoArg("checkTokenPickups");
    }

    /** True if the panel would let the player exit right now. */
    private boolean checkExit() throws Exception {
        Method m = GamePanel.class.getDeclaredMethod("checkExitCollision");
        m.setAccessible(true);
        return (boolean) m.invoke(panel);
    }

    private void invokeNoArg(String name) throws Exception {
        Method m = GamePanel.class.getDeclaredMethod(name);
        m.setAccessible(true);
        m.invoke(panel);
    }

    @Test
    @DisplayName("Exit is denied when the player has collected fewer than 3 tokens")
    void testExitDeniedWithLessThanThreeTokens() throws Exception {
        for (int collected = 0; collected < 3; collected++) {
            setUp(); // fresh panel each round so tokens/score don't accumulate
            collectTokens(collected);
            assertFalse(checkExit(),
                    "exit must not open with " + collected + " token(s) collected");
        }
    }

    @Test
    @DisplayName("Exit is allowed once the player has collected 3/3 tokens")
    void testExitAllowedWithThreeTokens() throws Exception {
        collectTokens(3);
        assertTrue(checkExit(), "exit must open with all 3 tokens collected");
    }

    @Test
    @DisplayName("Exit stays denied with 3 tokens if the player is off the exit tile")
    void testExitDeniedAwayFromExitTile() throws Exception {
        // Move the exit to the real far corner, away from the player.
        int[] exit = level.getExitCell();
        panel.setExit(exit[0], exit[1], Level1.TILE,
                      level.getOffsetX(), level.getOffsetY());
        collectTokens(3);
        assertFalse(checkExit(),
                    "exit must not open unless the player is on the exit tile");
    }

    // --- Save & Resume logic tests (SaveManager + GameSession) ---
    // These verify the shared logic behind BOTH save paths: the level-up screen
    // "Save & Quit" and the in-level "Save & Quit". The persisted resume point is
    // owned by SaveManager, and the decision of WHICH level to open (and whether
    // a frozen in-level snapshot takes precedence) is owned by the window-free
    // GameSession, so a test can instantiate it directly -- no GUI/window needed.
    // Each test clears state up front so nothing leaks between tests.

    @Test
    @DisplayName("A fresh (or reset) game has no save to resume from")
    void testNoSaveByDefault() {
        SaveManager.clearSave();
        GameSession session = new GameSession();
        assertFalse(SaveManager.hasSave(),
                "a brand-new / reset game should report no saved progress");
        assertEquals(SaveManager.NO_SAVE, SaveManager.loadLevel(),
                "loadLevel must return the NO_SAVE sentinel when nothing is saved");
        // With no save, GameSession falls back to loading Level 1 so the player
        // is never stranded on the title screen.
        assertEquals(1, session.resumeTargetLevel(SaveManager.loadLevel()),
                "GameSession must fall back to Level 1 when nothing is saved");
        assertFalse(session.resumeFromSnapshot(),
                "no frozen snapshot should exist on a fresh session");
    }

    @Test
    @DisplayName("Saving a level makes it the resume target")
    void testSaveLevelBecomesResumeTarget() {
        SaveManager.clearSave();
        SaveManager.saveLevel(2);
        GameSession session = new GameSession();
        assertTrue(SaveManager.hasSave(),
                "after saving, the game should report a resumable save");
        assertEquals(2, session.resumeTargetLevel(SaveManager.loadLevel()),
                "GameSession must resume to the level that was just saved");
    }

    @Test
    @DisplayName("Saving a later level overwrites the earlier resume point")
    void testSaveOverwritesPrevious() {
        SaveManager.clearSave();
        GameSession session = new GameSession();
        // Level 1's level-up screen saves Level 2...
        SaveManager.saveLevel(2);
        // ...then Level 2's screen advances the save to Level 3.
        SaveManager.saveLevel(3);
        assertEquals(3, session.resumeTargetLevel(SaveManager.loadLevel()),
                "the most recent save must replace the previous resume target");
    }

    @Test
    @DisplayName("An in-level snapshot takes resume precedence over a level load")
    void testSnapshotTakesPrecedenceOverLevelLoad() {
        SaveManager.clearSave();
        GameSession session = new GameSession();
        SaveManager.saveLevel(2);

        // No snapshot yet: resume should open a freshly loaded level, not a
        // reattached one.
        assertFalse(session.resumeFromSnapshot());

        // The player freezes the level via the in-level "Save & Quit".
        session.freezeSnapshot();
        assertTrue(session.resumeFromSnapshot(),
                "once frozen, GameSession must prefer resuming the snapshot");
        assertTrue(session.hasSnapshot());

        // After the snapshot is reattached/consumed, back to level loading.
        session.consumeSnapshot();
        assertFalse(session.resumeFromSnapshot(),
                "a consumed snapshot must not be resumed again");
    }

    @Test
    @DisplayName("Reaching the win stage clears saved progress and the snapshot")
    void testWinStageResetsProgress() {
        SaveManager.clearSave();
        GameSession session = new GameSession();

        SaveManager.saveLevel(3);
        session.freezeSnapshot();
        assertTrue(SaveManager.hasSave(), "precondition: a save exists before winning");
        assertTrue(session.hasSnapshot(), "precondition: a snapshot exists before winning");

        // The win screen resets the game completely (mirrors Main's win logic).
        SaveManager.clearSave();
        session.clear();

        assertFalse(SaveManager.hasSave(),
                "after winning and resetting, no save should remain");
        assertEquals(SaveManager.NO_SAVE, SaveManager.loadLevel(),
                "a reset game must not resume into the completed win stage");
        assertFalse(session.hasSnapshot(),
                "a reset game must not carry over a frozen in-level snapshot");
    }
}
