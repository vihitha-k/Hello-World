import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.*;

/**
 * LevelUpPanel class
 * Displayed when Kaneya reaches the exit with a full score of 3 (or presses
 * Skip Level). Shows "LEVEL UP!" at the top, a centered row with the collected
 * map piece image on the left and two mystery (question-mark) rectangles to
 * the right, a line of descriptive text below the row, and a "Next" button
 * with an arrow at the bottom. No action listener is attached to the Next
 * button yet.
 *
 * @author Vihitha Kumar
 * @version December 11, 2026
 */
public class LevelUpPanel extends JPanel {

    private static final int W = 800;
    private static final int H = 600;

    // Callback fired when the player clicks "Next →" on the level-up screen.
    private Runnable nextLevelCallback;

    // Callback fired when the player clicks "Save & Quit" on the level-up
    // screen. Wired by Main to record the resume level and return to the title.
    private Runnable saveQuitCallback;

    /**
     * Registers a callback invoked when the "Next →" button is pressed. Wired
     * by Main to swap the level-up screen for the next level's GamePanel.
     */
    public void setNextLevelCallback(Runnable r) {
        this.nextLevelCallback = r;
    }

    /**
     * Registers a callback invoked when the "Save & Quit" button is pressed.
     * Main uses this to persist the level the player should resume at and then
     * return to the start (title) screen.
     */
    public void setSaveQuitCallback(Runnable r) {
        this.saveQuitCallback = r;
    }

    // Number of map pieces revealed (collected so far) and the image file for
    // each revealed piece. The remaining slots up to TOTAL_PIECES stay as "?".
    private static final int TOTAL_PIECES = 3;

    /**
     * Level 1 completion screen: one map piece revealed, two mystery slots.
     */
    public LevelUpPanel() {
        this(new String[] {"Maze_Piece1 (1).png"});
    }

    /**
     * Builds a level-up screen showing the collected map pieces followed by
     * mystery ("?") rectangles for the still-undiscovered pieces. The layout is
     * identical to the original Level 1 panel; only the number of revealed
     * pieces (and their artwork) differs per level.
     *
     * @param pieceImages the image filenames for the pieces collected so far
     *                    (rendered left-to-right); remaining slots show "?"
     */
    public LevelUpPanel(String[] pieceImages) {
        setPreferredSize(new Dimension(W, H));
        setBackground(new Color(0x160a24)); // dark purple, matches game theme
        setLayout(null);

        // --- "LEVEL UP!" title at the top ---
        JLabel title = new JLabel("LEVEL UP!");
        title.setFont(new Font("Monospaced", Font.BOLD, 52));
        title.setForeground(Color.WHITE);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setBounds(0, 60, W, 70);
        add(title);

        // --- Middle row: collected map piece(s) + "?" rectangles (centered) ---
        // Each map piece is displayed at the same 120x160 size as the original.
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
                + " Map Pieces collected. Keep going so Kaneya can find her way home!");
        descLabel.setFont(new Font("Monospaced", Font.PLAIN, 14));
        descLabel.setForeground(Color.WHITE);
        descLabel.setHorizontalAlignment(SwingConstants.CENTER);
        descLabel.setBounds(0, midY + imgH + 15, W, 25);
        add(descLabel);

        // --- "Save & Quit" + "Next" buttons, side by side at the bottom ---
        int btnW = 180;
        int btnH = 50;
        int gap2 = 30;
        int groupBtnW = 2 * btnW + gap2;
        int btnStartX = (W - groupBtnW) / 2;
        int btnY = H - 90;

        JButton saveQuitBtn = new JButton("Save & Quit");
        saveQuitBtn.setFont(new Font("Monospaced", Font.BOLD, 20));
        saveQuitBtn.setForeground(Color.WHITE);
        saveQuitBtn.setBackground(new Color(0x3a1f5c));
        saveQuitBtn.setFocusPainted(false);
        saveQuitBtn.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        saveQuitBtn.setBounds(btnStartX, btnY, btnW, btnH);
        // Clicking "Save & Quit" records the level to resume at (handled by Main)
        // and returns to the start screen so the player can pick up later.
        saveQuitBtn.addActionListener(e -> {
            if (saveQuitCallback != null) {
                saveQuitCallback.run();
            }
        });
        add(saveQuitBtn);

        JButton nextBtn = new JButton("Next  →");
        nextBtn.setFont(new Font("Monospaced", Font.BOLD, 24));
        nextBtn.setForeground(Color.WHITE);
        nextBtn.setBackground(new Color(0x3a1f5c));
        nextBtn.setFocusPainted(false);
        nextBtn.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        nextBtn.setBounds(btnStartX + btnW + gap2, btnY, btnW, btnH);
        // Clicking "Next →" hands control back to Main, which swaps this screen
        // for the next level (Level 2).
        nextBtn.addActionListener(e -> {
            if (nextLevelCallback != null) {
                nextLevelCallback.run();
            }
        });
        add(nextBtn);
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
            System.err.println("LevelUpPanel: could not load image " + name);
            return null;
        }
    }
}
