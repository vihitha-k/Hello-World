import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Tile class
 * A static grid sprite used to draw the maze. Each tile renders one 40x40 PNG
 * (wall, floor, or exit) at its pixel position and can be darkened by a
 * "shadow" amount to implement the fog-of-war look required by Level 1. Unlike
 * PixelSprite it does not animate or self-scale; Level1 lays the tiles out on a
 * fixed grid, so a tile simply knows its top-left pixel, its size and how dark
 * it should be.
 *
 * @author Vihitha Kumar
 * @version December 8, 2026
 */
class Tile implements Sprite {

    private final BufferedImage image;
    private final double x;
    private final double y;
    private final int size;
    // 0.0 == fully lit, 1.0 == fully in shadow.
    private final double shadow;

    /**
     * @param filename path to the tile PNG
     * @param px       left pixel coordinate
     * @param py       top pixel coordinate
     * @param size     width/height to draw the tile at (pixels)
     * @param shadow   darkness 0.0..1.0 (0 = none, 1 = pitch black)
     */
    public Tile(String filename, int px, int py, int size, double shadow) {
        this.x = px;
        this.y = py;
        this.size = size;
        this.shadow = Math.max(0.0, Math.min(1.0, shadow));
        BufferedImage img = null;
        try {
            img = ImageIO.read(new File(filename));
        } catch (IOException e) {
            System.err.println("Tile: could not load image " + filename);
            e.printStackTrace();
        }
        this.image = img;
    }

    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        // Draw the tile artwork scaled to the grid size.
        if (image != null) {
            g.drawImage(image, (int) x, (int) y, size, size, null);
        }
        // Overlay the shadow so distant corridors fade into darkness.
        if (shadow > 0.0) {
            int alpha = (int) Math.round(shadow * 255);
            g.setColor(new Color(2, 2, 18, alpha));
            g.fillRect((int) x, (int) y, size, size);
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
