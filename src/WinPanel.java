import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.*;

/**
 * WinPanel class
 * Displayed when Kaneya completes Level 3: she has collected all 3 map pieces
 * and reached the exit before the black hole caught her. The layout is
 * identical to {@link LevelUpPanel} (a centered row of map-piece images,
 * descriptive text below, and a button at the bottom) except it is the final
 * victory screen: the title reads "WIN!", all three map pieces are revealed,
 * the message congratulates the player for returning Kaneya home, and the
 * bottom button says "Reset Game" instead of "Next". No action listener is
 * attached to the Reset Game button yet.
 *
 * @author Vihitha Kumar
 * @version December 12, 2026
 */
public class WinPanel extends JPanel {

    private static final int W = 800;
    private static final int H = 600;

    // Number of map pieces revealed (all of them on the win screen) and the
    // total slots in the row.
    private static final int TOTAL_PIECES = 3;

    // Callback fired when the player clicks "Reset Game" on the win screen.
    // Wired by Main to return to the start (title) screen and restart the game.
    private Runnable resetCallback;

    /**
     * Registers a callback invoked when the "Reset Game" button is pressed. Main
     * uses this to restart the whole game from the start (title) screen.
     */
    public void setResetCallback(Runnable r) {
        this.resetCallback = r;
    }

    /**
     * Win screen: all three map pieces revealed and a congratulatory message.
     */
    public WinPanel() {
        this(new String[] {
            "Maze_Piece1 (1).png", "Maze_Piece2 (1).png", "Maze_Piece3.png"
        });
    }

    /**
     * Builds the win screen showing the collected map pieces followed by
     * mystery ("?") rectangles for any still-undiscovered pieces. The layout
     * mirrors {@link LevelUpPanel}; only the title, message and bottom button
     * differ to mark the end of the game.
     *
     * @param pieceImages the image filenames for the pieces collected
     *                    (rendered left-to-right); remaining slots show "?"
     */
    public WinPanel(String[] pieceImages) {
        setPreferredSize(new Dimension(W, H));
        setBackground(new Color(0x160a24)); // dark purple, matches game theme
        setLayout(null);

        // --- "WIN!" title at the top ---
        JLabel title = new JLabel("WIN!");
        title.setFont(new Font("Monospaced", Font.BOLD, 52));
        title.setForeground(Color.WHITE);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setBounds(0, 60, W, 70);
        add(title);

        // --- Middle row: collected map piece(s) + "?" rectangles (centered) ---
        // Each map piece is displayed at the same 120x160 size as the level-up
        // screen for visual consistency.
        int imgW = 120;
        int imgH = 160;
        int midY = 140;
        int gap = 20;

        // Total width of the three side-by-side slots: 3*120 + 2*20 = 400
        int groupW = TOTAL_PIECES * imgW + (TOTAL_PIECES - 1) * gap;
        int startX = (W - groupW) / 2;

        int collected = (pieceImages == null) ? 0 : pieceImages.length;
        // Lay out the three slots left-to-right: revealed images first, then "?".
        for (int i = 0; i < TOTAL_PIECES; i++) {
            int slotX = startX + i * (imgW + gap);
            if (i < collected) {
                JLabel imgLabel = new JLabel();
                imgLabel.setIcon(scaledIcon(loadImage(pieceImages[i]), imgW, imgH));
                imgLabel.setBounds(slotX, midY, imgW, imgH);
                add(imgLabel);
            } else {
                add(makeQuestionRect(slotX, midY, imgW, imgH));
            }
        }

        // --- Descriptive text below the pieces row ---
        JLabel descLabel = new JLabel(
            collected + "/" + TOTAL_PIECES
                + " Map Pieces Collected! Congratulations, you returned Kaneya back home!");
        descLabel.setFont(new Font("Monospaced", Font.PLAIN, 14));
        descLabel.setForeground(Color.WHITE);
        descLabel.setHorizontalAlignment(SwingConstants.CENTER);
        descLabel.setBounds(0, midY + imgH + 15, W, 25);
        add(descLabel);

        // --- "Reset Game" button at the bottom ---
        JButton resetBtn = new JButton("Reset Game");
        resetBtn.setFont(new Font("Monospaced", Font.BOLD, 24));
        resetBtn.setForeground(Color.WHITE);
        resetBtn.setBackground(new Color(0x3a1f5c));
        resetBtn.setFocusPainted(false);
        resetBtn.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        int btnW = 200;
        int btnH = 50;
        resetBtn.setBounds((W - btnW) / 2, H - 90, btnW, btnH);
        // Clicking "Reset Game" hands control back to Main (via the registered
        // callback), which returns to the start (title) screen so the whole game
        // replays from the beginning.
        resetBtn.addActionListener(e -> {
            if (resetCallback != null) {
                resetCallback.run();
            }
        });
        add(resetBtn);
    }

    /**
     * Creates a black square JLabel with a white "?" centered in it.
     */
    private JLabel makeQuestionRect(int x, int y, int w, int h) {
        JLabel rect = new JLabel("?", SwingConstants.CENTER);
        rect.setFont(new Font("Monospaced", Font.BOLD, 60));
        rect.setForeground(Color.WHITE);
        rect.setBackground(Color.BLACK);
        rect.setOpaque(true);
        rect.setBounds(x, y, w, h);
        return rect;
    }

    /**
     * Scales the given image to the target size and wraps it in an ImageIcon.
     * Returns a null icon if the image failed to load.
     */
    private Icon scaledIcon(BufferedImage img, int w, int h) {
        if (img == null) {
            return null;
        }
        Image scaled = img.getScaledInstance(w, h, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    private static BufferedImage loadImage(String name) {
        try {
            return ImageIO.read(new File(name));
        } catch (IOException e) {
            System.err.println("WinPanel: could not load image " + name);
            return null;
        }
    }
}
