import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import javax.swing.*;

/**
 * GamePanel class
 * A class that extends JPanel
 * Constructor sets background color, initializes the sprite array, and starts an animation timer.
 *
 * It also owns keyboard input: a KeyListener records which arrow keys are held
 * down, and on every timer tick the panel steps the player (Kaneya) so movement
 * is continuous and smooth rather than tied to discrete key presses. The timer
 * runs at ~60fps for fluid motion.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

class GamePanel extends JPanel {
    // A list that contains the sprites to be animated
    private final ArrayList<Sprite> sprites;

    // The controllable player sprite (may be null until a level adds one).
    private Player player;

    // The guard asteroid (may be null until a level adds one).
    private Asteroid asteroid;

    // The chasing black hole opponent (may be null until a level adds one).
    private BlackHole blackHole;
    // True while the "caught by the opponent" cut-away screen is showing. The
    // level restarts itself shortly afterwards (same flow as the time-up screen).
    private boolean caught = false;
    // Message shown on the black cut-away screen when an opponent catches
    // Kaneya. Level 3 overrides this with its black-hole wording.
    private String caughtMessage = "Caught! Try again.";

    // Collectible tokens tracked for pickup collision + score.
    private final ArrayList<Token> tokens = new ArrayList<>();
    private int score = 0;

    // Level 3 reward: collecting a token briefly slows the chasing black hole.
    // Duration in seconds of the slowdown triggered on each pickup.
    private static final double BLACK_HOLE_SLOW_SECONDS = 3.0;

    // Codes of the keys currently held down (VK_UP/DOWN/LEFT/RIGHT).
    private final Set<Integer> pressedKeys = new HashSet<>();

    // Exit cell (grid row/col), tile size, and pixel offsets for exit detection.
    private int exitRow = -1;
    private int exitCol = -1;
    private int exitTile = 0;
    private int exitOffX = 0;
    private int exitOffY = 0;
    private boolean levelComplete = false;

    // Countdown-timer state. The timer is optional (only enabled for levels
    // that call setTimer) and begins when Kaneya first moves off the start.
    private boolean timerEnabled = false;
    private int timeLimitSeconds = 0;
    private long remainingMillis = 0;
    private boolean timerStarted = false;
    private boolean timeUp = false;
    private Timer restartTimer;

    // The ~60fps game loop and the timestamp of its previous tick (nanoseconds),
    // used to advance the countdown by real elapsed wall-clock time.
    private Timer gameTimer;
    private long lastTickNanos;

    // Callback invoked when the player reaches the exit with a full score.
    private Runnable levelCompleteCallback;

    // Optional caption drawn at the bottom-center of the play field (e.g.
    // "Level 1: Don't run into the guard asteroid!"). Set per level via
    // setLevelLabel; ignored when null/empty.
    private String levelLabel;

    // "Skip Level" button shown at the top-right of the play field. Pressing it
    // sends the player straight to the level up screen.
    private final JButton skipLevelButton = new JButton("Skip Level");

    // "Save & Quit" button shown next to "Skip Level". Pressing it freezes this
    // exact level (opponents, Kaneya, countdown, and token states all held in
    // place), then hands control back to Main via saveQuitCallback so the player
    // returns to the title screen. Resuming re-attaches and unpauses this very
    // panel, so the level continues from the moment it was saved (not a reset).
    private final JButton saveQuitButton = new JButton("Save & Quit");

    // Callback invoked when the player clicks "Save & Quit" from inside a level.
    private Runnable saveQuitCallback;

    // True while this level is frozen mid-play via a Save & Quit. The game loop
    // skips all simulation (movement, opponents, countdown) while this is set.
    private boolean paused = false;

    /**
     * Registers a callback invoked when the in-level "Save & Quit" button is
     * pressed. Main uses this to pause this panel, remember it as the active
     * in-progress game, and return to the title screen.
     */
    public void setSaveQuitCallback(Runnable r) {
        this.saveQuitCallback = r;
    }

    /**
     * Freezes this level exactly where it is: stops the game loop so Kaneya and
     * every opponent halt in place, the countdown stops decrementing (it is
     * paused, not reset), and any keys being held are released. The panel keeps
     * all of its state (token collected flags, score, positions) intact so
     * {@link #resume()} can continue from this precise moment.
     */
    public void pause() {
        paused = true;
        pressedKeys.clear();
        if (restartTimer != null) {
            restartTimer.stop();
        }
        if (gameTimer != null) {
            gameTimer.stop();
        }
    }

    /**
     * Unfreezes a panel previously frozen by {@link #pause()}, returning to the
     * exact state it was saved in. The tick clock is re-anchored so the paused
     * interval is not charged against the countdown, then the loop restarts.
     */
    public void resume() {
        if (!paused) {
            return;
        }
        paused = false;
        // Re-anchor the elapsed-time clock so the time spent paused does not
        // make the countdown jump forward on the first tick after resuming.
        lastTickNanos = System.nanoTime();
        if (gameTimer != null) {
            gameTimer.start();
        }
        requestFocusInWindow();
    }

    public GamePanel(Color color) {
        sprites = new ArrayList<>();
        setFocusable(true);
        setBackground(color);
        setLayout(null);

        // By default Swing's focus-traversal system intercepts the arrow keys
        // (and Tab) BEFORE a KeyListener ever sees them, which is why Kaneya
        // could not move. Disabling traversal keys lets keyPressed/keyReleased
        // receive every arrow press so the held-key set updates correctly.
        setFocusTraversalKeysEnabled(false);

        // Clicking the play field guarantees the panel owns keyboard focus, so
        // arrow keys reliably reach the KeyListener even if focus was lost.
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mousePressed(java.awt.event.MouseEvent e) {
                requestFocusInWindow();
            }
        });

        // Style the "Skip Level" button to match the game's dark purple theme.
        skipLevelButton.setFont(new Font("Monospaced", Font.BOLD, 14));
        skipLevelButton.setForeground(Color.WHITE);
        skipLevelButton.setBackground(new Color(0x3a1f5c));
        skipLevelButton.setFocusPainted(false);
        skipLevelButton.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        skipLevelButton.setPreferredSize(new Dimension(110, 32));
        add(skipLevelButton);

        // Clicking "Skip Level" jumps straight to the level up screen by firing
        // the same level-complete callback the exit uses.
        skipLevelButton.addActionListener(e -> {
            levelComplete = true;
            if (levelCompleteCallback != null) {
                levelCompleteCallback.run();
            }
        });

        // Style the in-level "Save & Quit" button to match the game's theme and
        // place it beside "Skip Level" at the top-right of the play field.
        saveQuitButton.setFont(new Font("Monospaced", Font.BOLD, 14));
        saveQuitButton.setForeground(Color.WHITE);
        saveQuitButton.setBackground(new Color(0x3a1f5c));
        saveQuitButton.setFocusPainted(false);
        saveQuitButton.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        saveQuitButton.setPreferredSize(new Dimension(120, 32));
        add(saveQuitButton);

        // Clicking "Save & Quit" freezes this level exactly as-is (handled by
        // pause()) and hands control back to Main, which remembers this panel as
        // the active in-progress game and returns to the title screen. Resuming
        // later re-attaches this same panel and unpauses it from this moment.
        saveQuitButton.addActionListener(e -> {
            pause();
            if (saveQuitCallback != null) {
                saveQuitCallback.run();
            }
        });

        // Keep the buttons pinned to the top-right corner as the panel is sized.
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                positionSkipButton();
            }
        });

        // Track held keys so movement is smooth while an arrow is pressed.
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                pressedKeys.add(e.getKeyCode());
                // Let the player act on the press immediately on the next tick.
                requestFocusInWindow();
            }

            @Override
            public void keyReleased(KeyEvent e) {
                pressedKeys.remove(e.getKeyCode());
            }
        });

        // ~60fps timer: step the player, check token pickups, step the guard
        // asteroid, tick the countdown, then test for a player/asteroid
        // collision (which restarts the level). Finally repaint.
        gameTimer = new Timer(16, e -> {
            long now = System.nanoTime();
            double elapsedSec = (now - lastTickNanos) / 1_000_000_000.0;
            lastTickNanos = now;

            if (player != null && !timeUp && !caught) {
                player.update(pressedKeys);
                checkTokenPickups();
                if (!levelComplete && checkExitCollision()) {
                    levelComplete = true;
                    if (levelCompleteCallback != null) {
                        levelCompleteCallback.run();
                    }
                }
            }
            if (asteroid != null && !levelComplete && !timeUp && !caught) {
                asteroid.update();
                if (checkAsteroidCollision()) {
                    onCaught();
                }
            }
            if (blackHole != null && !levelComplete && !timeUp && !caught) {
                // The black hole stays frozen until Kaneya first moves, so the
                // chase (and the countdown) begin at the same moment. Collision
                // is still tested so she can walk into the waiting hole.
                if (player.hasStartedMoving()) {
                    double[] pb = player.getBounds(); // {left, top, right, bottom}
                    blackHole.update((pb[0] + pb[2]) / 2.0, (pb[1] + pb[3]) / 2.0);
                }
                if (checkBlackHoleCollision()) {
                    onCaught();
                }
            }
            updateCountdown(elapsedSec);
            repaint();
        });
        lastTickNanos = System.nanoTime();
        gameTimer.start();
    }

    /**
     * Ticks the optional countdown. The clock only starts once Kaneya has moved
     * off the start cell. When it reaches zero (and the player is not on the
     * exit), the panel freezes on a "Time's Up!" screen and restarts the SAME
     * level a moment later.
     */
    private void updateCountdown(double elapsedSec) {
        if (!timerEnabled || timeUp || levelComplete) {
            return;
        }
        if (player == null) {
            return;
        }
        if (!timerStarted) {
            if (player.hasStartedMoving()) {
                timerStarted = true;
            } else {
                return;
            }
        }
        remainingMillis -= (long) (elapsedSec * 1000.0);
        if (remainingMillis <= 0) {
            remainingMillis = 0;
            onTimeUp();
        }
    }

    /**
     * Handles the countdown expiring: freeze gameplay behind a black "Time's
     * Up! Try again." overlay, then restart the current level (not a different
     * one) shortly afterwards.
     */
    private void onTimeUp() {
        timeUp = true;
        pressedKeys.clear();
        // Schedule the automatic same-level restart after a short pause so the
        // message is readable.
        scheduleRestart();
        repaint();
    }

    /**
     * Handles Kaneya being touched by the chasing black hole: freeze gameplay
     * behind a black cut-away screen showing {@link #caughtMessage} (Level 3's
     * "Black Hole Alert! Try Again."), then restart the SAME level shortly
     * afterwards -- the same flow used by the time-up screen.
     */
    private void onCaught() {
        caught = true;
        pressedKeys.clear();
        scheduleRestart();
        repaint();
    }

    // Schedules the automatic same-level restart used by both the time-up and
    // caught cut-away screens, after a short pause so the message is readable.
    private void scheduleRestart() {
        if (restartTimer == null) {
            restartTimer = new Timer(2000, e -> {
                ((Timer) e.getSource()).stop();
                restartLevel();
            });
        }
        restartTimer.setRepeats(false);
        restartTimer.start();
    }

    /**
     * True if Kaneya's collision box overlaps the black hole's catch box.
     * Used to trigger the caught cut-away / level restart on contact.
     */
    private boolean checkBlackHoleCollision() {
        double[] b = player.getBounds();      // {left, top, right, bottom}
        double[] h = blackHole.getBounds();   // {left, top, right, bottom}
        return b[0] < h[2] && b[2] > h[0] && b[1] < h[3] && b[3] > h[1];
    }

    /**
     * Registers the chasing black hole opponent and draws it on top of the
     * static scene. Passing a non-null hole activates black-hole chasing and
     * the caught cut-away.
     */
    public void setBlackHole(BlackHole bh) {
        this.blackHole = bh;
        if (bh != null && !sprites.contains(bh)) {
            sprites.add(bh);
        }
    }

    /**
     * Overrides the message shown on the black cut-away screen when an opponent
     * catches Kaneya (e.g. Level 3's "Black Hole Alert! Try Again.").
     */
    public void setCaughtMessage(String msg) {
        if (msg != null && !msg.isEmpty()) {
            this.caughtMessage = msg;
        }
    }

    /**
     * Sets the caption drawn at the bottom-center of the play field in the form
     * "Level #: description" (e.g. "Level 1: Don't run into the guard asteroid!").
     */
    public void setLevelLabel(String label) {
        this.levelLabel = label;
    }

    /**
     * Enables a countdown timer for this panel (used by levels with a time
     * limit). The clock starts when the player first moves Kaneya.
     *
     * @param seconds the countdown length in seconds
     */
    public void setTimer(int seconds) {
        this.timerEnabled = true;
        this.timeLimitSeconds = seconds;
        this.remainingMillis = seconds * 1000L;
    }

    /**
     * Positions the "Save & Quit" and "Skip Level" buttons in the top-right
     * corner of the panel, side by side (Skip Level flush to the right edge).
     */
    private void positionSkipButton() {
        int margin = 10;
        int gap = 8;

        int sbw = skipLevelButton.getPreferredSize().width;
        int sbh = skipLevelButton.getPreferredSize().height;
        skipLevelButton.setBounds(getWidth() - sbw - margin, margin, sbw, sbh);

        int bbw = saveQuitButton.getPreferredSize().width;
        int bbh = saveQuitButton.getPreferredSize().height;
        saveQuitButton.setBounds(getWidth() - sbw - margin - gap - bbw, margin, bbw, bbh);
    }

    /**
     * True if Kaneya's collision box overlaps the asteroid's drawn rectangle.
     * Used to trigger a level restart on contact.
     */
    private boolean checkAsteroidCollision() {
        double[] b = player.getBounds(); // {left, top, right, bottom}
        double al = asteroid.getX();
        double at = asteroid.getY();
        double ar = al + asteroid.getDrawSize();
        double ab = at + asteroid.getDrawSize();
        return b[0] < ar && b[2] > al && b[1] < ab && b[3] > at;
    }

    /**
     * True if Kaneya's center is within the exit tile and the score equals 3.
     * Triggers the level-complete callback.
     */
    private boolean checkExitCollision() {
        if (exitRow < 0 || score != 3 || timeUp) {
            return false;
        }
        double[] b = player.getBounds(); // {left, top, right, bottom}
        double cx = (b[0] + b[2]) / 2.0;
        double cy = (b[1] + b[3]) / 2.0;
        double exitLeft = exitOffX + exitCol * exitTile;
        double exitTop = exitOffY + exitRow * exitTile;
        double exitRight = exitLeft + exitTile;
        double exitBottom = exitTop + exitTile;
        return cx >= exitLeft && cx <= exitRight && cy >= exitTop && cy <= exitBottom;
    }

    /**
     * Configures the exit tile for level-complete detection.
     *
     * @param row    grid row of the exit cell
     * @param col    grid column of the exit cell
     * @param tile   on-screen tile size in pixels
     * @param offX   pixel left of the maze grid
     * @param offY   pixel top of the maze grid
     */
    public void setExit(int row, int col, int tile, int offX, int offY) {
        this.exitRow = row;
        this.exitCol = col;
        this.exitTile = tile;
        this.exitOffX = offX;
        this.exitOffY = offY;
    }

    /**
     * Registers a callback that fires once when the player reaches the exit
     * with a score of 3. Called on the EDT by the game timer.
     */
    public void setLevelCompleteCallback(Runnable r) {
        this.levelCompleteCallback = r;
    }

    /**
     * Restarts the level: Kaneya and the guard return to their start positions,
     * every token becomes collectible again, and the score drops back to zero.
     */
    private void restartLevel() {
        player.reset();
        if (asteroid != null) {
            asteroid.reset();
        }
        if (blackHole != null) {
            blackHole.reset();
        }
        for (Token t : tokens) {
            t.reset();
        }
        score = 0;
        levelComplete = false;
        pressedKeys.clear();
        // Reset the countdown so the SAME level replays with a fresh clock that
        // again waits for the player's first move before starting.
        timeUp = false;
        caught = false;
        timerStarted = false;
        if (timerEnabled) {
            remainingMillis = timeLimitSeconds * 1000L;
        }
    }

    // Method to add sprites to the game panel
    public void addSprite(Sprite s) {
        this.sprites.add(s);
    }

    // Register a collectible token so it participates in pickup collision.
    public void addToken(Token t) {
        this.tokens.add(t);
    }

    // Register the controllable player and draw it on top of the static scene.
    public void setPlayer(Player p) {
        this.player = p;
        if (p != null && !sprites.contains(p)) {
            sprites.add(p);
        }
    }

    // Register the guard asteroid and draw it on top of the static scene.
    public void setAsteroid(Asteroid a) {
        this.asteroid = a;
        if (a != null && !sprites.contains(a)) {
            sprites.add(a);
        }
    }

    /**
     * Tests each uncollected token against the player's current bounding box.
     * Any token that overlaps is marked collected and the score increments.
     */
    private void checkTokenPickups() {
        if (player == null) {
            return;
        }
        double[] b = player.getBounds();
        for (Token t : tokens) {
            if (!t.isCollected() && t.overlaps(b[0], b[1], b[2], b[3])) {
                t.markCollected();
                score++;
                // Level 3 reward: grabbing a token briefly slows the black hole
                // so Kaneya gets a breather to slip away from the chase.
                if (blackHole != null) {
                    blackHole.triggerSlowdown(BLACK_HOLE_SLOW_SECONDS);
                }
            }
        }
    }

    // Method that loops through all sprites and draws them every time repaint is called by the timer
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        for (Sprite s : sprites) {
            s.draw((Graphics2D) g, s.getX(), s.getY(), getWidth(), getHeight());
        }
        Graphics2D g2 = (Graphics2D) g;

        // If the countdown expired, cut to a black "Time's Up!" screen.
        if (timeUp) {
            g2.setColor(Color.BLACK);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Monospaced", Font.BOLD, 40));
            String msg = "Time's Up! Try again.";
            FontMetrics fm = g2.getFontMetrics();
            int tx = (getWidth() - fm.stringWidth(msg)) / 2;
            int ty = getHeight() / 2;
            g2.drawString(msg, tx, ty);
            return;
        }

        // If an opponent caught Kaneya, cut to a black screen with the level's
        // caught message (Level 1: "Asteroid pushed you out of orbit!", Level 3:
        // "Black Hole Alert! Try Again.").
        if (caught) {
            g2.setColor(Color.BLACK);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(Color.WHITE);
            // Shrink the font until the message fits the panel width, since some
            // levels use a longer cut-away string.
            int fontSize = 40;
            Font font = new Font("Monospaced", Font.BOLD, fontSize);
            FontMetrics fm = g2.getFontMetrics(font);
            while (fontSize > 14 && fm.stringWidth(caughtMessage) > getWidth() - 20) {
                fontSize -= 2;
                font = new Font("Monospaced", Font.BOLD, fontSize);
                fm = g2.getFontMetrics(font);
            }
            g2.setFont(font);
            int tx = (getWidth() - fm.stringWidth(caughtMessage)) / 2;
            int ty = getHeight() / 2;
            g2.drawString(caughtMessage, tx, ty);
            return;
        }

        // Draw the score HUD at the top-left of the screen.
        g2.setFont(new Font("Monospaced", Font.BOLD, 20));
        g2.setColor(Color.WHITE);
        g2.drawString("Score: " + score, 10, 28);

        // Level 3: while a collected token is keeping the black hole slowed,
        // show a banner just under the score so the player knows the breather
        // is active.
        if (blackHole != null && blackHole.isSlowed()) {
            g2.setFont(new Font("Monospaced", Font.BOLD, 16));
            g2.setColor(new Color(120, 220, 255));
            g2.drawString("Black hole slowed!", 10, 50);
        }

        // Draw the countdown clock at the top-center once the timer is enabled.
        if (timerEnabled) {
            long secs = (long) Math.ceil(remainingMillis / 1000.0);
            if (secs < 0) {
                secs = 0;
            }
            String label = timerStarted ? ("Time: " + secs + "s")
                    : ("Time: " + secs + "s (move to start)");
            g2.setFont(new Font("Monospaced", Font.BOLD, 20));
            g2.setColor(secs <= 10 ? Color.RED : Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (getWidth() - fm.stringWidth(label)) / 2;
            g2.drawString(label, tx, 28);
        }

        // Draw the per-level caption at the bottom-center of the play field.
        if (levelLabel != null && !levelLabel.isEmpty()) {
            g2.setFont(new Font("Monospaced", Font.BOLD, 18));
            g2.setColor(Color.WHITE);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (getWidth() - fm.stringWidth(levelLabel)) / 2;
            int ty = getHeight() - 16;
            g2.drawString(levelLabel, tx, ty);
        }
    }

    /**
     * Stops this panel's game loop (and any pending restart timer) so a swapped-
     * out level cannot keep ticking in the background. Without this, every new
     * level would leave its ~60fps timer running, accumulating live loops and
     * eventually exhausting the heap. Main calls this whenever a GamePanel is
     * replaced so only one level ever runs at a time.
     */
    public void dispose() {
        if (gameTimer != null) {
            gameTimer.stop();
        }
        if (restartTimer != null) {
            restartTimer.stop();
        }
    }

}

