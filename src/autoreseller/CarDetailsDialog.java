package autoreseller;

import javax.swing.*;
import java.awt.*;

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
        setLocationRelativeTo(owner);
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


    private void showActionFailure(int minutesNeeded) {
        if (!game.canSpendTime(0, minutesNeeded)) {
            JOptionPane.showMessageDialog(this,
                    "Рабочий день заканчивается в 20:00. На выполнение этой операции уже не хватает времени.\n" +
                    "Вернитесь завтра — деньги останутся на балансе.",
                    "Рабочий день завершён", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Не хватает денег для выполнения этой операции.",
                    "Недостаточно средств", JOptionPane.ERROR_MESSAGE);
        }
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
            if (comp.getCondition() < 40) bar.setForeground(Color.RED);
            else if (comp.getCondition() < 80) bar.setForeground(Color.ORANGE);
            else bar.setForeground(new Color(39, 174, 96));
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
                if (game.repairComponent(car, zoneName, false)) refreshWorkshopUI();
                else showActionFailure(45);
            });
            btnOrig.addActionListener(e -> {
                if (game.repairComponent(car, zoneName, true)) refreshWorkshopUI();
                else showActionFailure(45);
            });
            actions.add(btnCheap);
            actions.add(btnOrig);
        } else if (rowType == 2) {
            String actName = zoneName.equals("Кузов") ? "Полировка (8к ₽)" : "Химчистка (6к ₽)";
            JButton btnDetail = new JButton(actName.toUpperCase());
            styleWorkshopButton(btnDetail);
            if (comp.getCondition() >= 100) btnDetail.setEnabled(false);
            btnDetail.addActionListener(e -> {
                String type = zoneName.equals("Кузов") ? "Полировка" : "Химчистка";
                if (game.performDetailing(car, type)) refreshWorkshopUI();
                else showActionFailure(30);
            });
            actions.add(btnDetail);
        } else if (rowType == 3) {
            JButton btnHackOp = new JButton("СКРУТКА ПРОБЕГА");
            btnHackOp.setBackground(Color.DARK_GRAY);
            btnHackOp.setForeground(new Color(245, 190, 105));
            styleWorkshopButton(btnHackOp);

            if (game.getBalance() < 5000) {
                btnHackOp.setEnabled(false);
                btnHackOp.setText("НЕ ХВАТАЕТ ДЕНЕГ (< 5 000 ₽)");
            } else if (car.getMileage() <= 5000) {
                btnHackOp.setEnabled(false);
                btnHackOp.setText("МИНИМАЛЬНЫЙ ПРОБЕГ (5 000 км)");
            }

            btnHackOp.addActionListener(e -> {
                if (game.getBalance() < 5000 || car.getMileage() <= 5000) {
                    refreshWorkshopUI();
                    return;
                }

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
                        JOptionPane.showMessageDialog(hackDialog, "УСПЕХ! Пробег скручен.");
                    } else {
                        JOptionPane.showMessageDialog(hackDialog,
                                "СБОЙ! Пробег намотался на +30 000 км!\nСчет за тестер: -5 000 ₽",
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
