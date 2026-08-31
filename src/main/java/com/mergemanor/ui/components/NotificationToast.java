package com.mergemanor.ui.components;

import com.mergemanor.util.AppColors;
import com.mergemanor.util.AppFonts;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Animated notification toast that slides in from the top-right and fades out.
 */
public class NotificationToast extends JWindow {

    public enum Type { SUCCESS, INFO, WARNING, ERROR }

    private float alpha = 0f;
    private Timer fadeIn, fadeOut, display;

    public NotificationToast(Window parent, String message, Type type) {
        super(parent);

        Color bgColor = switch (type) {
            case SUCCESS -> AppColors.SUCCESS_BG;
            case INFO    -> AppColors.INFO_BG;
            case WARNING -> AppColors.WARNING_BG;
            case ERROR   -> AppColors.ERROR_BG;
        };
        Color iconColor = switch (type) {
            case SUCCESS -> AppColors.SUCCESS;
            case INFO    -> AppColors.INFO;
            case WARNING -> AppColors.WARNING;
            case ERROR   -> AppColors.ERROR;
        };

        JPanel panel = new JPanel(new BorderLayout(14, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bgColor);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
                g2.setColor(iconColor);
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 12, 12));
                g2.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));

        JPanel iconLabel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(iconColor);
                
                int size = 22;
                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                
                g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                
                switch (type) {
                    case SUCCESS -> {
                        g2.drawLine(cx - size / 3, cy, cx - size / 12, cy + size / 4);
                        g2.drawLine(cx - size / 12, cy + size / 4, cx + size / 3, cy - size / 4);
                    }
                    case INFO -> {
                        g2.drawOval(cx - size / 2, cy - size / 2, size, size);
                        g2.fillRect(cx - 1, cy - size / 6, 2, size / 3);
                        g2.fillOval(cx - 1, cy - size / 3 - 1, 2, 2);
                    }
                    case WARNING -> {
                        int[] px = { cx, cx - size / 2, cx + size / 2 };
                        int[] py = { cy - size / 2, cy + size / 2, cy + size / 2 };
                        g2.drawPolygon(px, py, 3);
                        g2.fillRect(cx - 1, cy - size / 6, 2, size / 4);
                        g2.fillOval(cx - 1, cy + size / 4, 2, 2);
                    }
                    case ERROR -> {
                        g2.drawLine(cx - size / 4, cy - size / 4, cx + size / 4, cy + size / 4);
                        g2.drawLine(cx + size / 4, cy - size / 4, cx - size / 4, cy + size / 4);
                    }
                }
                g2.dispose();
            }
        };
        iconLabel.setOpaque(false);
        iconLabel.setPreferredSize(new Dimension(32, 32));

        JLabel msgLabel = new JLabel(message);
        msgLabel.setFont(AppFonts.bodyBold().deriveFont(18f));
        msgLabel.setForeground(AppColors.TEXT_PRIMARY);
        msgLabel.setOpaque(false);

        panel.add(iconLabel, BorderLayout.WEST);
        panel.add(msgLabel, BorderLayout.CENTER);

        getContentPane().add(panel);
        pack();
        setBackground(new Color(0, 0, 0, 0));

        // Position relative to board panel if playing, otherwise top-right of parent
        if (parent != null) {
            JComponent boardPanel = null;
            if (parent instanceof JFrame) {
                boardPanel = findBoardPanel(((JFrame) parent).getContentPane());
            }

            if (boardPanel != null && boardPanel.isShowing()) {
                try {
                    Point boardLoc = boardPanel.getLocationOnScreen();
                    int x = boardLoc.x + boardPanel.getWidth() + 20;
                    int y = boardLoc.y + 40;

                    // Clamp within parent window bounds
                    Point parentLoc = parent.getLocation();
                    int maxRight = parentLoc.x + parent.getWidth() - getWidth() - 20;
                    if (x > maxRight) {
                        x = maxRight;
                    }
                    setLocation(x, y);
                } catch (Exception ex) {
                    Point loc = parent.getLocation();
                    Dimension pSize = parent.getSize();
                    setLocation(loc.x + pSize.width - getWidth() - 20, loc.y + 60);
                }
            } else {
                Point loc = parent.getLocation();
                Dimension pSize = parent.getSize();
                setLocation(loc.x + pSize.width - getWidth() - 20, loc.y + 60);
            }
        }

        animate();
    }

    private static JComponent findBoardPanel(Container container) {
        if (container == null) return null;
        for (Component c : container.getComponents()) {
            if (c != null) {
                String className = c.getClass().getName();
                if (className.contains("BoardPanel")) {
                    return (JComponent) c;
                }
                if (c instanceof Container) {
                    JComponent found = findBoardPanel((Container) c);
                    if (found != null) return found;
                }
            }
        }
        return null;
    }

    private void animate() {
        fadeIn = new Timer(20, e -> {
            alpha = Math.min(1f, alpha + 0.08f);
            setVisible(true);
            repaint();
            if (alpha >= 1f) {
                ((Timer) e.getSource()).stop();
                startDisplay();
            }
        });
        fadeIn.start();
    }

    private void startDisplay() {
        display = new Timer(2500, e -> {
            ((Timer) e.getSource()).stop();
            startFadeOut();
        });
        display.setRepeats(false);
        display.start();
    }

    private void startFadeOut() {
        fadeOut = new Timer(20, e -> {
            alpha = Math.max(0f, alpha - 0.06f);
            repaint();
            if (alpha <= 0f) {
                ((Timer) e.getSource()).stop();
                setVisible(false);
                dispose();
            }
        });
        fadeOut.start();
    }

    /** Shows a success toast. */
    public static void showSuccess(Window parent, String msg) {
        SwingUtilities.invokeLater(() -> new NotificationToast(parent, msg, Type.SUCCESS));
    }

    /** Shows an info toast. */
    public static void showInfo(Window parent, String msg) {
        SwingUtilities.invokeLater(() -> new NotificationToast(parent, msg, Type.INFO));
    }

    /** Shows a warning toast. */
    public static void showWarning(Window parent, String msg) {
        SwingUtilities.invokeLater(() -> new NotificationToast(parent, msg, Type.WARNING));
    }

    /** Shows an error toast. */
    public static void showError(Window parent, String msg) {
        SwingUtilities.invokeLater(() -> new NotificationToast(parent, msg, Type.ERROR));
    }
}
