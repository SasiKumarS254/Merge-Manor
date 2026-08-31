import com.mergemanor.ui.MainFrame;
import com.mergemanor.ui.ScreenManager;
import com.mergemanor.util.AppColors;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * CaptureAllScreenshots — headless-friendly Swing component renderer.
 *
 * Uses JFrame.printAll() / JPanel.print() to render every game screen
 * into a BufferedImage without needing a physical display (no Robot/screen capture).
 *
 * Run from the project root:
 *   java -cp target/merge-manor-1.0.0.jar com.mergemanor.capture.CaptureAllScreenshots
 */
public class CaptureAllScreenshots {

    private static final String OUT_DIR = "capstone_evidence";
    private static final Dimension FRAME_SIZE = new Dimension(1440, 900);

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "false");
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");

        File outDir = new File(OUT_DIR);
        outDir.mkdirs();

        CountDownLatch latch = new CountDownLatch(1);

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {}

            // Configure UI defaults (mirrors Main.configureUI)
            UIManager.put("Button.focus", new Color(0, 0, 0, 0));
            UIManager.put("Panel.background", AppColors.BACKGROUND);

            // Build and show the frame — required for layout pass
            MainFrame frame = MainFrame.getInstance();
            frame.setVisible(true);
            frame.setSize(FRAME_SIZE);
            frame.setLocationRelativeTo(null);

            ScreenManager sm = ScreenManager.getInstance();

            // --- Screenshot 08: Running build - Main Menu ---
            sm.navigate(ScreenManager.Screen.MAIN_MENU);
            frame.validate();
            saveFrameImage(frame, OUT_DIR + "/08_running_build.png");
            System.out.println("[08] Main menu captured.");

            // --- Screenshot 03: Game UI (Stage selection) ---
            sm.navigate(ScreenManager.Screen.STAGE_SELECT);
            frame.validate();
            saveFrameImage(frame, OUT_DIR + "/03_game_ui.png");
            System.out.println("[03] Stage selection captured.");

            // --- Screenshot 09: Real test — gameplay screen ---
            sm.setSelectedStage(1);
            sm.setSelectedLevel(1);
            sm.navigate(ScreenManager.Screen.GAMEPLAY);
            frame.validate();
            // Wait for the gameplay screen to initialize (timer + board)
            try { Thread.sleep(1500); } catch (Exception ignored) {}
            SwingUtilities.invokeLater(() -> {
                saveFrameImage(frame, OUT_DIR + "/09_real_test_output.png");
                System.out.println("[09] Gameplay captured.");
                latch.countDown();
            });
        });

        latch.await(30, TimeUnit.SECONDS);
        System.out.println("All UI screenshots done. Exiting.");
        System.exit(0);
    }

    private static void saveFrameImage(JFrame frame, String path) {
        try {
            Dimension size = frame.getSize();
            if (size.width <= 0) size = FRAME_SIZE;
            BufferedImage img = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            frame.printAll(g2);
            g2.dispose();
            ImageIO.write(img, "PNG", new File(path));
            System.out.println("Saved: " + path + " (" + size.width + "x" + size.height + ")");
        } catch (Exception e) {
            System.err.println("Error saving " + path + ": " + e.getMessage());
        }
    }
}
