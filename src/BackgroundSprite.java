import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * BackgroundSprite class
 * Draws a single full-panel image (the purple-space background) scaled to fill
 * whatever panel it is rendered in. It is added as the first sprite so every
 * other sprite paints on top of it.
 *
 * @author Vihitha Kumar
 * @version December 8, 2026
 */
class BackgroundSprite implements Sprite {

    private final BufferedImage image;

    public BackgroundSprite(String filename) {
        BufferedImage img = null;
        try {
            img = ImageIO.read(new File(filename));
        } catch (IOException e) {
            System.err.println("BackgroundSprite: could not load image " + filename);
            e.printStackTrace();
        }
        this.image = img;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        if (image != null) {
            g.drawImage(image, 0, 0, frameW, frameH, null);
        }
    }

    @Override
    public double getX() {
        return 0;
    }

    @Override
    public double getY() {
        return 0;
    }
}
