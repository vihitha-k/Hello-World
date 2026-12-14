import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.*;

/**
 * StartScreenPanel class
 * The game's start (title) screen. It paints {@code StartUpScreen.png} as a
 * full-bleed background, draws the title text "Hello? World?" in large letters
 * beneath the planet artwork, and shows two buttons near the bottom:
 * "Instructions" and "Start".
 *
 * No functionality is attached to either button yet; the click handlers are
 * intentionally left empty so the buttons can be wired up in a later task.
 *
 * @author Vihitha Kumar
 * @version December 12, 2026
 */
public class StartScreenPanel extends JPanel {

    private static final int W = 800;
    private static final int H = 600;

    // The start-screen background artwork, sized to the panel in paintComponent.
    private final BufferedImage background;

    // Callback fired when the player clicks "Start" on the title screen. Wired
    // by Main to swap the start screen for Level 1.
    private Runnable startCallback;

    // Callback fired when the player clicks "Resume" on the title screen. Wired
    // by Main to jump straight to the saved level.
    private Runnable resumeCallback;

    /**
     * Registers a callback invoked when the "Start" button is pressed. Main uses
     * this to load Level 1 from the start screen.
     */
    public void setStartCallback(Runnable r) {
        this.startCallback = r;
    }

    /**
     * Registers a callback invoked when the "Resume" button is pressed. Main uses
     * this to resume the game at the level recorded by SaveManager.
     */
    public void setResumeCallback(Runnable r) {
        this.resumeCallback = r;
    }

    public StartScreenPanel() {
        setPreferredSize(new Dimension(W, H));
        setBackground(new Color(0x160a24)); // dark purple fallback behind the art
        setLayout(null);

        background = loadImage("StartUpScreen.png");

        // --- "Hello? World?" title, in big letters under the planet picture ---
        JLabel title = new JLabel("Hello? World?");
        title.setFont(new Font("Monospaced", Font.BOLD, 56));
        title.setForeground(Color.WHITE);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        // Positioned in the lower-middle of the canvas, below the planet art.
        title.setBounds(0, 330, W, 80);
        add(title);

        // --- "Instructions", "Start", and (when a save exists) "Resume" buttons,
        // centered side by side below the title ---
        int btnW = 200;
        int btnH = 55;
        int gap = 40;
        // Only show a "Resume" button when the player has a saved game waiting.
        boolean showResume = SaveManager.hasSave();
        int buttonCount = showResume ? 3 : 2;
        int groupW = buttonCount * btnW + (buttonCount - 1) * gap;
        int startX = (W - groupW) / 2;
        int btnY = 450;

        JButton instructionsBtn = new JButton("Instructions");
        styleButton(instructionsBtn);
        instructionsBtn.setBounds(startX, btnY, btnW, btnH);
        // Clicking "Instructions" opens the how-to-play popup, centered on this
        // screen's window. The window is resolved lazily because the panel is not
        // yet attached to a frame at construction time.
        instructionsBtn.addActionListener(e -> {
            Window owner = SwingUtilities.getWindowAncestor(this);
            new InstructionsDialog(owner).setVisible(true);
        });
        add(instructionsBtn);

        JButton startBtn = new JButton("Start");
        styleButton(startBtn);
        startBtn.setBounds(startX + btnW + gap, btnY, btnW, btnH);
        // Clicking "Start" hands control to Main (via the registered callback),
        // which swaps this title screen for Level 1.
        startBtn.addActionListener(e -> {
            if (startCallback != null) {
                startCallback.run();
            }
        });
        // When a game is already in progress (a save exists), block starting a
        // new one so the player cannot run two games at once. They must Resume
        // (or finish/reset the current game) before starting fresh.
        if (showResume) {
            startBtn.setEnabled(false);
            startBtn.setToolTipText("Resume your saved game first");
        }
        add(startBtn);

        // --- "Resume" button, shown only when a saved game exists ---
        if (showResume) {
            JButton resumeBtn = new JButton("Resume");
            styleButton(resumeBtn);
            resumeBtn.setBounds(startX + 2 * (btnW + gap), btnY, btnW, btnH);
            // Clicking "Resume" hands control to Main (via the registered
            // callback), which jumps to the level recorded by SaveManager.
            resumeBtn.addActionListener(e -> {
                if (resumeCallback != null) {
                    resumeCallback.run();
                }
            });
            add(resumeBtn);
        }
    }

    /**
     * Applies the game's shared button styling (monospaced bold, white text on a
     * purple fill with a white border) to match the other menu panels.
     */
    private void styleButton(JButton button) {
        button.setFont(new Font("Monospaced", Font.BOLD, 24));
        button.setForeground(Color.WHITE);
        button.setBackground(new Color(0x3a1f5c));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (background != null) {
            // Stretch the artwork to fill the panel exactly.
            g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
        }
    }

    private static BufferedImage loadImage(String name) {
        try {
            return ImageIO.read(new File(name));
        } catch (IOException e) {
            System.err.println("StartScreenPanel: could not load image " + name);
            return null;
        }
    }
}
