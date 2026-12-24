package autoreseller;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Random;

public class AuctionDialog extends JDialog {
    private final GameEngine game;
    private final Car auctionCar;
    private final Runnable onFinishedCallback;

    private JLabel lblCurrentBid;
    private JLabel lblStatus;
    private JLabel lblBots;
    private JButton btnRaise;
    private JButton btnFold;

    private int currentBid;
    private int round = 1;
    private final int minStartPrice;
    private final Random random = new Random();
    private Timer botTimer;
    private boolean callbackDelivered;

    public AuctionDialog(JFrame owner, GameEngine game, Runnable onFinishedCallback) {
        super(owner, "Закрытые торги страховой компании", true);
        this.game = game;
        this.onFinishedCallback = onFinishedCallback;

        auctionCar = game.generateAuctionCar();
        minStartPrice = (int) (auctionCar.calculateMarketBasePrice() * 0.25);
        currentBid = Math.max(1, minStartPrice);

        setSize(450, 320);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getContentPane().setBackground(new Color(25, 25, 27));
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                stopBotTimer();
                deliverFinishedCallback();
            }

            @Override
            public void windowClosing(WindowEvent event) {
                stopBotTimer();
            }
        });

        JPanel topPanel = new JPanel(new GridLayout(2, 1));
        topPanel.setBackground(new Color(40, 42, 44));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel lblTitle = new JLabel("Лот: аварийный автомобиль [" + auctionCar.getCarClass() + " класс]");
        lblTitle.setForeground(Color.YELLOW);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblStatus = new JLabel("Стадия торгов: начало. Перебейте ставку ботов.");
        lblStatus.setForeground(Color.WHITE);
        topPanel.add(lblTitle);
        topPanel.add(lblStatus);
        add(topPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new GridLayout(3, 1));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        lblCurrentBid = new JLabel("Текущая ставка: " + currentBid + " ₽", SwingConstants.CENTER);
        lblCurrentBid.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblCurrentBid.setForeground(Color.GREEN);
        lblBots = new JLabel("Конкуренты: ожидают вашего хода...", SwingConstants.CENTER);
        lblBots.setForeground(Color.LIGHT_GRAY);
        centerPanel.add(lblCurrentBid);
        centerPanel.add(lblBots);
        add(centerPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        bottomPanel.setOpaque(false);
        btnRaise = new JButton("Повысить (+15 000 ₽)");
        btnFold = new JButton("Пасс / Выйти");
        btnRaise.addActionListener(event -> playerRaise());
        btnFold.addActionListener(event -> dispose());
        bottomPanel.add(btnRaise);
        bottomPanel.add(btnFold);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void playerRaise() {
        long nextBid = (long) currentBid + 15000L;
        if (nextBid > Integer.MAX_VALUE || game.getBalance() < nextBid) {
            JOptionPane.showMessageDialog(this, "У вас не хватает денег для повышения ставки!",
                    "Аукцион", JOptionPane.ERROR_MESSAGE);
            return;
        }

        currentBid = (int) nextBid;
        lblCurrentBid.setText("Текущая ставка: " + currentBid + " ₽");
        lblStatus.setText("Раунд " + round + ": ваша ставка принята. Ожидание ответа ботов...");
        btnRaise.setEnabled(false);
        stopBotTimer();

        botTimer = new Timer(800, event -> {
            if (!isDisplayable()) {
                stopBotTimer();
                return;
            }
            round++;
            double denominator = Math.max(1.0, auctionCar.calculateMarketBasePrice() * 0.65);
            double foldChance = Math.min(1.0, currentBid / denominator);

            if (random.nextDouble() > foldChance && round < 6) {
                int botIncrease = 10000 + random.nextInt(15000);
                long nextBotBid = (long) currentBid + botIncrease;
                if (nextBotBid > Integer.MAX_VALUE) {
                    finishAuctionWithPlayerWin();
                    return;
                }
                currentBid = (int) nextBotBid;
                lblCurrentBid.setText("Текущая ставка: " + currentBid + " ₽");
                lblBots.setText("Перекупщик-ИИ повысил ставку лота!");
                lblStatus.setText("Ваша ставка перебита! Будете повышать?");
                btnRaise.setEnabled(true);
            } else {
                finishAuctionWithPlayerWin();
            }
        });
        botTimer.setRepeats(false);
        botTimer.start();
    }

    private void finishAuctionWithPlayerWin() {
        stopBotTimer();
        lblBots.setText("Все конкуренты пасовали! Вы выиграли торги!");
        btnRaise.setVisible(false);
        btnFold.setText("Забрать автомобиль в гараж");
        for (java.awt.event.ActionListener listener : btnFold.getActionListeners()) {
            btnFold.removeActionListener(listener);
        }
        btnFold.addActionListener(event -> {
            if (game.buyAuctionCar(auctionCar, currentBid)) {
                JOptionPane.showMessageDialog(this,
                        "Лот успешно выкуплен! Эвакуатор доставил машину в ваш гараж.\nВложения в ремонт будут серьёзными.");
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, game.getAuctionPurchaseFailureReason(currentBid),
                        "Аукцион", JOptionPane.ERROR_MESSAGE);
                dispose();
            }
        });
    }

    private void stopBotTimer() {
        if (botTimer != null) {
            botTimer.stop();
            botTimer = null;
        }
    }

    private void deliverFinishedCallback() {
        if (!callbackDelivered && onFinishedCallback != null) {
            callbackDelivered = true;
            onFinishedCallback.run();
        }
    }
}
