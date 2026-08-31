import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * ScreenCapture — uses java.awt.Robot to capture the full screen.
 * Run AFTER the game is visible on screen.
 * Usage: java ScreenCapture <outputPath>
 */
public class ScreenCapture {
    public static void main(String[] args) throws Exception {
        String outPath = args.length > 0 ? args[0] : "screenshot.png";
        Robot robot = new Robot();
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        Rectangle screenRect = new Rectangle(screenSize);
        BufferedImage capture = robot.createScreenCapture(screenRect);
        File out = new File(outPath);
        ImageIO.write(capture, "PNG", out);
        System.out.println("Saved: " + out.getAbsolutePath() + " (" + capture.getWidth() + "x" + capture.getHeight() + ")");
    }
}
