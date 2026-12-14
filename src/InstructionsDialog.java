import java.awt.*;
import javax.swing.*;

/**
 * InstructionsDialog class
 * A themed, borderless popup window that explains how to play. It is shown when
 * the player clicks "Instructions" on the start screen. Because the dialog is
 * undecorated (no native title bar), it provides its own close "X" button in the
 * top-right corner: clicking it disposes the popup.
 *
 * @author Vihitha Kumar
 * @version December 12, 2026
 */
public class InstructionsDialog extends JDialog {

    private static final int W = 660;
    private static final int H = 480;

    public InstructionsDialog(Window owner) {
        super(owner, "Instructions", ModalityType.APPLICATION_MODAL);
        setSize(W, H);
        setUndecorated(true); // we draw our own close button instead of a title bar
        setLocationRelativeTo(owner);

        JPanel content = new JPanel(null);
        content.setBackground(new Color(0x160a24)); // dark purple, matches the game
        content.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        setContentPane(content);

        // --- Close "X" button pinned to the top-right corner ---
        JButton closeBtn = new JButton("X");
        closeBtn.setFont(new Font("Monospaced", Font.BOLD, 18));
        closeBtn.setForeground(Color.WHITE);
        closeBtn.setBackground(new Color(0x3a1f5c));
        closeBtn.setFocusPainted(false);
        closeBtn.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        int closeSize = 36;
        closeBtn.setBounds(W - closeSize - 10, 10, closeSize, closeSize);
        // Clicking the X dismisses the popup.
        closeBtn.addActionListener(e -> dispose());
        content.add(closeBtn);

        // --- "Instructions:" heading ---
        JLabel heading = new JLabel("Instructions:");
        heading.setFont(new Font("Monospaced", Font.BOLD, 28));
        heading.setForeground(Color.WHITE);
        heading.setBounds(24, 24, W - 48 - closeSize, 40);
        content.add(heading);

        // --- The instructional text ---
        // Split into short, fixed lines so the monospaced text never runs past
        // the popup edge. Each line is its own label; an empty line separates
        // the bullets. This guarantees every letter is shown.
        String[] lines = {
            "- You play as Kaneya, a lost planet trying to",
            "  find her way home. Use the Arrow Keys to",
            "  control Kaneya.",
            "",
            "- To return Kaneya back to her solar system,",
            "  you\u2019ll have to win all 3 pieces of a map.",
            "",
            "- To win map pieces, you must beat several",
            "  challenges within each foreign solar system\u2019s",
            "  maze and collect all 3 tokens in each level.",
        };
        int lineX = 24;
        int lineY = 80;
        int lineH = 26;
        for (String line : lines) {
            JLabel l = new JLabel(line);
            l.setFont(new Font("Monospaced", Font.PLAIN, 16));
            l.setForeground(Color.WHITE);
            l.setBounds(lineX, lineY, W - 48, lineH);
            content.add(l);
            lineY += lineH;
        }
    }
}
