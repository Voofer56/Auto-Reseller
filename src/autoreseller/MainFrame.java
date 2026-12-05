package autoreseller;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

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

        setTitle("Auto Reseller");
        setSize(1100, 740);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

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
            if (!game.getGarage().contains(car)) return;
            BargainDialog dialogue = new BargainDialog(this, game, car, playerPrice, initialBuyerOffer, this::updateUIElements);
            dialogue.setVisible(true);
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

        PixelButton btnGoMarket = new PixelButton("[ 🛒 ОТКРЫТЬ АВТОРЫНОК ]", Color.WHITE, new Color(41, 128, 185));
        PixelButton btnGoGarage = new PixelButton("[ 🚘 МОЙ ГАРАЖ ]", new Color(0, 255, 127), new Color(30, 35, 30));
        PixelButton btnOpenAuction = new PixelButton("[ 🎰 ЗАКРЫТЫЙ АУКЦИОН БИТЫХ АВТО (5 000 ₽) ]", Color.WHITE, new Color(211, 84, 0));
        PixelButton btnGoClicker = new PixelButton("[ 🛠️ РАБОТА / КЛИКЕР ]", Color.YELLOW, new Color(40, 40, 35));
        PixelButton btnHistory = new PixelButton("[ 📋 ИСТОРИЯ СДЕЛОК ]", Color.WHITE, new Color(54, 76, 92));
        PixelButton btnStats = new PixelButton("[ 📊 СТАТИСТИКА ИГРОКА ]", Color.WHITE, new Color(65, 80, 60));
        PixelButton btnExit = new PixelButton("[ 🛑 ВЫЙТИ ИЗ ИГРЫ ]", Color.LIGHT_GRAY, new Color(50, 50, 55));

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
        btnExit.addActionListener(e -> System.exit(0));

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

        btnUpgradeGarage = new PixelButton("[ ➕ РАСШИРИТЬ ГАРАЖ ]", Color.WHITE, new Color(34, 153, 84));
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
                "Текущий баланс: " + String.format("%,d", game.getBalance()).replace(',', ' ') + " ₽<br>" +
                "Куплено автомобилей: " + game.getTotalPurchases() + "<br>" +
                "Продано автомобилей: " + game.getTotalSales() + "<br>" +
                "Расходы на покупку: " + String.format("%,d", game.getTotalSpent()).replace(',', ' ') + " ₽<br>" +
                "Выручка от продаж: " + String.format("%,d", game.getTotalEarned()).replace(',', ' ') + " ₽<br>" +
                "Разница выручки и закупок: " + String.format("%,d", game.getNetProfit()).replace(',', ' ') + " ₽<br>" +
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
        java.awt.Component[] marketComps = marketPanel.getComponents();
        JPanel offersContainer = null;
        for (java.awt.Component c : marketComps) {
            if (c instanceof JScrollPane) offersContainer = (JPanel) ((JScrollPane) c).getViewport().getView();
        }
        if (offersContainer == null) {
            offersContainer = new JPanel(new GridLayout(0, 1, 10, 10));
            offersContainer.setBackground(new Color(20, 20, 22));
            marketPanel.add(new JScrollPane(offersContainer), BorderLayout.CENTER);
        }
        offersContainer.removeAll();
        if (game.getHour() >= 20) {
            JLabel lblClosed = new JLabel("🛑 АВТОРЫНОК ЗАКРЫТ (ПОСЛЕ 20:00). Нажмите кнопку 'СЛЕД. ДЕНЬ' сверху.", SwingConstants.CENTER);
            offersContainer.add(lblClosed);
        } else {
            for (MarketOffer offer : game.getMarketOffers()) {
                Car car = offer.getCar();
                JPanel offerCard = new JPanel(new BorderLayout(15, 0));
                offerCard.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1), car.getModel() + " [" + car.getCarClass() + "]", 0, 0, new Font("Courier New", Font.BOLD, 12), Color.YELLOW));
                offerCard.setBackground(new Color(30, 30, 35));
                JLabel lblMarketImg = new JLabel();
                lblMarketImg.setPreferredSize(new Dimension(305, 205));
                lblMarketImg.setHorizontalAlignment(SwingConstants.CENTER);
                lblMarketImg.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));
                configureCarImage(lblMarketImg, car);
                offerCard.add(lblMarketImg, BorderLayout.WEST);
                String legalText = car.isLegallyChecked()
                        ? (car.isStolen() ? "<font color='#ff5555'>АРЕСТ ГИБДД!</font>" : "<font color='#55dd77'>ЧИСТАЯ</font>")
                        : "<font color='#ffcc55'>НЕ ПРОВЕРЕНА</font>";

                String statsText;
                if (car.isDiagnosed()) {
                    statsText = "<b>Износ узлов:</b><br>" +
                            "∙ ДВС: " + conditionHtml(car.getEngine().getCondition()) + "<br>" +
                            "∙ КПП: " + conditionHtml(car.getGearbox().getCondition()) + "<br>" +
                            "∙ Кузов: " + conditionHtml(car.getBody().getCondition()) + "<br>" +
                            "Ценность: " + car.calculateCurrentValue() + " ₽";
                } else {
                    statsText = "<font color='#ffcc55'>⚠ Технические данные скрыты</font>";
                }

                String infoText = "<html><div style='color:#eeeeee;'>" +
                        "Год выпуска: " + car.getYear() + " г.<br>" +
                        "Пробег: " + car.getMileage() + " км<br>" +
                        "Юр. статус: " + legalText + "<br><br>" +
                        statsText + "<br><br>" +
                        "<b>Цена лота: " + offer.getOfferPrice() + " ₽</b>" +
                        "</div></html>";

                JLabel lblInfo = new JLabel(infoText);
                lblInfo.setFont(new Font("Courier New", Font.PLAIN, 13));
                lblInfo.setForeground(new Color(235, 235, 235));
                lblInfo.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                JPanel actionBtnPanel = new JPanel(new GridLayout(3, 1, 4, 4));
                actionBtnPanel.setOpaque(false);
                PixelButton btnLegal = new PixelButton("[ ГИБДД: 5 000 ₽ ]", Color.WHITE, Color.DARK_GRAY);
                PixelButton btnDiag = new PixelButton("[ ПОДБОР: 10 000 ₽ ]", Color.WHITE, Color.DARK_GRAY);
                PixelButton btnBuy = new PixelButton("[ ВЫКУПИТЬ ]", Color.GREEN, new Color(25, 40, 25));
                if (car.isLegallyChecked()) btnLegal.setEnabled(false);
                if (car.isDiagnosed()) btnDiag.setEnabled(false);
                if (game.getBalance() < offer.getOfferPrice() || game.getGarage().size() >= game.getGarageSlots()) btnBuy.setEnabled(false);
                btnLegal.addActionListener(e -> { if (game.checkCarLegality(offer)) updateUIElements(); });
                btnDiag.addActionListener(e -> { if (game.performInspection(offer)) updateUIElements(); });
                btnBuy.addActionListener(e -> {
                    String input = JOptionPane.showInputDialog(this, "Предложите свою цену продавцу:");
                    if (input != null && !input.trim().isEmpty()) {
                        try {
                            int playerOffer = Integer.parseInt(input);
                            if (playerOffer <= 0) return;
                            int response = offer.respondToBargainOffer(playerOffer);
                            if (response == playerOffer) {
                                if (game.buyCarWithPrice(offer, response)) updateUIElements();
                            } else {
                                int deal = JOptionPane.showConfirmDialog(this, "Продавец согласен на: " + response + " ₽. Оформим?", "Торг", JOptionPane.YES_NO_OPTION);
                                if (deal == JOptionPane.YES_OPTION && game.buyCarWithPrice(offer, response)) updateUIElements();
                            }
                        } catch (NumberFormatException ex) {}
                    }
                });
                actionBtnPanel.add(btnLegal); actionBtnPanel.add(btnDiag); actionBtnPanel.add(btnBuy);
                offerCard.add(lblInfo, BorderLayout.CENTER);
                offerCard.add(actionBtnPanel, BorderLayout.EAST);
                marketOffersContainer.add(offerCard);
            }
        }

