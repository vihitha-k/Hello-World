import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Set;
import javax.imageio.ImageIO;

/**
 * Player class
 * Planet Kaneya, the controllable sprite for Level 1. Unlike the static tiles
 * this sprite moves every animation tick: it reads the set of currently-held
 * arrow keys, converts them into a velocity, and advances by that velocity in
 * small sub-steps so motion is smooth (not cell-by-cell / jerky). Before
 * committing a horizontal or vertical move it checks the maze grid and refuses
 * to overlap a wall tile, so Kaneya slides along corridors instead of passing
 * through them. Movement is resolved on the X and Y axes independently, which
 * lets the player keep sliding along a wall while still pushing into the
 * corridor. A simple 2-frame walk cycle (with a flipped side view for left)
 * plays while moving and an idle pose is shown when standing still.
 *
 * @author Vihitha Kumar
 * @version December 8, 2026
 */
class Player implements Sprite {

    // Pixel speed per animation tick at 60fps. Kept below the tile size so the
    // sub-stepping never skips past a wall in a single frame.
    private static final double SPEED = 2.2;

    // Logical size (px) used to center the sprite and anchor its collision
    // box. A touch bigger than a tile so the little planet is clearly the
    // focus, while the collision box stays small enough to fit inside a
    // one-tile-wide corridor. The artwork itself is rendered at its native
    // 32x32 pixel resolution (see draw) so fine details stay crisp.
    private final int drawSize;

    // Collision half-extent (px) around the sprite center. Must be < TILE/2 so
    // Kaneya fits through the maze corridors (a corridor is exactly one TILE).
    private final double halfBox;

    // Current position of the sprite's top-left corner in panel pixels.
    private double x;
    private double y;

    // Starting position, remembered so a level restart can snap Kaneya back.
    private final double startX;
    private final double startY;

    // True once Kaneya has moved off the start cell. The level timer uses this
    // so the countdown begins on the player's first move, not on level load.
    private boolean movedFromStart = false;

    // Facing + animation bookkeeping.
    private enum Dir { UP, DOWN, LEFT, RIGHT, NONE }
    private Dir facing = Dir.DOWN;
    private boolean moving = false;
    private int animFrame = 0;
    private int animCounter = 0;

    // Frame sets per direction (loaded from the project PNG art).
    private BufferedImage idleImg;
    private BufferedImage down1, down2;
    private BufferedImage up1, up2;
    private BufferedImage side1, side2;

    // The maze geometry needed for collision lookups.
    private final Maze maze;
    private final int tile;
    private final int offsetX;
    private final int offsetY;

    /**
     * @param m        the maze used for wall collision lookups
     * @param tile     on-screen size of one maze tile
     * @param offX     pixel left of the maze grid inside the panel
     * @param offY     pixel top of the maze grid inside the panel
     * @param startRow grid row to place Kaneya's center in
     * @param startCol grid column to place Kaneya's center in
     */
    public Player(Maze m, int tile, int offX, int offY, int startRow, int startCol) {
        this.maze = m;
        this.tile = tile;
        this.offsetX = offX;
        this.offsetY = offY;
        this.drawSize = (int) Math.round(tile * 1.4);
        // Fit inside a single corridor: a hair under half a tile.
        this.halfBox = tile / 2.0 - 2.0;

        idleImg = load("Kaneya_Idle.png");
        down1 = load("Kaneya_WalkDown1.png");
        down2 = load("Kaneya_WalkDown2.png");
        up1 = load("Kaneya_WalkUp1.png");
        up2 = load("Kaneya_WalkUp2.png");
        side1 = load("Kaneya_Walk1.png");
        side2 = load("Kaneya_Walk2.png");

        // Center the sprite inside the given start cell.
        double cx = offX + startCol * tile + tile / 2.0;
        double cy = offY + startRow * tile + tile / 2.0;
        this.x = cx - drawSize / 2.0;
        this.y = cy - drawSize / 2.0;
        this.startX = this.x;
        this.startY = this.y;
    }

    /** Snaps Kaneya back to the start cell and clears motion state. */
    public void reset() {
        this.x = startX;
        this.y = startY;
        this.moving = false;
        this.facing = Dir.DOWN;
        this.animFrame = 0;
        this.animCounter = 0;
        this.movedFromStart = false;
    }

    /**
     * True once Kaneya has actually moved off the start cell. The level timer
     * watches this so the countdown starts on the first real move.
     */
    public boolean hasStartedMoving() {
        return movedFromStart;
    }

    private static BufferedImage load(String name) {
        try {
            return ImageIO.read(new File(name));
        } catch (IOException e) {
            System.err.println("Player: could not load image " + name);
            return null;
        }
    }

