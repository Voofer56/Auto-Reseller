package autoreseller;

import java.io.*;
import java.util.*;

public class GameEngine {
    private int balance;
    private int day;
    private int hour;
    private int minute;
    private int reputation;
    private int garageSlots;

    private List<MarketOffer> marketOffers;
    private List<Car> garage;
    private Map<Car, Integer> activeSales;

    private final Random random;
    private transient BuyerCallListener buyerCallListener; // Покупатель
    private transient FraudDetectionListener fraudDetectionListener; // Обнаружение скрутки
    private int callCooldownTimer = 0;
    private boolean gameCompleted = false;
    private List<String> transactionHistory = new ArrayList<>();
    private Map<Car, Integer> purchasePrices = new HashMap<>();
    private int totalPurchases = 0;
    private int totalSales = 0;
    private long totalSpent = 0;
    private long totalEarned = 0;
    private transient boolean welcomePending = false;

    private static final String SAVE_FILE = "reseller_save.dat";

    public interface BuyerCallListener {
        void onBuyerCall(Car car, int playerPrice, int buyerOffer);
    }

    public interface FraudDetectionListener {
        void onFraudDetected(Car car, int fine, int reputationLoss);
    }

    public GameEngine() {
        this.random = new Random();
        this.marketOffers = new ArrayList<>();
        this.garage = new ArrayList<>();
        this.activeSales = new HashMap<>();

        if (!loadGame()) {
            resetToDefaultSettings();
        }
    }

    public void resetToDefaultSettings() {
        this.balance = 100000;
        this.day = 1;
        this.hour = 9;
        this.minute = 0;
        this.reputation = 50;
        this.garageSlots = 1;
        this.gameCompleted = false;
        this.transactionHistory = new ArrayList<>();
        this.purchasePrices = new HashMap<>();
        this.totalPurchases = 0;
        this.totalSales = 0;
        this.totalSpent = 0;
        this.totalEarned = 0;
        this.welcomePending = true;
        this.garage.clear();
        this.activeSales.clear();
        generateMarket();
        saveGame();
    }

    public void setBuyerCallListener(BuyerCallListener listener) {
        this.buyerCallListener = listener;
    }

    public void setFraudDetectionListener(FraudDetectionListener listener) {
        this.fraudDetectionListener = listener;
    }

    public int getBalance() {
        return balance;
    }

    public List<String> getTransactionHistory() { return Collections.unmodifiableList(transactionHistory); }
    public int getTotalPurchases() { return totalPurchases; }
    public int getTotalSales() { return totalSales; }
    public long getTotalSpent() { return totalSpent; }
    public long getTotalEarned() { return totalEarned; }
    public long getNetProfit() { return totalEarned - totalSpent; }

    public boolean isGameCompleted() {
        return gameCompleted;
    }

    public void markGameCompleted() {
        if (!gameCompleted && balance >= 10_000_000) {
            gameCompleted = true;
            saveGame();
        }
    }

    public boolean consumeWelcomePending() {
        boolean result = welcomePending;
        welcomePending = false;
        return result;
    }

    /**
     * Завершает попытку корректировки пробега.
     * Проверки выполняются здесь, а не только в интерфейсе.
     */
    public boolean resolveMileageClock(Car car, boolean success) {
        if (car == null || !garage.contains(car)) return false;
        if (balance < 5000 || car.getMileage() <= 5000) return false;

        if (success) {
            car.clockMileage(50000);
        } else {
            car.clockMileage(-30000);
            balance = Math.max(0, balance - 5000);
        }
        saveGame();
        return true;
    }

    public int getDay() {
        return day;
    }

    public int getHour() {
        return hour;
    }

    public int getMinute() {
        return minute;
    }

    public int getReputation() {
        return reputation;
    }

    public int getGarageSlots() {
        return garageSlots;
    }

    public List<Car> getGarage() {
        return garage;
    }

    public List<MarketOffer> getMarketOffers() {
        return marketOffers;
    }

