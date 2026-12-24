package autoreseller;

import javax.swing.*;
import java.awt.*;

public class HackingGamePanel extends JPanel {
    private int sliderX = 0;
    private int sliderDirection = 6;
    private final int targetMin = 100;
    private final int targetMax = 150;
    private final Timer animTimer;
    private boolean isFinished = false;
    private boolean isWon = false;

    public HackingGamePanel() {
        setPreferredSize(new Dimension(260, 60));
        setBackground(new Color(15, 16, 18));
        setBorder(BorderFactory.createLineBorder(new Color(0, 255, 127), 1));

        animTimer = new Timer(15, e -> {
            if (!isFinished) {
                sliderX += sliderDirection;
                if (sliderX <= 0) {
                    sliderX = 0;
                    sliderDirection = -sliderDirection;
                } else if (sliderX >= 235) {
                    sliderX = 235;
                    sliderDirection = -sliderDirection;
                }
                repaint();
            }
        });
        animTimer.start();
    }

    public boolean triggerLockClick() {
        if (isFinished) return isWon;
        isFinished = true;
        animTimer.stop();
        isWon = sliderX >= targetMin && sliderX <= targetMax;
        repaint();
        return isWon;
    }

    public void stopGame() {
        if (!isFinished) {
            isFinished = true;
            isWon = false;
        }
        if (animTimer != null) {
            animTimer.stop();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(new Color(35, 38, 42));
        g2.fillRect(10, 25, 240, 14);

        g2.setColor(new Color(46, 204, 113, 220));
        g2.fillRect(targetMin + 10, 22, targetMax - targetMin, 20);

        if (!isFinished) {
            g2.setColor(Color.WHITE);
        } else {
            g2.setColor(isWon ? new Color(39, 174, 96) : new Color(192, 57, 43));
        }
        g2.fillRect(sliderX + 10, 16, 10, 32);

        g2.setFont(new Font("Courier New", Font.BOLD, 10));
        if (!isFinished) {
            g2.setColor(Color.YELLOW);
            g2.drawString("ПОЙМАЙ СИГНАЛ В ЗЕЛЕНОЙ ЗОНЕ", 15, 14);
        } else if (isWon) {
            g2.setColor(Color.GREEN);
            g2.drawString("УСПЕХ: ОДОМЕТР СКОРРЕКТИРОВАН!", 15, 14);
        } else {
            g2.setColor(Color.RED);
            g2.drawString("СБОЙ: ДАННЫЕ ЗАЦИКЛИЛИСЬ!", 15, 14);
        }
    }
}