    /**
     * Advances Kaneya one animation tick using the set of held key codes
     * (values from {@link java.awt.event.KeyEvent}). Movement is axis
     * separated and sub-stepped for smoothness and reliable wall collision.
     *
     * @param keys the set of {@link KeyEvent} codes currently pressed
     */
    public void update(Set<Integer> keys) {
        int dx = 0;
        int dy = 0;
        if (keys.contains(java.awt.event.KeyEvent.VK_LEFT)) {
            dx -= 1;
        }
        if (keys.contains(java.awt.event.KeyEvent.VK_RIGHT)) {
            dx += 1;
        }
        if (keys.contains(java.awt.event.KeyEvent.VK_UP)) {
            dy -= 1;
        }
        if (keys.contains(java.awt.event.KeyEvent.VK_DOWN)) {
            dy += 1;
        }

        // Normalize diagonal movement so going diagonally is not faster.
        double stepX = 0;
        double stepY = 0;
        if (dx != 0 && dy != 0) {
            double inv = SPEED / Math.sqrt(2.0);
            stepX = dx * inv;
            stepY = dy * inv;
        } else if (dx != 0) {
            stepX = dx * SPEED;
        } else if (dy != 0) {
            stepY = dy * SPEED;
        }

        moving = (stepX != 0 || stepY != 0);

        if (moving) {
            // Track the dominant facing for animation selection.
            if (stepX != 0 && stepY == 0) {
                facing = stepX < 0 ? Dir.LEFT : Dir.RIGHT;
            } else if (stepY != 0 && stepX == 0) {
                facing = stepY < 0 ? Dir.UP : Dir.DOWN;
            } else if (stepY < 0) {
                facing = Dir.UP;
            } else if (stepY > 0) {
                facing = Dir.DOWN;
            } else {
                facing = stepX < 0 ? Dir.LEFT : Dir.RIGHT;
            }

            // Sub-step so a single frame's motion never exceeds ~half a tile;
            // this prevents tunneling through thin walls at higher speeds.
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

            // Once Kaneya has left the start cell, mark it so the level timer
            // can begin counting down on the first real move.
            if (!movedFromStart
                    && (Math.abs(x - startX) > 0.5 || Math.abs(y - startY) > 0.5)) {
                movedFromStart = true;
            }

            // Advance the walk cycle at a readable pace.
            animCounter++;
            if (animCounter >= 12) {
                animCounter = 0;
                animFrame = (animFrame + 1) % 2;
            }
        } else {
            animFrame = 0;
            animCounter = 0;
        }
    }

    // Move horizontally by dx, rejecting the move if it would hit a wall.
    private void moveAxisX(double dx) {
        if (dx == 0) {
            return;
        }
        double nx = x + dx;
        if (!collides(nx, y)) {
            x = nx;
        }
    }

    // Move vertically by dy, rejecting the move if it would hit a wall.
    private void moveAxisY(double dy) {
        if (dy == 0) {
            return;
        }
        double ny = y + dy;
        if (!collides(x, ny)) {
            y = ny;
        }
    }

    /**
     * True if the collision box centered on the sprite at (bx, by) would
     * overlap any wall tile. The box is small enough to sit fully inside a
     * one-tile corridor, so we only need to test the grid cells its corners
     * fall into.
     */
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

    private int gridCol(double pixelX) {
        return (int) Math.floor((pixelX - offsetX) / tile);
    }

    private int gridRow(double pixelY) {
        return (int) Math.floor((pixelY - offsetY) / tile);
    }

    @Override
    public void draw(Graphics2D g, double frameX, double frameY, int frameW, int frameH) {
        BufferedImage img = pickFrame();
        if (img == null) {
            // Fallback marker if art is missing so the player is still visible.
            g.setColor(Color.YELLOW);
            g.fillOval((int) x, (int) y, drawSize, drawSize);
            return;
        }
        // Render the art at its native pixel resolution (the PNGs are 32x32).
        // Scaling 32px art down to drawSize (25px) blurred the sprite and
        // erased one-pixel details such as Kaneya's eye. The sprite is still
        // centered on the same point, and collision is independent of the
        // draw size, so maze movement is unchanged.
        int w = img.getWidth();
        int h = img.getHeight();
        int px = (int) Math.round(x + drawSize / 2.0 - w / 2.0);
        int py = (int) Math.round(y + drawSize / 2.0 - h / 2.0);
        if (facing == Dir.RIGHT) {
            // The side-view art (Kaneya_Walk1/2.png) is drawn facing LEFT,
            // so mirror it horizontally when Kaneya faces right. Flip around
            // the right edge of the placement rect so the mirrored image
            // occupies exactly the same box [px, px+w] as the un-mirrored
            // branch (the old code flipped around x+drawSize while drawing at
            // a non-zero offset, which pinned the sprite near the panel corner).
            AffineTransform old = g.getTransform();
            g.translate(px + w, py);
            g.scale(-1, 1);
            g.drawImage(img, 0, 0, w, h, null);
            g.setTransform(old);
        } else {
            g.drawImage(img, px, py, w, h, null);
        }
    }

    // Chooses the correct art frame for the current facing + animation state.
    private BufferedImage pickFrame() {
        if (!moving) {
            return idleImg;
        }
        boolean frameOne = animFrame == 0;
        switch (facing) {
            case UP:
                return frameOne ? up1 : up2;
            case DOWN:
                return frameOne ? down1 : down2;
            case LEFT:
            case RIGHT:
                return frameOne ? side1 : side2;
            default:
                return idleImg;
        }
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getY() {
        return y;
    }

    /**
     * Returns the axis-aligned bounding box of Kaneya in panel-pixel
     * coordinates: {left, top, right, bottom}. Used for token pickup tests.
     */
    public double[] getBounds() {
        double cx = x + drawSize / 2.0;
        double cy = y + drawSize / 2.0;
        return new double[] {
            cx - halfBox, cy - halfBox,
            cx + halfBox, cy + halfBox
        };
    }
}