    public Map<Car, Integer> getActiveSales() {
        return activeSales;
    }

    public boolean upgradeGarage() {
        int cost = 150000 * garageSlots;
        if (balance >= cost) {
            balance -= cost;
            garageSlots++;
            saveGame();
            return true;
        }
        return false;
    }

    public void tickTime() {
        if (hour >= 20) return;
        minute += 1;
        if (minute >= 60) {
            minute = 0;
            hour++;
        }

        callCooldownTimer++;
        if (callCooldownTimer >= 20) {
            callCooldownTimer = 0;
            if (!activeSales.isEmpty() && buyerCallListener != null) {
                checkForIncomingBuyers();
            }
        }
    }

    private void checkForIncomingBuyers() {
        if (random.nextDouble() < 0.4) {
            List<Car> carsForSale = new ArrayList<>(activeSales.keySet());
            Car randomCar = carsForSale.get(random.nextInt(carsForSale.size()));
            int playerPrice = activeSales.get(randomCar);

            if (randomCar.isMileageClocked() && random.nextDouble() < 0.35) {
                // Покупатель обнаружил скрутку. Объявление остаётся активным,
                // но игрок получает штраф и теряет репутацию.
                int reputationLoss = Math.min(15, reputation);
                reputation = Math.max(0, reputation - reputationLoss);
                // Не списываем последние деньги: штраф ограничен суммой,
                // которую можно заплатить, сохранив хотя бы 1 ₽.
                int fine = balance > 1 ? Math.min(25000, balance - 1) : 0;
                balance -= fine;
                addHistory("ШТРАФ ЗА СКРУТКУ", randomCar.getModel() + " — покупатель обнаружил изменённый пробег", -fine);
                saveGame();
                if (fraudDetectionListener != null) {
                    fraudDetectionListener.onFraudDetected(randomCar, fine, reputationLoss);
                }
                return;
            }

            int buyerOffer = generateBuyerOffer(randomCar, playerPrice);
            buyerCallListener.onBuyerCall(randomCar, playerPrice, buyerOffer);
        }
    }

    public int generateBuyerOffer(Car car, int playerPrice) {
        double baselineOffer = car.calculateCurrentValue();
        int randomDev = random.nextInt(30000) - 15000;
        int finalOffer = (int) (baselineOffer + randomDev);
        return Math.min(playerPrice, Math.max((int) (car.calculateCurrentValue() * 0.5), finalOffer));
    }

    public boolean canSpendTime(int hoursNeeded, int minutesNeeded) {
        int totalMinutes = hour * 60 + minute + hoursNeeded * 60 + minutesNeeded;
        return totalMinutes <= 20 * 60;
    }

    public boolean isWorkdayOver() {
        return hour >= 20;
    }

    public boolean spendTime(int hoursNeeded, int minutesNeeded) {
        if (!canSpendTime(hoursNeeded, minutesNeeded)) return false;
        int totalMinutes = hour * 60 + minute + hoursNeeded * 60 + minutesNeeded;
        hour = totalMinutes / 60;
        minute = totalMinutes % 60;
        return true;
    }

    // ПОЛНОСТЬЮ ЗАМЕНИТЕ МЕТОД nextDay() В GameEngine.java:
    public String nextDayWithEvent() {
        this.day++;
        this.hour = 9;
        this.minute = 0;
        generateMarket();

        double eventChance = random.nextDouble();
        String eventMessage = "☀️ Наступило новое утро. На рынке обновились объявления.";

        if (eventChance < 0.20) { // 20% шанс на форс-мажор
            int penalty = 8000 + random.nextInt(12000);
            this.balance = Math.max(0, this.balance - penalty);
            eventMessage = "🚨 Ночные форс-мажоры: Воры залезли в ваш гараж и разбили стекло на одной из машин. На ремонт и уборку ушло " + penalty + " ₽.";
        } else if (eventChance >= 0.20 && eventChance < 0.35) {
            this.reputation = Math.min(100, this.reputation + 5);
            eventMessage = "📈 Местные слухи: О вас хорошо отозвались на автомобильном форуме. Рейтинг увеличился на 5%.";
        } else if (eventChance >= 0.35 && eventChance < 0.45) {
            int tax = 4000;
            this.balance = Math.max(0, this.balance - tax);
            eventMessage = "💸 Налоги: Списана пошлина за размещение коммерческих объявлений в размере " + tax + " ₽.";
        }

        saveGame();
        return eventMessage;
    }


