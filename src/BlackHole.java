import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * BlackHole class
 * The free-moving opponent for Level 3. Unlike the Level 1 guard asteroid (which
 * simply patrols a fixed row), the black hole actively chases Kaneya: on every
 * animation tick it recomputes a BFS distance field from Kaneya's current grid
 * cell and steps toward the neighbouring corridor cell that is one tile closer to
 * her. It obeys exactly the same wall-collision rules as the Player -- smooth,
 * sub-stepped, axis-separated movement that slides along corridors and never
 * tunnels through a wall -- but its top speed is a touch lower than Kaneya's,
 * so it can only catch her by cornering her at a dead end, never by outrunning
 * her down a straight corridor. A 2-frame animation cycles while it moves.
 * Contact triggers a level restart (handled by GamePanel).
 *
 * @author Vihitha Kumar
 * @version December 12, 2026
 */
class BlackHole implements Sprite {

    // Pixel speed per animation tick at 60 fps. Kaneya's top speed is 2.2, so
    // 2.0 makes the black hole a touch SLOWER than her: it can only corner her
    // at a dead end, never simply outrun her down a straight corridor.
    private static final double SPEED = 2.0;

    // Fraction of SPEED applied while the black hole is "slowed" after Kaneya
    // collects a token (Level 3 reward). 0.3 -> it crawls at ~30% speed, giving
    // her a brief breather to slip away.
    private static final double SLOW_FACTOR = 0.3;

    // Wall-clock timestamp (nanos) until which the slowdown stays active.
    // 0 means "not slowed". Measured in real time (not ticks) so the effect
    // lasts a fixed 3 seconds regardless of frame rate.
    private long slowUntilNanos = 0L;

    // Ticks between animation-frame flips.
    private static final int ANIM_INTERVAL = 6;

    private final BufferedImage frame1;
    private final BufferedImage frame2;

    // Logical anchor size (px) used to center the sprite and place it in a cell,
    // mirroring the Player so both occupy comparable space in a corridor.
    private final int drawSize;
    // Wall-collision half-extent (px) around the sprite centre; kept under half a
    // tile so the black hole fits through the one-tile-wide corridors.
    private final double halfBox;
    // Catch radius (px) used only for the player-contact test; a little smaller
    // than the visual so contact feels fair rather than pixel-perfect harsh.
    private final double catchBox;

    // Maze geometry for collision + chase lookups.
    private final Maze maze;
    private final int tile;
    private final int offsetX;
    private final int offsetY;

    // Current position of the sprite's top-left corner in panel pixels.
    private double x;
    private double y;

    // Start cell, remembered for level restarts.
    private final int startRow;
    private final int startCol;

    private int animFrame = 0;
    private int animCounter = 0;

    /**
     * @param m        the maze used for wall collision + chase pathing
     * @param tile     on-screen size of one maze tile
     * @param offX     pixel left of the maze grid inside the panel
     * @param offY     pixel top of the maze grid inside the panel
     * @param startRow grid row to place the black hole's centre in
     * @param startCol grid column to place the black hole's centre in
     */
    public BlackHole(Maze m, int tile, int offX, int offY, int startRow, int startCol) {
        this.maze = m;
        this.tile = tile;
        this.offsetX = offX;
        this.offsetY = offY;
        this.drawSize = (int) Math.round(tile * 1.4);
        this.halfBox = tile / 2.0 - 2.0;
        this.catchBox = tile * 0.45;

        this.frame1 = load("BlackHole_1 (1).png");
        this.frame2 = load("BlackHole_2 (1).png");

        this.startRow = startRow;
        this.startCol = startCol;
        double cx = offX + startCol * tile + tile / 2.0;
        double cy = offY + startRow * tile + tile / 2.0;
        this.x = cx - drawSize / 2.0;
        this.y = cy - drawSize / 2.0;
    }

    private static BufferedImage load(String name) {
        try {
            return ImageIO.read(new File(name));
        } catch (IOException e) {
            System.err.println("BlackHole: could not load image " + name);
            return null;
        }
    }

    /** Snaps the black hole back to its start cell (level restart). */
    public void reset() {
        double cx = offsetX + startCol * tile + tile / 2.0;
        double cy = offsetY + startRow * tile + tile / 2.0;
        this.x = cx - drawSize / 2.0;
        this.y = cy - drawSize / 2.0;
        this.animFrame = 0;
        this.animCounter = 0;
        this.slowUntilNanos = 0L;
    }

    /**
     * Slows the black hole to {@link #SLOW_FACTOR} of its normal speed for the
     * given number of seconds. Used by Level 3 as a reward when Kaneya collects
     * a token: the chase eases up briefly so she can slip away.
     *
     * @param seconds how long (in real time) the slowdown lasts
     */
    public void triggerSlowdown(double seconds) {
        slowUntilNanos = System.nanoTime() + (long) (seconds * 1_000_000_000.0);
    }

    /** True while the post-token slowdown is currently in effect. */
    public boolean isSlowed() {
        return System.nanoTime() < slowUntilNanos;
    }

    // Effective chase speed this tick: reduced while the slowdown is active.
    private double currentSpeed() {
        return isSlowed() ? SPEED * SLOW_FACTOR : SPEED;
    }

