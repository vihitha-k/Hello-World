import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Asteroid class
 * Guard asteroid for Level 1. Patrols back and forth horizontally along a
 * fixed row of floor tiles (the row just below the central-plaza token),
 * with a 2-frame walk animation. The asteroid is drawn on top of the maze
 * tiles and its speed is noticeably faster than Kaneya's so the player
 * must time their crossing of the plaza.
 *
 * @author Vihitha Kumar
 * @version December 11, 2026
 */
class Asteroid implements Sprite {

    // Pixel speed per animation tick at 60 fps. Kaneya moves at 2.2;
    // 3.5 makes the asteroid "kinda fast" and easy to see.
    private static final double SPEED = 3.5;

    // How many ticks between walk-frame flips (lower = faster animation).
    private static final int ANIM_INTERVAL = 6;

    private final BufferedImage walk1;
    private final BufferedImage walk2;
    private final int drawSize;

    // Patrol bounds in panel pixels (top-left of the sprite).
    private final double patrolTop;
    private final double patrolLeft;
    private final double patrolRight;

    private double x;
    private double y;
    private boolean movingRight = true;
    private int animFrame = 0;
    private int animCounter = 0;

    /**
     * @param tileSize  on-screen size of one maze tile in pixels
     * @param offsetX   pixel left of the maze grid inside the panel
     * @param offsetY   pixel top of the maze grid inside the panel
     * @param row       grid row to patrol along
     * @param colLeft   leftmost grid column of the patrol range
     * @param colRight  rightmost grid column of the patrol range
     */
    public Asteroid(int tileSize, int offsetX, int offsetY,
                    int row, int colLeft, int colRight) {
        this.walk1 = load("Asteroid_Walk1.png");
        this.walk2 = load("Asteroid_Walk2.png");
        // Render at the art's native 32x32 size (same visual weight as Kaneya).
        this.drawSize = 32;

        this.patrolTop   = offsetY + row * tileSize;
        this.patrolLeft  = offsetX + colLeft * tileSize;
        this.patrolRight = offsetX + colRight * tileSize - drawSize;

        // Start at the left end of the patrol, facing right.
        this.x = patrolLeft;
        this.y = patrolTop;
    }

    private static BufferedImage load(String name) {
        try {
            return ImageIO.read(new File(name));
        } catch (IOException e) {
            System.err.println("Asteroid: could not load image " + name);
            return null;
        }
    }

    /**
     * Advances the asteroid one animation tick: moves horizontally,
     * reverses direction at the patrol bounds, and cycles the
     * 2-frame walk animation.
     */
    public void update() {
        if (movingRight) {
            x += SPEED;
            if (x >= patrolRight) {
                x = patrolRight;
                movingRight = false;
            }
        } else {
            x -= SPEED;
            if (x <= patrolLeft) {
                x = patrolLeft;
                movingRight = true;
            }
        }

        animCounter++;
        if (animCounter >= ANIM_INTERVAL) {
            animCounter = 0;
            animFrame = (animFrame + 1) % 2;
        }
    }

    /** True if the asteroid is currently heading right (for facing logic). */
    public boolean isMovingRight() {
        return movingRight;
    }

    /** The on-screen size (px) of the asteroid sprite. */
    public int getDrawSize() {
        return drawSize;
    }

    /** Snaps the asteroid back to the start of its patrol (level restart). */
    public void reset() {
        this.x = patrolLeft;
        this.y = patrolTop;
        this.movingRight = true;
        this.animFrame = 0;
        this.animCounter = 0;
    }

    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        BufferedImage img = (animFrame == 0) ? walk1 : walk2;
        if (img == null) {
            return;
        }
        int px = (int) x;
        int py = (int) y;

        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // The art faces the opposite way by default, so flip it when moving
        // right and draw it normally when moving left.
        if (movingRight) {
            AffineTransform old = g.getTransform();
            g.translate(px + drawSize, py);
            g.scale(-1, 1);
            g.drawImage(img, 0, 0, drawSize, drawSize, null);
            g.setTransform(old);
        } else {
            g.drawImage(img, px, py, drawSize, drawSize, null);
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
}