    public void generateMarket() {
        marketOffers.clear();
        Object[][] budgetGroup = {
                {"ВАЗ-2107", 120000, 0.7}, {"ГАЗ-3110", 150000, 0.8},
                {"Lada Oka", 80000, 0.5}, {"Daewoo Matiz", 190000, 0.6}, {"ЗАЗ Chance", 160000, 0.7}
        };
        Object[][] middleGroup = {
                {"Lada Priora", 320000, 1.0}, {"Renault Logan", 380000, 0.9},
                {"Ford Focus II", 550000, 1.3}, {"Kia Rio II", 580000, 1.2}
        };
        Object[][] premiumGroup = {
                {"Toyota Camry 40", 1100000, 1.8}, {"BMW E39", 950000, 2.4},
                {"Mercedes W211", 1050000, 2.3}, {"Audi A6 C6", 1150000, 2.2}, {"Lexus RX300", 1300000, 2.0}
        };

        for (int i = 0; i < 4; i++) {
            Object[][] currentGroup = budgetGroup;
            String currentClassName = "Бюджет";

            double selector = random.nextDouble();
            if (balance > 500000 || selector > 0.7) {
                currentGroup = premiumGroup;
                currentClassName = "Премиум";
            } else if (balance > 200000 || selector > 0.3) {
                currentGroup = middleGroup;
                currentClassName = "Средний";
            }

            Object[] template = currentGroup[random.nextInt(currentGroup.length)];
            String model = (String) template[0];
            int baseIdeal = (Integer) template[1];
            double premFactor = (Double) template[2];

            int year = 2002 + random.nextInt(20);
            int mileage = 40000 + random.nextInt(250000);
            int conditionSeed = 15 + random.nextInt(75);

            Car car = new Car(model, currentClassName, year, mileage, baseIdeal, premFactor, conditionSeed);

            if (!currentClassName.equals("Бюджет") && random.nextDouble() < 0.20) {
                car.setStolen(true); // 20% шанс юридических проблем
            }

            double greed = 1.01 + (random.nextDouble() * 0.10);
            int initialPrice = (int) (car.calculateCurrentValue() * greed);
            double absoluteGreedLimit = 0.84 + (random.nextDouble() * 0.08);

            marketOffers.add(new MarketOffer(car, initialPrice, "Частник", "Продаю свой автомобиль.", absoluteGreedLimit));
        }
    }

    public boolean checkCarLegality(MarketOffer offer) {
        if (balance >= 5000 && spendTime(0, 20)) {
            balance -= 5000;
            offer.getCar().setLegallyChecked(true);
            saveGame();
            return true;
        }
        return false;
    }

    public boolean performInspection(MarketOffer offer) {
        if (balance >= 10000 && spendTime(0, 30)) {
            balance -= 10000;
            offer.getCar().setDiagnosed(true);
            saveGame();
            return true;
        }
        return false;
    }

    // Снятие ареста ГИБДД в гараже (Взятка/Штраф за 35 000 ₽)
    public boolean solveLegalIssues(Car car) {
        if (balance >= 35000 && spendTime(1, 0)) {
            balance -= 35000;
            car.clearLegalStatus();
            saveGame();
            return true;
        }
        return false;
    }

