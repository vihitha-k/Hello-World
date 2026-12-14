import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Token class
 * A collectible "map fragment" placed on the maze path. It renders the
 * Level1_Token PNG at its original 16x16 pixel size, centered within its cell.
 * Collision/pickup logic and the score update are added in a later task; this
 * class only positions and draws the collectible.
 *
 * @author Purdue CS
 * @version December 8, 2026
 */
class Token implements Sprite {

    private final BufferedImage image;
    private final double x; // cell top-left pixel
    private final double y;
    private final int cellSize;
    private boolean collected = false;

    public Token(String filename, int px, int py, int cellSize) {
        this.x = px;
        this.y = py;
        this.cellSize = cellSize;
        BufferedImage img = null;
        try {
            img = ImageIO.read(new File(filename));
        } catch (IOException e) {
            System.err.println("Token: could not load image " + filename);
            e.printStackTrace();
        }
        this.image = img;
    }

    @Override
    public void draw(Graphics2D g, double xx, double yy, int frameW, int frameH) {
        if (image == null || collected) {
            return;
        }
        // Render the token at its original PNG size, centered in the cell.
        int d = image.getWidth();
        int off = (cellSize - d) / 2;
        g.drawImage(image, (int) x + off, (int) y + off, d, d, null);
    }

    @Override
    public double getX() {
        return x;
    }

    /** True if this token has already been picked up. */
    public boolean isCollected() {
        return collected;
    }

    /** Marks the token as picked up so it is no longer drawn or counted. */
    public void markCollected() {
        collected = true;
    }

    /** Returns the token to its collectible state (used on level restart). */
    public void reset() {
        collected = false;
    }

    /**
     * True if the given axis-aligned bounding box (in panel pixels) overlaps
     * the token's drawn rectangle. Used for the pickup collision test.
     */
    public boolean overlaps(double left, double top, double right, double bottom) {
        int d = (image != null) ? image.getWidth() : cellSize;
        int off = (cellSize - d) / 2;
        double tl = x + off;
        double tt = y + off;
        double tr = tl + d;
        double tb = tt + d;
        return left < tr && right > tl && top < tb && bottom > tt;
    }

    @Override
    public double getY() {
        return y;
    }
}
