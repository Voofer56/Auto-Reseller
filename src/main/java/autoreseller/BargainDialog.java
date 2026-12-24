package autoreseller;

import javax.swing.*;
import java.awt.*;

public class BargainDialog extends JDialog {
    private final GameEngine game;
    private final Car car;
    private final Runnable onCompleteCallback;

    private JLabel lblStatus;
    private JLabel lblOffer;
    private int buyerPrice;
    private final int playerPrice;
    private int currentRound = 0;

    public BargainDialog(JFrame owner, GameEngine game, Car car, int playerPrice,
                         int initialBuyerOffer, Runnable onCompleteCallback) {
        super(owner, "Входящий звонок по объявлению", true);
        this.game = game;
        this.car = car;
        this.playerPrice = playerPrice;
        this.buyerPrice = initialBuyerOffer;
        this.onCompleteCallback = onCompleteCallback;

        setSize(500, 350);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(20, 20, 22));

        JPanel topPanel = new JPanel(new GridLayout(2, 1));
        topPanel.setBackground(new Color(15, 15, 18));
        topPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JLabel lblTitle = StringFormatHelper.buildLabel(
                "ЗВОНОК ПО АВТОМОБИЛЮ: " + car.getModel().toUpperCase(java.util.Locale.ROOT), Color.YELLOW);
        lblTitle.setFont(new Font("Courier New", Font.BOLD, 14));
        lblStatus = StringFormatHelper.buildLabel("Статус: ожидание вашего решения...", Color.LIGHT_GRAY);
        topPanel.add(lblTitle);
        topPanel.add(lblStatus);
        add(topPanel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new GridLayout(3, 1));
        centerPanel.setOpaque(false);
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        JLabel lblPlayer = StringFormatHelper.buildLabel("Ваша цена на доске: " + playerPrice + " ₽", Color.WHITE);
        lblOffer = StringFormatHelper.buildLabel("Предложение клиента: " + buyerPrice + " ₽", new Color(0, 255, 127));
        lblOffer.setFont(new Font("Courier New", Font.BOLD, 18));
        centerPanel.add(lblPlayer);
        centerPanel.add(lblOffer);
        add(centerPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        bottomPanel.setOpaque(false);
        MainFrame.PixelButton btnAccept = new MainFrame.PixelButton("[ ПРОДАТЬ ]", Color.WHITE, new Color(34, 153, 84));
        MainFrame.PixelButton btnBargain = new MainFrame.PixelButton("[ ТОРГОВАТЬСЯ ]", Color.WHITE, new Color(211, 84, 0));
        MainFrame.PixelButton btnDecline = new MainFrame.PixelButton("[ СБРОСИТЬ ]", Color.WHITE, new Color(130, 30, 30));

        btnAccept.addActionListener(event -> {
            if (game.completeSale(car, buyerPrice)) {
                JOptionPane.showMessageDialog(this, "Успешно продано!", "Сделка", JOptionPane.INFORMATION_MESSAGE);
                onCompleteCallback.run();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Продажа не выполнена: объявление уже снято или автомобиль недоступен.",
                        "Сделка", JOptionPane.ERROR_MESSAGE);
            }
            dispose();
        });

        btnBargain.addActionListener(event -> {
            currentRound++;
            int counterOffer = (int) (((long) playerPrice + buyerPrice) / 2L);
            if (Math.random() > 0.45) {
                buyerPrice = counterOffer;
                lblOffer.setText("Предложение клиента: " + buyerPrice + " ₽");
                lblStatus.setText("Статус: клиент согласился поднять планку цены!");
                lblStatus.setForeground(Color.GREEN);
            } else {
                lblStatus.setText("Статус: клиент стоит на своём и злится!");
                lblStatus.setForeground(Color.RED);
                if (Math.random() < 0.35 || currentRound >= 3) {
                    JOptionPane.showMessageDialog(this, "Покупатель потерял интерес и повесил трубку.");
                    dispose();
                }
            }
        });

        btnDecline.addActionListener(event -> dispose());
        bottomPanel.add(btnAccept);
        bottomPanel.add(btnBargain);
        bottomPanel.add(btnDecline);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private static final class StringFormatHelper {
        private static JLabel buildLabel(String text, Color color) {
            JLabel label = new JLabel(text, SwingConstants.CENTER);
            label.setFont(new Font("Courier New", Font.BOLD, 13));
            label.setForeground(color);
            return label;
        }
    }
}