    public boolean buyCarWithPrice(MarketOffer offer, int finalPrice) {
        if (garage.size() >= garageSlots) return false;
        // Защитная проверка: существует ли еще предложение на рынке
        if (!marketOffers.contains(offer)) return false;

        if (balance >= finalPrice && spendTime(0, 30)) {
            balance -= finalPrice;
            garage.add(offer.getCar());
            purchasePrices.put(offer.getCar(), finalPrice);
            totalPurchases++;
            totalSpent += finalPrice;
            addHistory("ПОКУПКА", offer.getCar().getModel(), finalPrice);
            marketOffers.remove(offer);
            saveGame();
            return true;
        }
        return false;
    }

    public boolean repairComponent(Car car, String componentName, boolean useOriginal) {
        int cost = car.calculateRepairCost(componentName, useOriginal);

        CarComponent comp = null;
        if (componentName.equals("ДВС")) comp = car.getEngine();
        else if (componentName.equals("КПП")) comp = car.getGearbox();
        else if (componentName.equals("Подвеска")) comp = car.getSuspension();

        if (comp == null || comp.getCondition() >= 100) return false;
        if (!useOriginal && comp.getCondition() >= 75) return false;

        if (balance >= cost && spendTime(0, 45)) {
            balance -= cost;
            comp.setCondition(useOriginal ? 100 : 75);
            saveGame();
            return true;
        }
        return false;
    }

    public boolean performDetailing(Car car, String type) {
        int cost = type.equals("Полировка") ? 8000 : 6000;
        if (balance >= cost && spendTime(0, 30)) {
            balance -= cost;
            if (type.equals("Полировка")) car.polish();
            else car.dryClean();
            saveGame();
            return true;
        }
        return false;
    }

    public void putUpForSale(Car car, int targetPrice) {
        activeSales.put(car, targetPrice);
        saveGame();
    }

    public boolean completeSale(Car car, int finalPrice) {
        // Защитная проверка: находится ли машина еще в гараже (предотвращение багов наслоения окон)
        if (!this.garage.contains(car)) return false;

        this.balance += finalPrice;
        int purchasePrice = purchasePrices.containsKey(car) ? purchasePrices.remove(car) : 0;
        totalSales++;
        totalEarned += finalPrice;
        addHistory("ПРОДАЖА", car.getModel() + " (закупка " + purchasePrice + " ₽)", finalPrice);
        this.garage.remove(car);
        this.activeSales.remove(car);
        this.reputation = Math.min(100, this.reputation + 3);
        saveGame();
        return true;
    }

    private void addHistory(String type, String description, int amount) {
        transactionHistory.add(0, "День " + day + " | " + type + " | " + description + " | " + amount + " ₽");
        if (transactionHistory.size() > 100) transactionHistory.remove(transactionHistory.size() - 1);
    }

