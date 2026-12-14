import java.util.prefs.Preferences;

/**
 * SaveManager class
 * Tiny persistence helper that implements the game's Save & Resume twist. When
 * the player clicks "Save & Quit" on a level-up screen, the level they should
 * resume at is recorded here; when they click "Resume" on the title screen the
 * recorded level is loaded. The win (final) screen clears the save so the whole
 * game starts over from the beginning.
 *
 * The value is stored using the {@link Preferences} API, which writes to the
 * operating system's persistent settings store (the Windows registry, a plist
 * on macOS, an XML file on Linux). This keeps progress across program restarts
 * without depending on the current working directory or shipping a save file.
 *
 * @author Vihitha Kumar
 * @version December 13, 2026
 */
public final class SaveManager {

    // Shared backing store for this class's saved values.
    private static final Preferences PREFS =
        Preferences.userNodeForPackage(SaveManager.class);

    // Key under which the resume level number is stored.
    private static final String RESUME_LEVEL_KEY = "resumeLevel";

    // Sentinel returned by {@link #loadLevel()} when no game has been saved.
    public static final int NO_SAVE = -1;

    private SaveManager() {
        // Utility class: no instances.
    }

    /**
     * Records the level the player should resume at next time (typically the
     * level that follows the one whose level-up screen was used to save).
     *
     * @param level the 1-based level number to jump to on resume
     */
    public static void saveLevel(int level) {
        PREFS.putInt(RESUME_LEVEL_KEY, level);
    }

    /**
     * @return the previously saved resume level, or {@link #NO_SAVE} if none.
     */
    public static int loadLevel() {
        return PREFS.getInt(RESUME_LEVEL_KEY, NO_SAVE);
    }

    /**
     * @return true when a saved game is waiting to be resumed.
     */
    public static boolean hasSave() {
        return loadLevel() != NO_SAVE;
    }

    /**
     * Clears any saved progress. Called when the player reaches the win screen
     * so the game fully resets and they never resume into a completed run.
     */
    public static void clearSave() {
        PREFS.remove(RESUME_LEVEL_KEY);
    }
}
