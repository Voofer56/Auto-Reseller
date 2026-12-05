package autoreseller;

import javax.swing.*;
import java.awt.*;
import java.util.Random;

public class AuctionDialog extends JDialog {
    private final GameEngine game;
    private final Car auctionCar;
    private final Runnable onFinishedCallback;

    private JLabel lblCurrentBid, lblStatus, lblBots;
    private JButton btnRaise, btnFold;

    private int currentBid;
    private int botBid;
    private int round = 1;
    private final int minStartPrice;
    private final java.util.Random random = new Random();

    public AuctionDialog(JFrame owner, GameEngine game, Runnable onFinishedCallback) {
        super(owner, "🔨 Закрытые торги страховой компании", true);
        this.game = game;
        this.onFinishedCallback = onFinishedCallback;

        // Генерируем "кота в мешке"
        this.auctionCar = game.generateAuctionCar();
        this.minStartPrice = (int) (auctionCar.calculateMarketBasePrice() * 0.25); // Старт с 25% от цены
        this.currentBid = minStartPrice;

        setSize(450, 320);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(25, 25, 27));

        // Верхняя панель
        JPanel topPanel = new JPanel(new GridLayout(2, 1));
        topPanel.setBackground(new Color(40, 42, 44));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel lblTitle = new JLabel("Лот: Аварийный авто [" + auctionCar.getCarClass() + " класс]");
        lblTitle.setForeground(Color.YELLOW); lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));

        lblStatus = new JLabel("Стадия торгов: Начало. Перебейте ставку ботов.");
        lblStatus.setForeground(Color.WHITE);

        topPanel.add(lblTitle); topPanel.add(lblStatus);
        add(topPanel, BorderLayout.NORTH);

        // Центр — Ставки
        JPanel centerPanel = new JPanel(new GridLayout(3, 1));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        lblCurrentBid = new JLabel("Текущая ставка: " + currentBid + " ₽", SwingConstants.CENTER);
        lblCurrentBid.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblCurrentBid.setForeground(Color.GREEN);

        lblBots = new JLabel("Конкуренты: Ожидают вашего хода...", SwingConstants.CENTER);
        lblBots.setForeground(Color.LIGHT_GRAY);

        centerPanel.add(lblCurrentBid);
        centerPanel.add(lblBots);
        add(centerPanel, BorderLayout.CENTER);

        // Низ — Кнопки действий
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        bottomPanel.setOpaque(false);

        btnRaise = new JButton("➕ Повысить (+15 000 ₽)");
        btnFold = new JButton("❌ Пасс / Выйти");

        btnRaise.addActionListener(e -> playerRaise());
        btnFold.addActionListener(e -> dispose());

        bottomPanel.add(btnRaise);
        bottomPanel.add(btnFold);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void playerRaise() {
        if (game.getBalance() < currentBid + 15000) {
            JOptionPane.showMessageDialog(this, "У вас не хватает денег для повышения ставки!", "Аукцион", JOptionPane.ERROR_MESSAGE);
            return;
        }

        currentBid += 15000;
        lblCurrentBid.setText("Текущая ставка: " + currentBid + " ₽");
        lblStatus.setText("Раунд " + round + ": Ваша ставка принята. Ожидание ответа ботов...");
        btnRaise.setEnabled(false);

        // Ответ ИИ через небольшую искусственную задержку Swing-таймера
        Timer botTimer = new Timer(800, evt -> {
            round++;
            // Шанс ботов перебить ставку падает по мере роста цены
            double foldChance = (double) currentBid / (auctionCar.calculateMarketBasePrice() * 0.65);

            if (random.nextDouble() > foldChance && round < 6) {
                botBid = currentBid + 10000 + random.nextInt(15000);
                currentBid = botBid;
                lblCurrentBid.setText("Текущая ставка: " + currentBid + " ₽");
                lblBots.setText("🤖 Перекупщик_ИИ повысил ставку лота!");
                lblStatus.setText("Ваша ставка перебита! Будете повышать?");
                btnRaise.setEnabled(true);
            } else {
                // ПОБЕДА! Боты спасовали
                lblBots.setText("🎉 Все конкуренты пасовали! Вы выиграли торгах!");
                btnRaise.setVisible(false);
                btnFold.setText("📋 Забрать авто в гараж");

                for (java.awt.event.ActionListener al : btnFold.getActionListeners()) btnFold.removeActionListener(al);
                btnFold.addActionListener(e -> {
                    if (game.buyAuctionCar(auctionCar, currentBid)) {
                        JOptionPane.showMessageDialog(this, "Лот успешно выкуплен! Эвакуатор доставил машину в ваш Гараж.\nВложения в ремонт будут серьезными.");
                        onFinishedCallback.run();
                        dispose();
                    } else {
                        JOptionPane.showMessageDialog(this, "Ошибка! Гараж переполнен, освободите слот!", "Гараж", JOptionPane.ERROR_MESSAGE);
                        dispose();
                    }
                });
            }
        });
        botTimer.setRepeats(false);
        botTimer.start();
    }
}