    // ==========================================
    // НАДЁЖНАЯ СЕРИАЛИЗАЦИЯ ОБЪЕКТОВ
    // ==========================================
    public void saveGame() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(SAVE_FILE))) {
            oos.writeInt(balance);
            oos.writeInt(day);
            oos.writeInt(hour);
            oos.writeInt(minute);
            oos.writeInt(reputation);
            oos.writeInt(garageSlots);

            oos.writeObject(garage); // Сохранение списка машин со всеми характеристиками
            oos.writeObject(activeSales); // Сохранение активных объявлений
            oos.writeObject(marketOffers); // Сохранение рынка
            oos.writeBoolean(gameCompleted);
            oos.writeObject(transactionHistory);
            oos.writeObject(purchasePrices);
            oos.writeInt(totalPurchases);
            oos.writeInt(totalSales);
            oos.writeLong(totalSpent);
            oos.writeLong(totalEarned);
        } catch (IOException e) {
            System.err.println("Ошибка сохранения объектов игры: " + e.getMessage());
        }
    }

    private void dosWriteIntHelper(ObjectOutputStream oos) throws IOException {
        oos.writeInt(day);
        oos.writeInt(hour);
        oos.writeInt(minute);
        oos.writeInt(reputation);
        oos.writeInt(garageSlots);
    }

    @SuppressWarnings("unchecked")
    public boolean loadGame() {
        File file = new File(SAVE_FILE);
        if (!file.exists()) return false;

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            this.balance = ois.readInt();
            this.day = ois.readInt();
            this.hour = ois.readInt();
            this.minute = ois.readInt();
            this.reputation = ois.readInt();
            this.garageSlots = ois.readInt();

            // Восстановление массивов объектов
            this.garage = (List<Car>) ois.readObject();
            this.activeSales = (Map<Car, Integer>) ois.readObject();
            this.marketOffers = (List<MarketOffer>) ois.readObject();
            // Старые сохранения не содержат этот флаг.
            try {
                this.gameCompleted = ois.readBoolean();
            } catch (EOFException oldSaveWithoutCompletionFlag) {
                this.gameCompleted = false;
            }
            try {
                this.transactionHistory = (List<String>) ois.readObject();
                this.purchasePrices = (Map<Car, Integer>) ois.readObject();
                this.totalPurchases = ois.readInt();
                this.totalSales = ois.readInt();
                this.totalSpent = ois.readLong();
                this.totalEarned = ois.readLong();
            } catch (EOFException oldSaveWithoutStatistics) {
                this.transactionHistory = new ArrayList<>();
                this.purchasePrices = new HashMap<>();
                this.totalPurchases = 0;
                this.totalSales = 0;
                this.totalSpent = 0;
                this.totalEarned = 0;
            } catch (ClassNotFoundException oldSaveWithoutStatistics) {
                this.transactionHistory = new ArrayList<>();
                this.purchasePrices = new HashMap<>();
            }
            this.welcomePending = false;
            return true;
        } catch (Exception e) {
            System.err.println("Ошибка загрузки данных: " + e.getMessage());
            return false;
        }
    }

    public void penalizePlayer(int amount) {
        // Безопасное вычитание баланса, чтобы он никогда не упал ниже нуля
        if (this.balance >= amount) {
            this.balance -= amount;
        } else {
            this.balance = 0;
        }
        saveGame(); // Сразу фиксируем изменение в файле сохранения
    }

    public Car generateAuctionCar() {
        String[] models = {"Lada Priora", "Ford Focus II", "Toyota Camry 40", "BMW E39", "Mercedes W211"};
        String model = models[random.nextInt(models.length)];

        String carClass = "Средний";
        int baseIdeal = 450000;
        double prem = 1.2;

        if (model.contains("Camry") || model.contains("BMW") || model.contains("Mercedes")) {
            carClass = "Премиум";
            baseIdeal = 950000;
            prem = 2.2;
        }

        int year = 2000 + random.nextInt(18);
        int mileage = 150000 + random.nextInt(150000);

        // Аукционная машина ВСЕГДА тотально разбита (состояние от 3% до 15%)
        int conditionSeed = 3 + random.nextInt(12);

        Car car = new Car(model, carClass, year, mileage, baseIdeal, prem, conditionSeed);
        // Аукционные машины часто имеют проблемы с ограничениями ГИБДД
        if (random.nextDouble() < 0.40) {
            car.setStolen(true);
        }
        return car;
    }

    // Покупка машины, выигранной на аукционе
    public boolean buyAuctionCar(Car car, int finalPrice) {
        if (garage.size() >= garageSlots) return false;
        if (balance >= finalPrice) {
            balance -= finalPrice;
            garage.add(car);
            purchasePrices.put(car, finalPrice);
            totalPurchases++;
            totalSpent += finalPrice;
            addHistory("ПОКУПКА С АУКЦИОНА", car.getModel(), finalPrice);
            saveGame();
            return true;
        }
        return false;
    }

    // Прямой метод списания платы за вход на аукцион
    public boolean payAuctionFee() {
        if (balance >= 5000) {
            balance -= 5000;
            saveGame();      // Сразу перезаписываем файл сохранения на диске
            return true;
        }
        return false;
    }
}
