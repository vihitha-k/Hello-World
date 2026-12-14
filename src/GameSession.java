/**
 * GameSession class
 * A window-free controller that holds the pure decision logic for the game's
 * Save & Resume feature. It references no Swing/GUI types, so a test can
 * instantiate it directly and assert on the rules without a running program.
 * {@link Main} keeps one instance and asks it, for example, which level a
 * "Resume" should open and whether a frozen in-level snapshot takes precedence
 * over a freshly loaded level. Main still owns the actual GUI panel to
 * reattach, but the *decisions* live here where they are testable.
 *
 * Two independent save paths feed this session:
 *  - The level-up screen "Save & Quit", which records only the next level number
 *    (persisted by {@link SaveManager}).
 *  - The in-level "Save & Quit", which additionally freezes the running level so
 *    resuming continues from the exact saved moment; that is represented here by
 *    a "snapshot" being present.
 *
 * @author Vihitha Kumar
 * @version December 13, 2026
 */
public final class GameSession {

    // True when an in-level snapshot is frozen and waiting to be resumed.
    private boolean snapshotPresent;

    /**
     * Clears all session state. Called when starting a fresh game, advancing
     * past a level-up screen, or winning, so no stale snapshot lingers.
     */
    public void clear() {
        snapshotPresent = false;
    }

    /**
     * Records that a level has been frozen mid-play via the in-level
     * "Save & Quit" button and should be resumed rather than reloaded.
     */
    public void freezeSnapshot() {
        snapshotPresent = true;
    }

    /** @return true when a frozen in-level snapshot is waiting to be resumed. */
    public boolean hasSnapshot() {
        return snapshotPresent;
    }

    /**
     * Marks the snapshot as consumed once it has been reattached as the active
     * game, so the session no longer considers anything "frozen".
     */
    public void consumeSnapshot() {
        snapshotPresent = false;
    }

    /**
     * Decides whether "Resume" should reattach the in-level snapshot (true) or
     * open a freshly loaded level (false). The snapshot always wins because it
     * preserves the exact paused state (timer, opponents, tokens).
     *
     * @return true if the in-session snapshot should be resumed
     */
    public boolean resumeFromSnapshot() {
        return snapshotPresent;
    }

    /**
     * Determines the level to open when resuming without a snapshot (for
     * example after the app was restarted). Falls back to Level 1 when no valid
     * saved level is present so the player is never stranded on the title.
     *
     * @param savedLevel the level recorded by {@link SaveManager#loadLevel()}
     * @return the 1-based level to load fresh
     */
    public int resumeTargetLevel(int savedLevel) {
        if (savedLevel == SaveManager.NO_SAVE || savedLevel < 1) {
            return 1;
        }
        return savedLevel;
    }
}