    /**
     * Advances the black hole one tick toward Kaneya's centre. Movement is
     * gradient-following (always step to the adjacent corridor cell closest to
     * the player) and sub-stepped with the same wall rejection as the Player.
     *
     * @param playerCenterX Kaneya's centre x in panel pixels
     * @param playerCenterY Kaneya's centre y in panel pixels
     */
    public void update(double playerCenterX, double playerCenterY) {
        int pr = gridRow(playerCenterY);
        int pc = gridCol(playerCenterX);
        if (!maze.isFloor(pr, pc)) {
            // Player's centre mapped onto a wall (can happen at corners); fall
            // back to aiming straight at her pixel position.
            moveToward(playerCenterX, playerCenterY);
            animate();
            return;
        }

        // BFS distance field from the player to every reachable floor cell.
        int[][] dist = maze.distancesFrom(pr, pc);
        int br = gridRow(centerY());
        int bc = gridCol(centerX());

        // Pick the neighbouring floor cell with the smallest distance to the
        // player; aim at its centre. This walks the gradient down to her along
        // the maze corridors (never through walls).
        double goalX = playerCenterX;
        double goalY = playerCenterY;
        if (maze.isFloor(br, bc) && !(br == pr && bc == pc)) {
            int[] dr = {-1, 1, 0, 0};
            int[] dc = {0, 0, -1, 1};
            int bestR = br;
            int bestC = bc;
            int bestD = dist[br][bc];
            for (int k = 0; k < 4; k++) {
                int nr = br + dr[k];
                int nc = bc + dc[k];
                if (maze.isFloor(nr, nc) && dist[nr][nc] >= 0 && dist[nr][nc] < bestD) {
                    bestD = dist[nr][nc];
                    bestR = nr;
                    bestC = nc;
                }
            }
            if (bestR != br || bestC != bc) {
                goalX = offsetX + bestC * tile + tile / 2.0;
                goalY = offsetY + bestR * tile + tile / 2.0;
            }
        }

        moveToward(goalX, goalY);
        animate();
    }

    // Move the centre one tick toward (goalX, goalY), sub-stepped so a single
    // frame's motion never exceeds ~half a tile (prevents wall tunneling).
    private void moveToward(double goalX, double goalY) {
        double cx = centerX();
        double cy = centerY();
        double vx = goalX - cx;
        double vy = goalY - cy;
        double len = Math.hypot(vx, vy);
        if (len < 0.5) {
            return; // already at the waypoint
        }
        double effSpeed = currentSpeed();
        double stepX = vx / len * effSpeed;
        double stepY = vy / len * effSpeed;

        double mag = Math.max(Math.abs(stepX), Math.abs(stepY));
        int sub = (int) Math.ceil(mag / (tile / 2.0));
        if (sub < 1) {
            sub = 1;
        }
        double sx = stepX / sub;
        double sy = stepY / sub;
        for (int i = 0; i < sub; i++) {
            moveAxisX(sx);
            moveAxisY(sy);
        }
    }

    private void moveAxisX(double dx) {
        if (dx == 0) {
            return;
        }
        double nx = x + dx;
        if (!collides(nx, y)) {
            x = nx;
        }
    }

    private void moveAxisY(double dy) {
        if (dy == 0) {
            return;
        }
        double ny = y + dy;
        if (!collides(x, ny)) {
            y = ny;
        }
    }

    private void animate() {
        animCounter++;
        if (animCounter >= ANIM_INTERVAL) {
            animCounter = 0;
            animFrame = (animFrame + 1) % 2;
        }
    }

    // True if the collision box at (bx, by) would overlap a wall tile.
    private boolean collides(double bx, double by) {
        double cx = bx + drawSize / 2.0;
        double cy = by + drawSize / 2.0;
        double left = cx - halfBox;
        double right = cx + halfBox;
        double top = cy - halfBox;
        double bottom = cy + halfBox;

        int c0 = gridCol(left);
        int c1 = gridCol(right);
        int r0 = gridRow(top);
        int r1 = gridRow(bottom);

        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                if (r < 0 || c < 0 || r >= maze.gridH || c >= maze.gridW || maze.isWall(r, c)) {
                    return true;
                }
            }
        }
        return false;
    }

    private double centerX() {
        return x + drawSize / 2.0;
    }

    private double centerY() {
        return y + drawSize / 2.0;
    }

    private int gridCol(double pixelX) {
        return (int) Math.floor((pixelX - offsetX) / tile);
    }

    private int gridRow(double pixelY) {
        return (int) Math.floor((pixelY - offsetY) / tile);
    }

    /**
     * Returns the axis-aligned bounding box used for the player-contact test:
     * {left, top, right, bottom} in panel pixels.
     */
    public double[] getBounds() {
        double cx = centerX();
        double cy = centerY();
        return new double[] {
            cx - catchBox, cy - catchBox,
            cx + catchBox, cy + catchBox
        };
    }

    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        BufferedImage img = (animFrame == 0) ? frame1 : frame2;
        if (img == null) {
            g.setColor(new Color(60, 20, 90));
            g.fillOval((int) x, (int) y, drawSize, drawSize);
            return;
        }
        // Draw at native resolution centered on the same anchor as collision.
        int w = img.getWidth();
        int h = img.getHeight();
        int px = (int) Math.round(centerX() - w / 2.0);
        int py = (int) Math.round(centerY() - h / 2.0);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(img, px, py, w, h, null);
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getY() {
        return y;
    }
}