// 2. ОТРИСОВКА ЛЕНТЫ ГАРАЖА
        java.awt.Component[] garageComps = garagePanel.getComponents();
        JPanel carsContainer = null;
        for (java.awt.Component c : garageComps) {
            if (c instanceof JScrollPane) carsContainer = (JPanel) ((JScrollPane) c).getViewport().getView();
        }
        btnUpgradeGarage.setText("[ ➕ РАСШИРИТЬ ГАРАЖ (" + (150000 * game.getGarageSlots()) + " ₽) ]");
        garageCarsContainer.removeAll();
        if (game.getGarage().isEmpty()) {
            JLabel lblEmpty = new JLabel("В гараже пусто. Выкупите первый автомобиль на Авторынке!", SwingConstants.CENTER);
            lblEmpty.setFont(new Font("Courier New", Font.PLAIN, 13));
            lblEmpty.setForeground(Color.GRAY);
            garageCarsContainer.add(lblEmpty);
        } else {
            for (Car car : game.getGarage()) {
                JPanel carCard = new JPanel(new BorderLayout(15, 0));
                carCard.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));
                carCard.setBackground(new Color(30, 30, 35));
                JLabel lblGarageImg = new JLabel();
                lblGarageImg.setPreferredSize(new Dimension(305, 205));
                lblGarageImg.setHorizontalAlignment(SwingConstants.CENTER);
                lblGarageImg.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY, 1));
                configureCarImage(lblGarageImg, car);
                carCard.add(lblGarageImg, BorderLayout.WEST);
                String legalAlert = car.isStolen()
                        ? " <font color='#ff5555'>[АРЕСТ ГИБДД]</font>" : "";
                String forSaleBadge = game.getActiveSales().containsKey(car)
                        ? " <font color='#55ccff'>[НА МАРКЕТЕ: " + game.getActiveSales().get(car) + " ₽]</font>" : "";

                String garageText = "<html><div style='color:#eeeeee;'>" +
                        "<b>" + car.getModel().toUpperCase() + " (" + car.getYear() + " г.)</b>" +
                        legalAlert + forSaleBadge + "<br><br>" +
                        "Рыночная стоимость: " + car.calculateCurrentValue() + " ₽<br><br>" +
                        "<b>Состояние узлов:</b><br>" +
                        "∙ ДВС: " + conditionHtml(car.getEngine().getCondition()) + "<br>" +
                        "∙ КПП: " + conditionHtml(car.getGearbox().getCondition()) + "<br>" +
                        "∙ Подвеска: " + conditionHtml(car.getSuspension().getCondition()) +
                        "</div></html>";

                JLabel lblInfo = new JLabel(garageText);
                lblInfo.setFont(new Font("Courier New", Font.PLAIN, 13));
                lblInfo.setForeground(new Color(235, 235, 235));
                lblInfo.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
                JPanel garageBtnGroup = new JPanel(new GridLayout(2, 1, 4, 4));
                garageBtnGroup.setOpaque(false);
                PixelButton btnAction = new PixelButton("[ 🔧 Тех. обслуживание ]", Color.YELLOW, new Color(45, 45, 50));
                PixelButton btnDirectSell = new PixelButton("[ 💰 ПРОДАТЬ АВТО ]", Color.WHITE, new Color(41, 128, 185));
                if (car.isStolen()) {
                    btnDirectSell.setText("[ 🚨 СНЯТЬ АРЕСТ (35к) ]");
                    btnDirectSell.setBackground(new Color(192, 57, 43));
                    btnDirectSell.setForeground(Color.WHITE);
                    for (java.awt.event.ActionListener al : btnDirectSell.getActionListeners()) btnDirectSell.removeActionListener(al);
                    btnDirectSell.addActionListener(e -> {
                        if (game.solveLegalIssues(car)) {
                            JOptionPane.showMessageDialog(this, "Юридический арест ГИБДД аннулирован!");
                            updateUIElements();
                        } else {
                            JOptionPane.showMessageDialog(this, "Не хватает средств!", "ГИБДД", JOptionPane.ERROR_MESSAGE);
                        }
                    });
                } else if (game.getActiveSales().containsKey(car)) {
                    btnDirectSell.setText("[ ❌ СНЯТЬ С ПРОДАЖИ ]");
                    btnDirectSell.setBackground(new Color(211, 84, 0));
                    btnDirectSell.setForeground(Color.WHITE);
                    for (java.awt.event.ActionListener al : btnDirectSell.getActionListeners()) btnDirectSell.removeActionListener(al);
                    btnDirectSell.addActionListener(e -> {
                        game.getActiveSales().remove(car);
                        game.saveGame();
                        JOptionPane.showMessageDialog(this, "Объявление удалено.");
                        updateUIElements();
                    });
                } else {
                    for (java.awt.event.ActionListener al : btnDirectSell.getActionListeners()) btnDirectSell.removeActionListener(al);
                    btnDirectSell.addActionListener(e -> openCustomSaleDialog(car));
                }
                btnAction.addActionListener(e -> {
                    CarDetailsDialog dialog = new CarDetailsDialog(this, game, car, this::updateUIElements);
                    dialog.setVisible(true);
                });
                garageBtnGroup.add(btnAction);
                garageBtnGroup.add(btnDirectSell);
                carCard.add(lblInfo, BorderLayout.CENTER);
                carCard.add(garageBtnGroup, BorderLayout.EAST);
                garageCarsContainer.add(carCard);
            }
        }
        marketOffersContainer.revalidate(); marketOffersContainer.repaint();
        garageCarsContainer.revalidate(); garageCarsContainer.repaint();
    }
    // Возвращает HTML-фрагмент с процентом и цветом по состоянию детали.
    // 70–100% — зелёный, 40–69% — жёлтый, 0–39% — красный.
    private String conditionHtml(int condition) {
        int value = Math.max(0, Math.min(100, condition));
        String color;
        if (value >= 70) {
            color = "#55dd77";
        } else if (value >= 40) {
            color = "#ffcc55";
        } else {
            color = "#ff5555";
        }
        return "<font color='" + color + "'><b>" + value + "%</b></font>";
    }

    // Ищет изображение в папке resources внутри classpath и подгоняет его под карточку.
    public static void configureCarImage(JLabel label, Car car) {
        String imgName = car.getModel().toLowerCase().trim()
                .replaceAll("[\\s_-]+", "");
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
        Image scaled = original.getImage().getScaledInstance(305, 205, Image.SCALE_SMOOTH);
        label.setIcon(new ImageIcon(scaled));
        label.setText("");
        label.setToolTipText(foundPath);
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
        JLabel lblName = new JLabel("МАРКЕТПЛЕЙС: " + car.getModel().toUpperCase(), SwingConstants.CENTER);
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
                int targetPrice = Integer.parseInt(txtPrice.getText().trim());
                if (targetPrice <= 0) throw new NumberFormatException();
                game.putUpForSale(car, targetPrice);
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
        btnClickArea.addActionListener(e -> {
            game.penalizePlayer(-1);
            updateGameBarValues();
        });
        clickerDialog.add(btnClickArea, BorderLayout.CENTER);
        PixelButton btnClose = new PixelButton("[ ВЕРНУТЬСЯ В МЕНЮ ]", Color.WHITE, Color.DARK_GRAY);
        btnClose.addActionListener(e -> clickerDialog.dispose());
        clickerDialog.add(btnClose, BorderLayout.SOUTH);
        clickerDialog.setVisible(true);
    }
}
