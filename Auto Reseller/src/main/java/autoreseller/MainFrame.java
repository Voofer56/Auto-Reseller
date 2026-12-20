package autoreseller;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Locale;
import java.util.List;

public class MainFrame extends JFrame {
    private final GameEngine game;
    private JLabel lblBalance, lblTime, lblReputation;
    private JPanel mainCardPanel, hubPanel, marketPanel, garagePanel, historyPanel, statsPanel;
    private JTextArea historyText;
    private JLabel statsSummary;
    private JPanel marketOffersContainer, garageCarsContainer;
    private PixelButton btnUpgradeGarage;
    private CardLayout cardLayout;
    private Timer gameTimer;
    private Timer clickerSaveTimer;

    public static class PixelButton extends JButton {
        public PixelButton(String text, Color textColor, Color bgColor) {
            super(text);
            setFont(new Font("Courier New", Font.BOLD, 13));
            setForeground(textColor);
            setBackground(bgColor);
            setFocusPainted(false);
            setContentAreaFilled(true);
            Border pixelBorder = BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Color.BLACK, 2),
                    BorderFactory.createEmptyBorder(6, 12, 6, 12)
            );
            setBorder(pixelBorder);
            setCursor(new Cursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            super.paintComponent(g);
        }
    }

    public MainFrame() {
        this.game = new GameEngine();
        this.game.setStorageWarningListener(message -> SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(this, message, "Ошибка сохранения", JOptionPane.ERROR_MESSAGE)));

        setTitle("Auto Reseller");
        setSize(1100, 740);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (gameTimer != null) gameTimer.stop();
                if (clickerSaveTimer != null) clickerSaveTimer.stop();
                game.saveGame();
                dispose();
            }
        });

        createTopGameBar();

        cardLayout = new CardLayout();
        mainCardPanel = new JPanel(cardLayout);

        createHubScreen();
        createMarketScreen();
        createGarageScreen();
        createHistoryScreen();
        createStatsScreen();

        mainCardPanel.add(hubPanel, "HUB");
        mainCardPanel.add(marketPanel, "MARKET");
        mainCardPanel.add(garagePanel, "GARAGE");
        mainCardPanel.add(historyPanel, "HISTORY");
        mainCardPanel.add(statsPanel, "STATS");

        add(mainCardPanel, BorderLayout.CENTER);

        game.setBuyerCallListener(this::handleIncomingBuyerCall);
        game.setFraudDetectionListener((car, fine, reputationLoss) -> SwingUtilities.invokeLater(() -> {
            String fineText = fine > 0 ? "Штраф: " + fine + " ₽." : "Штраф не списан: на балансе недостаточно средств.";
            JOptionPane.showMessageDialog(this,
                    "ПОКУПАТЕЛЬ ОБНАРУЖИЛ СКРУТКУ ПРОБЕГА!\n\n" +
                    "Автомобиль: " + car.getModel() + "\n" +
                    fineText + "\n" +
                    "Репутация снижена на " + reputationLoss + ".\n" +
                    "Объявление осталось активным.",
                    "Обнаружена скрутка", JOptionPane.WARNING_MESSAGE);
            updateUIElements();
        }));

        gameTimer = new Timer(1000, e -> {
            int oldHour = game.getHour();
            game.tickTime();
            updateGameBarValues();

            if (game.getHour() >= 20 && oldHour < 20) {
                updateUIElements();
            }
        });
        gameTimer.start();

        cardLayout.show(mainCardPanel, "HUB");
        updateUIElements();

        String storageNotice = game.consumeStorageWarning();
        if (storageNotice != null) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, storageNotice,
                    "Сохранение игры", JOptionPane.WARNING_MESSAGE));
        }
        if (game.consumeWelcomePending()) {
            SwingUtilities.invokeLater(this::showWelcomeDialog);
        }
    }

    private void showWelcomeDialog() {
        JDialog dialog = new JDialog(this, "AUTO RESELLER — ДОБРО ПОЖАЛОВАТЬ", true);
        dialog.setSize(620, 390);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(12, 12));
        dialog.getContentPane().setBackground(new Color(15, 15, 18));

        JLabel title = new JLabel("AUTO RESELLER", SwingConstants.CENTER);
        title.setFont(new Font("Courier New", Font.BOLD, 27));
        title.setForeground(new Color(0, 255, 127));
        title.setBorder(BorderFactory.createEmptyBorder(22, 10, 8, 10));
        dialog.add(title, BorderLayout.NORTH);

        JTextArea description = new JTextArea(
                "Добро пожаловать в мир автомобильной перепродажи!" +
                        "Ваша задача — построить собственный бизнес на покупке и продаже автомобилей. " +
                        "Ищите выгодные предложения на рынке, проверяйте техническое и юридическое состояние машин, " +
                        "при необходимости ремонтируйте их и выставляйте на продажу." +
                        "Учитывайте состояние автомобиля, пробег, спрос покупателей и возможные риски. " +
                        "Каждая удачная сделка приближает вас к главной цели." +
                        "ЦЕЛЬ ИГРЫ: накопить 10 000 000 ₽."
        );
        description.setEditable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(new Font("Courier New", Font.PLAIN, 14));
        description.setForeground(Color.WHITE);
        description.setBackground(new Color(25, 25, 30));
        description.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0, 255, 127), 2),
                BorderFactory.createEmptyBorder(15, 18, 15, 18)
        ));
        description.setMargin(new Insets(5, 5, 5, 5));
        dialog.add(description, BorderLayout.CENTER);

        PixelButton start = new PixelButton("[ НАЧАТЬ ИГРУ ]", Color.BLACK, new Color(0, 255, 127));
        start.addActionListener(e -> dialog.dispose());
        JPanel bottom = new JPanel();
        bottom.setBackground(new Color(15, 15, 18));
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 10, 15, 10));
        bottom.add(start);
        dialog.add(bottom, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void showCompletionDialog() {
        JDialog dialog = new JDialog(this, "AUTO RESELLER — ЦЕЛЬ ДОСТИГНУТА", true);
        dialog.setSize(560, 270);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.getContentPane().setBackground(new Color(15, 15, 18));

        JLabel title = new JLabel("ИГРА ПРОЙДЕНА!", SwingConstants.CENTER);
        title.setFont(new Font("Courier New", Font.BOLD, 25));
        title.setForeground(new Color(0, 255, 127));
        title.setBorder(BorderFactory.createEmptyBorder(25, 10, 5, 10));
        dialog.add(title, BorderLayout.NORTH);

        JLabel message = new JLabel("<html><div style='text-align:center;'>Вы накопили 10 000 000 ₽.<br>" +
                "Но можно продолжать перепродажу!</div></html>", SwingConstants.CENTER);
        message.setFont(new Font("Courier New", Font.BOLD, 14));
        message.setForeground(Color.WHITE);
        dialog.add(message, BorderLayout.CENTER);

        PixelButton newGame = new PixelButton("[ НОВАЯ ИГРА ]", Color.BLACK, new Color(0, 255, 127));
        PixelButton continueGame = new PixelButton("[ ПРОДОЛЖИТЬ ]", Color.WHITE, new Color(45, 47, 52));
        newGame.addActionListener(e -> {
            game.resetToDefaultSettings();
            cardLayout.show(mainCardPanel, "HUB");
            updateUIElements();
            dialog.dispose();
            showWelcomeDialog();
        });
        continueGame.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        buttons.setBackground(new Color(15, 15, 18));
        buttons.add(newGame);
        buttons.add(continueGame);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void handleIncomingBuyerCall(Car car, int playerPrice, int initialBuyerOffer) {
        SwingUtilities.invokeLater(() -> {
            try {
                if (!game.getGarage().contains(car) || !game.getActiveSales().containsKey(car)) return;
                BargainDialog dialogue = new BargainDialog(this, game, car, playerPrice,
                        initialBuyerOffer, this::updateUIElements);
                dialogue.setVisible(true);
            } finally {
                game.finishBuyerCall(car);
            }
        });
    }

    private void createTopGameBar() {
        JPanel topBar = new JPanel(new GridLayout(1, 4, 10, 0));
        topBar.setBackground(new Color(15, 15, 18));
        topBar.setBorder(BorderFactory.createEmptyBorder(12, 15, 12, 15));

        lblBalance = createPixelHeaderLabel(new Color(0, 255, 127));
        topBar.add(createBlockPanel(lblBalance, "БАЛАНС"));

        lblTime = createPixelHeaderLabel(Color.WHITE);
        topBar.add(createBlockPanel(lblTime, "ИГРОВОЕ ВРЕМЯ"));

        lblReputation = createPixelHeaderLabel(Color.CYAN);
        topBar.add(createBlockPanel(lblReputation, "РЕЙТИНГ ПЕРЕКУПА"));

        JPanel btnGroup = new JPanel(new GridLayout(1, 2, 5, 0));
        btnGroup.setOpaque(false);
        PixelButton btnNextDay = new PixelButton("[ СЛЕД. ДЕНЬ ]", Color.WHITE, new Color(40, 45, 50));
        PixelButton btnReset = new PixelButton("[ СБРОС ]", Color.WHITE, new Color(130, 30, 30));

        btnNextDay.addActionListener(e -> {
            String morningResult = game.nextDayWithEvent();
            JOptionPane.showMessageDialog(this, morningResult, "Новое утро", JOptionPane.INFORMATION_MESSAGE);
            updateUIElements();
        });

        btnReset.addActionListener(e -> {
            int check = JOptionPane.showConfirmDialog(this, "Обнулить весь прогресс?", "Сброс", JOptionPane.YES_NO_OPTION);
            if (check == JOptionPane.YES_OPTION) {
                game.resetToDefaultSettings();
                cardLayout.show(mainCardPanel, "HUB");
                updateUIElements();
                showWelcomeDialog();
            }
        });

        btnGroup.add(btnNextDay); btnGroup.add(btnReset);
        topBar.add(btnGroup);

        add(topBar, BorderLayout.NORTH);
    }

    private JLabel createPixelHeaderLabel(Color fontColor) {
        JLabel lbl = new JLabel("", SwingConstants.CENTER);
        lbl.setFont(new Font("Courier New", Font.BOLD, 15));
        lbl.setForeground(fontColor);
        return lbl;
    }

    private JPanel createBlockPanel(JLabel label, String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(25, 25, 28));
        p.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1), title, 0, 0, new Font("Courier New", Font.BOLD, 9), Color.GRAY));
        p.add(label, BorderLayout.CENTER);
        return p;
    }

    private void updateGameBarValues() {
        lblBalance.setText(game.getBalance() + " ₽");
        String minStr = game.getMinute() < 10 ? "0" + game.getMinute() : String.valueOf(game.getMinute());
        lblTime.setText("ДЕНЬ " + game.getDay() + " | " + game.getHour() + ":" + minStr);
        lblReputation.setText(game.getReputation() + "%  (МЕСТ: " + game.getGarage().size() + "/" + game.getGarageSlots() + ")");

        if (game.getBalance() >= 10_000_000 && !game.isGameCompleted()) {
            game.markGameCompleted();
            showCompletionDialog();
        }
    }

    private void createHubScreen() {
        hubPanel = new PixelBackgroundPanel(new BorderLayout());

        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        titlePanel.setOpaque(false);
        titlePanel.setBorder(BorderFactory.createEmptyBorder(30, 10, 15, 10));
        JLabel lblTitle = new JLabel("AUTO RESELLER");
        lblTitle.setFont(new Font("Courier New", Font.BOLD, 26));
        lblTitle.setForeground(Color.YELLOW);
        titlePanel.add(lblTitle);
        hubPanel.add(titlePanel, BorderLayout.NORTH);

        JPanel menuGrid = new JPanel(new GridLayout(7, 1, 0, 10));
        menuGrid.setOpaque(false);
        menuGrid.setBorder(BorderFactory.createEmptyBorder(10, 340, 40, 340));

        PixelButton btnGoMarket = new PixelButton("[  ОТКРЫТЬ АВТОРЫНОК ]", Color.WHITE, new Color(41, 128, 185));
        PixelButton btnGoGarage = new PixelButton("[  МОЙ ГАРАЖ ]", new Color(0, 255, 127), new Color(30, 35, 30));
        PixelButton btnOpenAuction = new PixelButton("[  ЗАКРЫТЫЙ АУКЦИОН БИТЫХ АВТО (5 000 ₽) ]", Color.WHITE, new Color(211, 84, 0));
        PixelButton btnGoClicker = new PixelButton("[ 🛠 РАБОТА / КЛИКЕР ]", Color.YELLOW, new Color(40, 40, 35));
        PixelButton btnHistory = new PixelButton("[  ИСТОРИЯ СДЕЛОК ]", Color.WHITE, new Color(54, 76, 92));
        PixelButton btnStats = new PixelButton("[  СТАТИСТИКА ИГРОКА ]", Color.WHITE, new Color(65, 80, 60));
        PixelButton btnExit = new PixelButton("[  ВЫЙТИ ИЗ ИГРЫ ]", Color.LIGHT_GRAY, new Color(50, 50, 55));

        btnGoMarket.addActionListener(e -> cardLayout.show(mainCardPanel, "MARKET"));
        btnGoGarage.addActionListener(e -> cardLayout.show(mainCardPanel, "GARAGE"));

        btnOpenAuction.addActionListener(e -> {
            if (game.getGarage().size() >= game.getGarageSlots()) {
                JOptionPane.showMessageDialog(this, "Аукцион заблокирован: Освободите место в гараже!", "Ошибка", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (game.payAuctionFee()) {
                updateGameBarValues();
                AuctionDialog auction = new AuctionDialog(this, game, this::updateUIElements);
                auction.setVisible(true);
            } else {
                JOptionPane.showMessageDialog(this, "Не хватает денег на входной билет!", "Аукцион", JOptionPane.ERROR_MESSAGE);
            }
        });

        btnGoClicker.addActionListener(e -> openStandaloneClickerWindow());
        btnHistory.addActionListener(e -> { refreshHistoryScreen(); cardLayout.show(mainCardPanel, "HISTORY"); });
        btnStats.addActionListener(e -> { refreshStatsScreen(); cardLayout.show(mainCardPanel, "STATS"); });
        btnExit.addActionListener(e -> {
            game.saveGame();
            if (gameTimer != null) gameTimer.stop();
            dispose();
        });

        menuGrid.add(btnGoMarket); menuGrid.add(btnGoGarage);
        menuGrid.add(btnOpenAuction); menuGrid.add(btnGoClicker);
        menuGrid.add(btnHistory); menuGrid.add(btnStats); menuGrid.add(btnExit);

        hubPanel.add(menuGrid, BorderLayout.CENTER);
    }

    private void createMarketScreen() {
        marketPanel = new PixelBackgroundPanel(new BorderLayout(10, 10));

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        topRow.setBorder(BorderFactory.createEmptyBorder(10, 15, 0, 15));

        PixelButton btnBack = new PixelButton("[ НАЗАД В МЕНЮ ]", Color.WHITE, Color.DARK_GRAY);
        btnBack.addActionListener(e -> cardLayout.show(mainCardPanel, "HUB"));
        topRow.add(btnBack, BorderLayout.WEST);
        marketPanel.add(topRow, BorderLayout.NORTH);

        marketOffersContainer = new JPanel(new GridLayout(0, 1, 10, 10));
        marketOffersContainer.setBackground(new Color(20, 20, 22));
        marketPanel.add(new JScrollPane(marketOffersContainer), BorderLayout.CENTER);
    }

    private void createGarageScreen() {
        garagePanel = new PixelBackgroundPanel(new BorderLayout(10, 10));

        JPanel topRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 0));
        topRow.setBackground(new Color(25, 25, 28));
        topRow.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));

        PixelButton btnBack = new PixelButton("[ НАЗАД В МЕНЮ ]", Color.WHITE, Color.DARK_GRAY);
        btnBack.addActionListener(e -> cardLayout.show(mainCardPanel, "HUB"));
        topRow.add(btnBack);

        btnUpgradeGarage = new PixelButton("[  РАСШИРИТЬ ГАРАЖ ]", Color.WHITE, new Color(34, 153, 84));
        btnUpgradeGarage.addActionListener(e -> {
            if (game.upgradeGarage()) {
                updateUIElements();
            } else {
                JOptionPane.showMessageDialog(this, "Не хватает денег на новый гараж!", "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });
        topRow.add(btnUpgradeGarage);
        garagePanel.add(topRow, BorderLayout.NORTH);
        garageCarsContainer = new JPanel(new GridLayout(0, 1, 10, 10));
        garageCarsContainer.setBackground(new Color(20, 20, 22));
        garagePanel.add(new JScrollPane(garageCarsContainer), BorderLayout.CENTER);
    }
    private void createHistoryScreen() {
        historyPanel = new PixelBackgroundPanel(new BorderLayout(10, 10));
        historyPanel.setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = screenTitle("ИСТОРИЯ СДЕЛОК");
        header.add(title, BorderLayout.CENTER);
        PixelButton back = new PixelButton("[ НАЗАД ]", Color.WHITE, new Color(45, 52, 62));
        back.addActionListener(e -> cardLayout.show(mainCardPanel, "HUB"));
        header.add(back, BorderLayout.WEST);
        historyPanel.add(header, BorderLayout.NORTH);
        historyText = new JTextArea();
        historyText.setEditable(false);
        historyText.setFont(new Font("Monospaced", Font.PLAIN, 13));
        historyText.setForeground(new Color(225, 235, 230));
        historyText.setBackground(new Color(25, 31, 35));
        historyText.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        JScrollPane scroll = new JScrollPane(historyText);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(75, 105, 91), 2));
        historyPanel.add(scroll, BorderLayout.CENTER);
    }

    private void createStatsScreen() {
        statsPanel = new PixelBackgroundPanel(new BorderLayout(10, 10));
        statsPanel.setBorder(BorderFactory.createEmptyBorder(14, 18, 18, 18));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(screenTitle("СТАТИСТИКА ИГРОКА"), BorderLayout.CENTER);
        PixelButton back = new PixelButton("[ НАЗАД ]", Color.WHITE, new Color(45, 52, 62));
        back.addActionListener(e -> cardLayout.show(mainCardPanel, "HUB"));
        header.add(back, BorderLayout.WEST);
        statsPanel.add(header, BorderLayout.NORTH);
        statsSummary = new JLabel("", SwingConstants.CENTER);
        statsSummary.setFont(new Font("Monospaced", Font.BOLD, 17));
        statsSummary.setForeground(new Color(225, 240, 230));
        statsSummary.setOpaque(true);
        statsSummary.setBackground(new Color(25, 31, 35));
        statsSummary.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(75, 105, 91), 2),
                BorderFactory.createEmptyBorder(35, 25, 35, 25)));
        statsPanel.add(statsSummary, BorderLayout.CENTER);
    }

    private JLabel screenTitle(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(new Font("Monospaced", Font.BOLD, 23));
        label.setForeground(new Color(154, 220, 174));
        label.setBorder(BorderFactory.createEmptyBorder(8, 8, 16, 8));
        return label;
    }

    private void refreshHistoryScreen() {
        StringBuilder text = new StringBuilder("ПОСЛЕДНИЕ ОПЕРАЦИИ\n");
        text.append("============================================================\n\n");
        if (game.getTransactionHistory().isEmpty()) {
            text.append("Пока сделок нет. Купите первый автомобиль на авторынке.");
        } else {
            for (String entry : game.getTransactionHistory()) text.append("•  ").append(entry).append("\n\n");
        }
        historyText.setText(text.toString());
        historyText.setCaretPosition(0);
    }

    private void refreshStatsScreen() {
        statsSummary.setText("<html><div style='text-align:center; line-height:1.8;'>" +
                "<span style='color:#9adcae;'>AUTO RESELLER / ЛИЧНОЕ ДЕЛО</span><br><br>" +
                "Текущий баланс: " + formatMoney(game.getBalance()) + " ₽<br>" +
                "Куплено автомобилей: " + game.getTotalPurchases() + "<br>" +
                "Продано автомобилей: " + game.getTotalSales() + "<br>" +
                "Расходы на покупку: " + formatMoney(game.getTotalSpent()) + " ₽<br>" +
                "Выручка от продаж: " + formatMoney(game.getTotalEarned()) + " ₽<br>" +
                "Разница выручки и закупок: " + formatMoney(game.getNetProfit()) + " ₽<br>" +
                "Репутация: " + game.getReputation() + "%<br>" +
                "Игровой день: " + game.getDay() + "<br>" +
                "Цель: 10 000 000 ₽</div></html>");
    }

    private static class PixelBackgroundPanel extends JPanel {
        PixelBackgroundPanel(LayoutManager layout) { super(layout); setOpaque(true); }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            int w = getWidth(), h = getHeight();
            g.setPaint(new GradientPaint(0, 0, new Color(30, 39, 43), w, h, new Color(15, 21, 25)));
            g.fillRect(0, 0, w, h);
            g.setColor(new Color(105, 145, 125, 18));
            for (int x = 0; x < w; x += 24) g.drawLine(x, 0, x, h);
            for (int y = 0; y < h; y += 24) g.drawLine(0, y, w, y);
            g.setColor(new Color(125, 170, 145, 15));
            for (int x = 12; x < w; x += 48) for (int y = 12; y < h; y += 48) g.fillRect(x, y, 2, 2);
            g.dispose();
        }
    }

    public void updateUIElements() {
        updateGameBarValues();
        if (historyText != null) refreshHistoryScreen();
        if (statsSummary != null) refreshStatsScreen();
        refreshMarketPanel();
        refreshGaragePanel();
    }

    private void refreshMarketPanel() {
        marketOffersContainer.removeAll();
        if (game.getHour() >= 20) {
            JLabel closed = new JLabel(
                    "АВТОРЫНОК ЗАКРЫТ (ПОСЛЕ 20:00). Нажмите кнопку 'СЛЕД. ДЕНЬ' сверху.",
                    SwingConstants.CENTER);
            marketOffersContainer.add(closed);
        } else {
            for (MarketOffer offer : game.getMarketOffers()) {
                Car car = offer.getCar();
                JPanel offerCard = new JPanel(new BorderLayout(15, 0));
                offerCard.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(60, 60, 65), 1),
                        BorderFactory.createEmptyBorder(10, 10, 10, 10)));
                offerCard.setBackground(new Color(30, 30, 35));

                JLabel image = new JLabel();
                image.setPreferredSize(new Dimension(200, 125));
                image.setHorizontalAlignment(SwingConstants.CENTER);
                image.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));
                configureCarImage(image, car);
                offerCard.add(image, BorderLayout.WEST);

                String legalText = switch (car.getLegalStatus()) {
                    case NOT_CHECKED -> "<font color='#ffcc55'>НЕ ПРОВЕРЕНА</font>";
                    case CLEAR -> "<font color='#55dd77'>ЧИСТАЯ</font>";
                    case ARRESTED -> "<font color='#ff5555'>АРЕСТ ГИБДД!</font>";
                };
                String statsText;
                if (car.isDiagnosed()) {
                    statsText = "<b>Износ узлов:</b><br>" +
                            "∙ ДВС: " + conditionHtml(car.getEngine().getCondition()) + "<br>" +
                            "∙ КПП: " + conditionHtml(car.getGearbox().getCondition()) + "<br>" +
                            "∙ Кузов: " + conditionHtml(car.getBody().getCondition()) + "<br>" +
                            "Ценность: " + formatMoney(car.calculateCurrentValue()) + " ₽";
                } else {
                    statsText = "<font color='#ffcc55'>⚠ Технические данные скрыты</font>";
                }

                String infoText = "<html><div style='color:#eeeeee;'>" +
                        "Год выпуска: " + car.getYear() + " г.<br>" +
                        "Пробег: " + formatMoney(car.getMileage()) + " км<br>" +
                        "Юр. статус: " + legalText + "<br><br>" + statsText + "<br><br>" +
                        "<b>Цена лота: " + formatMoney(offer.getOfferPrice()) + " ₽</b>" +
                        "</div></html>";
                JLabel info = new JLabel(infoText);
                info.setFont(new Font("Courier New", Font.PLAIN, 13));
                info.setForeground(new Color(235, 235, 235));
                info.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

                JPanel actions = new JPanel(new GridLayout(3, 1, 4, 4));
                actions.setOpaque(false);
                PixelButton legal = new PixelButton("[ ГИБДД: 5 000 ₽ ]", Color.WHITE, Color.DARK_GRAY);
                PixelButton diagnosis = new PixelButton("[ ПОДБОР: 10 000 ₽ ]", Color.WHITE, Color.DARK_GRAY);
                PixelButton buy = new PixelButton("[ ВЫКУПИТЬ ]", Color.GREEN, new Color(25, 40, 25));

                legal.setEnabled(!car.isLegallyChecked());
                diagnosis.setEnabled(!car.isDiagnosed());
                buy.setEnabled(game.getGarage().size() < game.getGarageSlots()
                        && game.getBalance() >= offer.getAbsoluteMinPrice());

                legal.addActionListener(event -> {
                    if (game.checkCarLegality(offer)) {
                        updateUIElements();
                    } else {
                        showMarketOperationFailure("юридической проверки", 5000, 20);
                    }
                });
                diagnosis.addActionListener(event -> {
                    if (game.performInspection(offer)) {
                        updateUIElements();
                    } else {
                        showMarketOperationFailure("диагностики", 10000, 30);
                    }
                });
                buy.addActionListener(event -> handleMarketPurchase(offer));

                actions.add(legal);
                actions.add(diagnosis);
                actions.add(buy);
                offerCard.add(info, BorderLayout.CENTER);
                offerCard.add(actions, BorderLayout.EAST);
                marketOffersContainer.add(offerCard);
            }
        }
        marketOffersContainer.revalidate();
        marketOffersContainer.repaint();
    }

    private void handleMarketPurchase(MarketOffer offer) {
        String input = JOptionPane.showInputDialog(this,
                "Предложите свою цену продавцу (минимум " + formatMoney(offer.getAbsoluteMinPrice()) + " ₽):");
        if (input == null) return;

        final int playerOffer;
        try {
            playerOffer = Integer.parseInt(input.trim().replace(" ", ""));
        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(this, "Введите корректную цену целым числом.",
                    "Некорректная цена", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (playerOffer <= 0) {
            JOptionPane.showMessageDialog(this, "Цена должна быть больше нуля.",
                    "Некорректная цена", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int sellerResponse = offer.calculateBargainResponse(playerOffer);
        if (sellerResponse < 0) {
            JOptionPane.showMessageDialog(this,
                    "Предложение слишком низкое. Продавец отказался от сделки.",
                    "Торг не состоялся", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean confirmed = sellerResponse == playerOffer;
        if (!confirmed) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "Продавец предлагает оформить сделку за " + formatMoney(sellerResponse) + " ₽. Согласны?",
                    "Ответ продавца", JOptionPane.YES_NO_OPTION);
            confirmed = choice == JOptionPane.YES_OPTION;
        }
        if (!confirmed) return;

        if (game.buyCarWithPrice(offer, sellerResponse)) {
            updateUIElements();
        } else {
            JOptionPane.showMessageDialog(this, game.getCarPurchaseFailureReason(offer, sellerResponse),
                    "Покупка не выполнена", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showMarketOperationFailure(String operation, int cost, int minutes) {
        String reason;
        if (game.getBalance() < cost) {
            reason = "Не хватает денег: операция стоит " + formatMoney(cost) + " ₽.";
        } else if (!game.canSpendTime(0, minutes)) {
            reason = "Не хватает рабочего времени. На операцию требуется " + minutes + " мин.";
        } else {
            reason = "Операция " + operation + " недоступна для этого объявления.";
        }
        JOptionPane.showMessageDialog(this, reason, "Операция не выполнена", JOptionPane.WARNING_MESSAGE);
    }

    private void refreshGaragePanel() {
        long garageUpgradeCost = 150_000L * game.getGarageSlots();
        btnUpgradeGarage.setText("[ РАСШИРИТЬ ГАРАЖ (" + formatMoney(garageUpgradeCost) + " ₽) ]");
        garageCarsContainer.removeAll();

        List<Car> cars = game.getGarage();
        if (cars.isEmpty()) {
            JLabel empty = new JLabel("В гараже пусто. Выкупите первый автомобиль на авторынке!", SwingConstants.CENTER);
            empty.setFont(new Font("Courier New", Font.PLAIN, 13));
            empty.setForeground(Color.GRAY);
            garageCarsContainer.add(empty);
        } else {
            for (Car car : cars) {
                JPanel carCard = new JPanel(new BorderLayout(15, 0));
                carCard.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));
                carCard.setBackground(new Color(30, 30, 35));

                JLabel image = new JLabel();
                image.setPreferredSize(new Dimension(305, 205));
                image.setHorizontalAlignment(SwingConstants.CENTER);
                image.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));
                configureCarImage(image, car);
                carCard.add(image, BorderLayout.WEST);

                String legalAlert = switch (car.getActualLegalStatus()) {
                    case ARRESTED -> " <font color='#ff5555'>[АРЕСТ ГИБДД]</font>";
                    case CLEAR -> " <font color='#55dd77'>[ЮРИДИЧЕСКИ ЧИСТАЯ]</font>";
                    // Для гаража этот статус недостижим: фактическое состояние известно движку.
                    case NOT_CHECKED -> "";
                };
                Integer listingPrice = game.getActiveSales().get(car);
                String forSaleBadge = listingPrice != null
                        ? " <font color='#55ccff'>[НА МАРКЕТЕ: " + formatMoney(listingPrice) + " ₽]</font>" : "";

                String garageText = "<html><div style='color:#eeeeee;'>" +
                        "<b>" + car.getModel().toUpperCase(Locale.ROOT) + " (" + car.getYear() + " г.)</b>" +
                        legalAlert + forSaleBadge + "<br><br>" +
                        "Рыночная стоимость: " + formatMoney(car.calculateCurrentValue()) + " ₽<br><br>" +
                        "<b>Состояние узлов:</b><br>" +
                        "∙ ДВС: " + conditionHtml(car.getEngine().getCondition()) + "<br>" +
                        "∙ КПП: " + conditionHtml(car.getGearbox().getCondition()) + "<br>" +
                        "∙ Подвеска: " + conditionHtml(car.getSuspension().getCondition()) +
                        "</div></html>";
                JLabel info = new JLabel(garageText);
                info.setFont(new Font("Courier New", Font.PLAIN, 13));
                info.setForeground(new Color(235, 235, 235));
                info.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

                JPanel actions = new JPanel(new GridLayout(2, 1, 4, 4));
                actions.setOpaque(false);
                PixelButton workshop = new PixelButton("[ 🔧 Тех. обслуживание ]", Color.YELLOW, new Color(45, 45, 50));
                PixelButton sale = new PixelButton("[ 💰 ПРОДАТЬ АВТО ]", Color.WHITE, new Color(41, 128, 185));
                workshop.addActionListener(event -> {
                    CarDetailsDialog dialog = new CarDetailsDialog(this, game, car, this::updateUIElements);
                    dialog.setVisible(true);
                });

                if (car.isStolen()) {
                    sale.setText("[ СНЯТЬ АРЕСТ (35 000 ₽) ]");
                    sale.setBackground(new Color(192, 57, 43));
                    sale.setForeground(Color.WHITE);
                    sale.addActionListener(event -> {
                        if (game.solveLegalIssues(car)) {
                            JOptionPane.showMessageDialog(this, "Юридический арест ГИБДД аннулирован.");
                            updateUIElements();
                        } else {
                            String reason = game.getBalance() < 35000
                                    ? "Не хватает 35 000 ₽ для снятия ареста."
                                    : "Не хватает рабочего времени: операция занимает 1 час.";
                            JOptionPane.showMessageDialog(this, reason, "ГИБДД", JOptionPane.ERROR_MESSAGE);
                        }
                    });
                } else if (listingPrice != null) {
                    sale.setText("[ СНЯТЬ С ПРОДАЖИ ]");
                    sale.setBackground(new Color(211, 84, 0));
                    sale.setForeground(Color.WHITE);
                    sale.addActionListener(event -> {
                        if (game.removeFromSale(car)) {
                            JOptionPane.showMessageDialog(this, "Объявление удалено.");
                            updateUIElements();
                        }
                    });
                } else {
                    sale.addActionListener(event -> openCustomSaleDialog(car));
                }

                actions.add(workshop);
                actions.add(sale);
                carCard.add(info, BorderLayout.CENTER);
                carCard.add(actions, BorderLayout.EAST);
                garageCarsContainer.add(carCard);
            }
        }
        garageCarsContainer.revalidate();
        garageCarsContainer.repaint();
    }

    private String conditionHtml(int condition) {
        int value = Math.max(0, Math.min(100, condition));
        return "<font color='" + ConditionColorMapper.htmlColorFor(value) + "'><b>" + value + "%</b></font>";
    }

    private static String formatMoney(long amount) {
        return String.format(Locale.ROOT, "%,d", amount).replace(',', ' ');
    }

    // Ищет изображение в папке resources внутри classpath и подгоняет его под карточку.
    public static void configureCarImage(JLabel label, Car car) {
        String model = car.getModel().toLowerCase(Locale.ROOT).trim();
        String imgName = switch (model) {
            case "ваз-2107" -> "vaz2107";
            case "газ-3110" -> "gaz3110";
            case "заз chance" -> "zazchance";
            default -> model.replaceAll("[\\s_-]+", "");
        };
        String[] extensions = {".png", ".jpg", ".jpeg", ".gif"};
        java.net.URL imageUrl = null;
        String foundPath = null;

        for (String extension : extensions) {
            String path = "/resources/" + imgName + extension;
            imageUrl = MainFrame.class.getResource(path);
            if (imageUrl != null) {
                foundPath = path;
                break;
            }
        }

        if (imageUrl == null) {
            label.setText("<html><center><font color='#ffcc55'>Фото не найдено<br>"
                    + imgName + ".png</font></center></html>");
            label.setToolTipText("Ожидаемый путь: /resources/" + imgName + ".png");
            return;
        }

        ImageIcon original = new ImageIcon(imageUrl);
        Dimension preferred = label.getPreferredSize();
        Insets insets = label.getInsets();
        int availableWidth = Math.max(1, preferred.width - insets.left - insets.right);
        int availableHeight = Math.max(1, preferred.height - insets.top - insets.bottom);
        Dimension fitted = calculateFitImageSize(
                original.getIconWidth(), original.getIconHeight(), availableWidth, availableHeight);
        Image scaled = original.getImage().getScaledInstance(
                fitted.width, fitted.height, Image.SCALE_SMOOTH);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setVerticalAlignment(SwingConstants.CENTER);
        label.setIcon(new ImageIcon(scaled));
        label.setText("");
        label.setToolTipText(foundPath);
    }

    /** Масштабирует изображение с сохранением пропорций и без выхода за границы карточки. */
    static Dimension calculateFitImageSize(int sourceWidth, int sourceHeight,
                                           int targetWidth, int targetHeight) {
        if (sourceWidth <= 0 || sourceHeight <= 0 || targetWidth <= 0 || targetHeight <= 0) {
            throw new IllegalArgumentException("Размеры изображения и области должны быть положительными");
        }
        double scale = Math.min(1.0, Math.min(
                (double) targetWidth / sourceWidth,
                (double) targetHeight / sourceHeight));
        int width = Math.max(1, Math.min(targetWidth, (int) Math.round(sourceWidth * scale)));
        int height = Math.max(1, Math.min(targetHeight, (int) Math.round(sourceHeight * scale)));
        return new Dimension(width, height);
    }

    private void openCustomSaleDialog(Car car) {
        JDialog saleDialog = new JDialog(this, "РАЗМЕЩЕНИЕ ОБЪЯВЛЕНИЯ", true);
        saleDialog.setSize(440, 300);
        saleDialog.setLocationRelativeTo(this);
        saleDialog.setLayout(new BorderLayout());
        saleDialog.getContentPane().setBackground(new Color(20, 20, 22));
        JPanel content = new JPanel(new GridLayout(4, 1, 10, 10));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(20, 25, 20, 25));
        JLabel lblName = new JLabel("МАРКЕТПЛЕЙС: " + car.getModel().toUpperCase(Locale.ROOT), SwingConstants.CENTER);
        lblName.setFont(new Font("Courier New", Font.BOLD, 14));
        lblName.setForeground(Color.YELLOW);
        JLabel lblMarketVal = new JLabel("Текущая рыночная цена: " + car.calculateCurrentValue() + " ₽", SwingConstants.CENTER);
        lblMarketVal.setFont(new Font("Courier New", Font.BOLD, 13));
        lblMarketVal.setForeground(new Color(0, 255, 127));
        JLabel lblPrompt = new JLabel("Укажите цену для публикации (₽):", SwingConstants.LEFT);
        lblPrompt.setFont(new Font("Courier New", Font.PLAIN, 12));
        lblPrompt.setForeground(Color.LIGHT_GRAY);
        JTextField txtPrice = new JTextField(String.valueOf(car.calculateCurrentValue()));
        txtPrice.setFont(new Font("Courier New", Font.BOLD, 14));
        txtPrice.setBackground(new Color(30, 30, 35));
        txtPrice.setForeground(Color.WHITE);
        txtPrice.setCaretColor(Color.WHITE);
        content.add(lblName); content.add(lblMarketVal);
        content.add(lblPrompt); content.add(txtPrice);
        saleDialog.add(content, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        bottom.setOpaque(false);
        PixelButton btnConfirm = new PixelButton("[ ПУБЛИКАЦИЯ ]", Color.WHITE, new Color(34, 153, 84));
        PixelButton btnCancel = new PixelButton("[ ОТМЕНА ]", Color.WHITE, Color.DARK_GRAY);
        btnConfirm.addActionListener(evt -> {
            try {
                int targetPrice = Integer.parseInt(txtPrice.getText().trim().replace(" ", ""));
                if (targetPrice <= 0) throw new NumberFormatException();
                if (!game.putUpForSale(car, targetPrice)) {
                    JOptionPane.showMessageDialog(saleDialog,
                            "Не удалось разместить объявление. Проверьте цену, гараж и юридический статус автомобиля.",
                            "Публикация не выполнена", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                JOptionPane.showMessageDialog(saleDialog, "Объявление успешно опубликовано на маркетплейсе!");
                saleDialog.dispose();
                updateUIElements();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(saleDialog, "Неверный формат цены! Вводите целые числа.", "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        });
        btnCancel.addActionListener(evt -> saleDialog.dispose());
        bottom.add(btnConfirm); bottom.add(btnCancel);
        saleDialog.add(bottom, BorderLayout.SOUTH);
        saleDialog.setVisible(true);
    }
    private void openStandaloneClickerWindow() {
        JDialog clickerDialog = new JDialog(this, "КЛИКЕР", true);
        clickerDialog.setSize(420, 380);
        clickerDialog.setLocationRelativeTo(this);
        clickerDialog.setLayout(new BorderLayout());
        clickerDialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        clickerDialog.getContentPane().setBackground(new Color(20, 20, 22));
        JLabel lblTopInfo = new JLabel("КЛИКАЙТЕ ДЛЯ ЗАРАБОТКА СРЕДСТВ", SwingConstants.CENTER);
        lblTopInfo.setFont(new Font("Courier New", Font.BOLD, 12));
        lblTopInfo.setForeground(Color.YELLOW);
        lblTopInfo.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));
        clickerDialog.add(lblTopInfo, BorderLayout.NORTH);
        JButton btnClickArea = new JButton("[ ТАПНУТЬ ПО ДЕТАЛИ ] +1 ₽ за клик");
        btnClickArea.setFont(new Font("Courier New", Font.BOLD, 14));
        btnClickArea.setBackground(new Color(30, 30, 35));
        btnClickArea.setForeground(new Color(0, 255, 127));
        btnClickArea.setFocusPainted(false);
        btnClickArea.setBorder(BorderFactory.createLineBorder(new Color(0, 255, 127), 2));
        btnClickArea.setCursor(new Cursor(Cursor.HAND_CURSOR));
        clickerSaveTimer = new Timer(1500, e -> game.saveGame());
        clickerSaveTimer.setRepeats(false);
        btnClickArea.addActionListener(e -> {
            if (game.earn(1)) {
                clickerSaveTimer.restart();
                updateGameBarValues();
            }
        });
        clickerDialog.add(btnClickArea, BorderLayout.CENTER);
        PixelButton btnClose = new PixelButton("[ ВЕРНУТЬСЯ В МЕНЮ ]", Color.WHITE, Color.DARK_GRAY);
        btnClose.addActionListener(e -> {
            if (clickerSaveTimer != null) clickerSaveTimer.stop();
            game.saveGame();
            clickerDialog.dispose();
            updateUIElements();
        });
        clickerDialog.add(btnClose, BorderLayout.SOUTH);
        clickerDialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                if (clickerSaveTimer != null) clickerSaveTimer.stop();
                game.saveGame();
                updateUIElements();
            }
        });
        clickerDialog.setVisible(true);
    }
}
