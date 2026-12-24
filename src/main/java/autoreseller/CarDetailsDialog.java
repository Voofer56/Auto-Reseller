package autoreseller;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Locale;

public class CarDetailsDialog extends JDialog {
    private final GameEngine game;
    private final Car car;
    private final Runnable onCloseCallback;
    private final JFrame parentFrame;

    private JLabel lblTitle, lblValue, lblImage;
    private JPanel tablePanel;

    public CarDetailsDialog(JFrame owner, GameEngine game, Car car, Runnable onCloseCallback) {
        super(owner, "Мастерская ТО: " + car.getModel(), true);
        this.game = game;
        this.car = car;
        this.onCloseCallback = onCloseCallback;
        this.parentFrame = owner;

        setSize(950, 520);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(owner);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                if (onCloseCallback != null) onCloseCallback.run();
            }
        });
        setLayout(new BorderLayout(15, 15));
        getContentPane().setBackground(new Color(22, 29, 33));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(new Color(30, 43, 43));
        topPanel.setBorder(BorderFactory.createEmptyBorder(12, 15, 12, 15));

        lblTitle = new JLabel(car.getModel() + " [" + car.getYear() + " г.в. | " + car.getMileage() + " км]");
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));

        lblValue = new JLabel("Текущая ценность: " + car.calculateCurrentValue() + " ₽");
        lblValue.setForeground(new Color(132, 220, 157));
        lblValue.setFont(new Font("Segoe UI", Font.BOLD, 16));

        topPanel.add(lblTitle, BorderLayout.WEST);
        topPanel.add(lblValue, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        leftPanel.setOpaque(false);

        lblImage = new JLabel();
        lblImage.setPreferredSize(new Dimension(310, 210));
        lblImage.setHorizontalAlignment(SwingConstants.CENTER);
        lblImage.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(90, 130, 108)), "ВИД СПЕРЕДИ", 0, 0,
                new Font("Monospaced", Font.BOLD, 11), new Color(155, 205, 170)));
        MainFrame.configureCarImage(lblImage, car);
        leftPanel.add(lblImage, BorderLayout.CENTER);
        add(leftPanel, BorderLayout.WEST);

        tablePanel = new JPanel();
        tablePanel.setLayout(new BoxLayout(tablePanel, BoxLayout.Y_AXIS));
        tablePanel.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 15));
        tablePanel.setOpaque(false);
        add(tablePanel, BorderLayout.CENTER);

        refreshWorkshopUI();
    }

    private void refreshWorkshopUI() {
        tablePanel.removeAll();
        addComponentRow("ДВС", car.getEngine(), 1);
        addComponentRow("КПП", car.getGearbox(), 1);
        addComponentRow("Подвеска", car.getSuspension(), 1);
        addComponentRow("Кузов", car.getBody(), 2);
        addComponentRow("Салон", car.getInterior(), 2);
        addComponentRow("Одометр", null, 3);

        lblTitle.setText(car.getModel() + " [" + car.getYear() + " г.в. | " + car.getMileage() + " км]");
        lblValue.setText("Текущая ценность: " + car.calculateCurrentValue() + " ₽");
        tablePanel.revalidate();
        tablePanel.repaint();
        if (parentFrame instanceof MainFrame) {
            ((MainFrame) parentFrame).updateUIElements();
        }
    }


    private void showActionFailure(GameEngine.ActionResult result, int minutesNeeded) {
        String message;
        String title = "Операция не выполнена";
        int messageType = JOptionPane.WARNING_MESSAGE;
        switch (result) {
            case NOT_ENOUGH_TIME -> {
                message = "Рабочий день заканчивается в 20:00. На операцию требуется "
                        + minutesNeeded + " мин. Вернитесь завтра — деньги не списаны.";
                title = "Рабочий день завершён";
                messageType = JOptionPane.INFORMATION_MESSAGE;
            }
            case INSUFFICIENT_FUNDS -> {
                message = "Не хватает денег для выполнения этой операции. Деньги не списаны.";
                title = "Недостаточно средств";
                messageType = JOptionPane.ERROR_MESSAGE;
            }
            case ALREADY_REPAIRED, ALREADY_COMPLETED -> message = "Эта деталь уже восстановлена или операция выполнена.";
            case ANALOG_NOT_AVAILABLE -> message = "Аналоговая деталь доступна только при износе ниже 75%.";
            case NOT_IN_GARAGE -> message = "Автомобиль больше не находится в вашем гараже.";
            case CAR_IS_FOR_SALE -> message = "Сначала снимите автомобиль с продажи.";
            default -> message = "Операция недоступна для выбранного автомобиля.";
        }
        JOptionPane.showMessageDialog(this, message, title, messageType);
    }

    private void styleWorkshopButton(JButton button) {
        button.setFont(new Font("Monospaced", Font.BOLD, 11));
        button.setBackground(new Color(43, 57, 58));
        button.setForeground(new Color(220, 235, 225));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(88, 126, 105), 1),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)));
    }

    private void addComponentRow(String zoneName, CarComponent comp, int rowType) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setMaximumSize(new Dimension(650, 50));
        row.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(75, 103, 91)), zoneName, 0, 0,
                new Font("Monospaced", Font.BOLD, 11), new Color(190, 215, 198)));
        row.setBackground(new Color(31, 40, 43));

        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(comp != null ? comp.getCondition() : 100);
        bar.setStringPainted(true);
        bar.setPreferredSize(new Dimension(140, 20));

        if (comp != null) {
            bar.setForeground(ConditionColorMapper.colorFor(comp.getCondition()));
        } else {
            bar.setForeground(new Color(41, 128, 185));
            bar.setString(car.getMileage() + " км");
        }

        JPanel leftRowPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        leftRowPanel.setOpaque(false);
        leftRowPanel.add(bar);
        row.add(leftRowPanel, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        actions.setOpaque(false);

        if (rowType == 1) {
            int costCheap = car.calculateRepairCost(zoneName, false);
            int costOrig = car.calculateRepairCost(zoneName, true);
            JButton btnCheap = new JButton("АНАЛОГ (" + costCheap + " ₽)");
            JButton btnOrig = new JButton("ОРИГИНАЛ (" + costOrig + " ₽)");
            styleWorkshopButton(btnCheap);
            styleWorkshopButton(btnOrig);

            if (comp.getCondition() >= 75) btnCheap.setEnabled(false);
            if (comp.getCondition() >= 100) {
                btnCheap.setEnabled(false);
                btnOrig.setEnabled(false);
            }

            btnCheap.addActionListener(e -> {
                GameEngine.ActionResult result = game.repairComponentResult(car, zoneName, false);
                if (result == GameEngine.ActionResult.SUCCESS) refreshWorkshopUI();
                else showActionFailure(result, 45);
            });
            btnOrig.addActionListener(e -> {
                GameEngine.ActionResult result = game.repairComponentResult(car, zoneName, true);
                if (result == GameEngine.ActionResult.SUCCESS) refreshWorkshopUI();
                else showActionFailure(result, 45);
            });
            actions.add(btnCheap);
            actions.add(btnOrig);
        } else if (rowType == 2) {
            String actName = zoneName.equals("Кузов") ? "Полировка (8к ₽)" : "Химчистка (6к ₽)";
            JButton btnDetail = new JButton(actName.toUpperCase(Locale.ROOT));
            styleWorkshopButton(btnDetail);
            if (comp.getCondition() >= 100) btnDetail.setEnabled(false);
            btnDetail.addActionListener(e -> {
                String type = zoneName.equals("Кузов") ? "Полировка" : "Химчистка";
                GameEngine.ActionResult result = game.performDetailingResult(car, type);
                if (result == GameEngine.ActionResult.SUCCESS) refreshWorkshopUI();
                else showActionFailure(result, 30);
            });
            actions.add(btnDetail);
        } else if (rowType == 3) {
            JButton btnHackOp = new JButton("СКРУТКА ПРОБЕГА");
            btnHackOp.setBackground(Color.DARK_GRAY);
            btnHackOp.setForeground(new Color(245, 190, 105));
            styleWorkshopButton(btnHackOp);

            if (game.getActiveSales().containsKey(car)) {
                btnHackOp.setEnabled(false);
                btnHackOp.setText("СНИМИТЕ АВТО С ПРОДАЖИ");
            } else if (game.getBalance() < 5000) {
                btnHackOp.setEnabled(false);
                btnHackOp.setText("НЕ ХВАТАЕТ ДЕНЕГ (< 5 000 ₽)");
            } else if (car.getMileage() <= 5000) {
                btnHackOp.setEnabled(false);
                btnHackOp.setText("МИНИМАЛЬНЫЙ ПРОБЕГ (5 000 км)");
            }

            btnHackOp.addActionListener(e -> {
                if (game.getActiveSales().containsKey(car)) {
                    JOptionPane.showMessageDialog(this, "Сначала снимите автомобиль с продажи.",
                            "Корректировка пробега", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                if (game.getBalance() < 5000 || car.getMileage() <= 5000) {
                    refreshWorkshopUI();
                    return;
                }
                int confirm = JOptionPane.showConfirmDialog(this,
                        "Операция стоит 5 000 ₽ независимо от результата.\n" +
                                "При успехе пробег уменьшится на 50 000 км, при провале увеличится на 30 000 км.\n" +
                                "Продолжить?",
                        "Корректировка пробега", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (confirm != JOptionPane.YES_OPTION) return;

                JDialog hackDialog = new JDialog(this, "Корректировка пробега", true);
                hackDialog.setSize(400, 250);
                hackDialog.setLocationRelativeTo(this);
                hackDialog.setLayout(new BorderLayout(10, 10));

                HackingGamePanel hackingPanel = new HackingGamePanel();
                JButton btnLock = new JButton("⚡ ПОПРОБОВАТЬ!");
                btnLock.setFont(new Font("Courier New", Font.BOLD, 12));

                btnLock.addActionListener(evt -> {
                    btnLock.setEnabled(false);
                    boolean win = hackingPanel.triggerLockClick();

                    if (!game.resolveMileageClock(car, win)) {
                        JOptionPane.showMessageDialog(hackDialog,
                                "Операция отменена: баланс должен быть не меньше 5 000 ₽, " +
                                        "а пробег — больше 5 000 км.",
                                "Ограничение", JOptionPane.WARNING_MESSAGE);
                    } else if (win) {
                        JOptionPane.showMessageDialog(hackDialog,
                                "УСПЕХ! Пробег уменьшен на 50 000 км.\nОплата тестера: 5 000 ₽.");
                    } else {
                        JOptionPane.showMessageDialog(hackDialog,
                                "СБОЙ! Пробег увеличился на 30 000 км.\nОплата тестера: 5 000 ₽.",
                                "Провал", JOptionPane.ERROR_MESSAGE);
                    }

                    hackingPanel.stopGame();
                    hackDialog.dispose();
                    refreshWorkshopUI();
                });

                hackDialog.addWindowListener(new java.awt.event.WindowAdapter() {
                    @Override
                    public void windowClosed(java.awt.event.WindowEvent e) {
                        hackingPanel.stopGame();
                    }
                    @Override
                    public void windowClosing(java.awt.event.WindowEvent e) {
                        hackingPanel.stopGame();
                    }
                });

                hackDialog.add(hackingPanel, BorderLayout.CENTER);
                hackDialog.add(btnLock, BorderLayout.SOUTH);
                hackDialog.setVisible(true);
            });
            actions.add(btnHackOp);
        }

        row.add(actions, BorderLayout.EAST);
        tablePanel.add(row);
        tablePanel.add(Box.createVerticalStrut(5));
    }
}
