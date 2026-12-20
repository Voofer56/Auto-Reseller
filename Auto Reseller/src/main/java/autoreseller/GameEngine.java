package autoreseller;

import java.io.EOFException;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

public class GameEngine {
    private static final String SAVE_FILE = "reseller_save.dat";
    private static final int MAX_GARAGE_SLOTS = 100;
    private static final int MAX_SAVED_CARS = 100;
    private static final int MAX_SAVED_OFFERS = 1000;
    private static final int MAX_SAVED_HISTORY = 100;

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
    private final Path savePath;
    private transient BuyerCallListener buyerCallListener;
    private transient FraudDetectionListener fraudDetectionListener;
    private transient Set<Car> activeBuyerCalls = Collections.newSetFromMap(new IdentityHashMap<>());
    private transient String storageWarning;
    private transient Consumer<String> storageWarningListener;

    private int callCooldownTimer = 0;
    private boolean gameCompleted = false;
    private List<String> transactionHistory = new ArrayList<>();
    private Map<Car, Integer> purchasePrices = new HashMap<>();
    private int totalPurchases = 0;
    private int totalSales = 0;
    private long totalSpent = 0;
    private long totalEarned = 0;
    private transient boolean welcomePending = false;

    public interface BuyerCallListener {
        void onBuyerCall(Car car, int playerPrice, int buyerOffer);
    }

    public interface FraudDetectionListener {
        void onFraudDetected(Car car, int fine, int reputationLoss);
    }

    public enum ActionResult {
        SUCCESS,
        INVALID_CAR,
        NOT_IN_GARAGE,
        CAR_IS_FOR_SALE,
        COMPONENT_NOT_FOUND,
        ALREADY_REPAIRED,
        ANALOG_NOT_AVAILABLE,
        ALREADY_COMPLETED,
        INSUFFICIENT_FUNDS,
        NOT_ENOUGH_TIME,
        INVALID_PRICE,
        OFFER_UNAVAILABLE,
        GARAGE_FULL
    }

    private record CarTemplate(String model, int baseIdealPrice, double premiumFactor) { }

    private static final List<CarTemplate> BUDGET_CARS = List.of(
            new CarTemplate("ВАЗ-2107", 120000, 0.7),
            new CarTemplate("ГАЗ-3110", 150000, 0.8),
            new CarTemplate("Lada Oka", 80000, 0.5),
            new CarTemplate("Daewoo Matiz", 190000, 0.6),
            new CarTemplate("ЗАЗ Chance", 160000, 0.7)
    );
    private static final List<CarTemplate> MIDDLE_CARS = List.of(
            new CarTemplate("Lada Priora", 320000, 1.0),
            new CarTemplate("Renault Logan", 380000, 0.9),
            new CarTemplate("Ford Focus II", 550000, 1.3),
            new CarTemplate("Kia Rio II", 580000, 1.2)
    );
    private static final List<CarTemplate> PREMIUM_CARS = List.of(
            new CarTemplate("Toyota Camry 40", 1100000, 1.8),
            new CarTemplate("BMW E39", 950000, 2.4),
            new CarTemplate("Mercedes W211", 1050000, 2.3),
            new CarTemplate("Audi A6 C6", 1150000, 2.2),
            new CarTemplate("Lexus RX300", 1300000, 2.0)
    );

    public GameEngine() {
        this(defaultSavePath(), new Random(), true);
    }

    /** Конструктор с отдельным файлом сохранения удобен для тестов и переносных сборок. */
    public GameEngine(Path savePath) {
        this(savePath, new Random(), false);
    }

    GameEngine(Path savePath, Random random) {
        this(savePath, random, false);
    }

    private GameEngine(Path savePath, Random random, boolean importLegacySave) {
        if (savePath == null) throw new IllegalArgumentException("Путь сохранения не задан");
        this.savePath = savePath.toAbsolutePath().normalize();
        this.random = random == null ? new Random() : random;
        this.marketOffers = new ArrayList<>();
        this.garage = new ArrayList<>();
        this.activeSales = new HashMap<>();
        this.activeBuyerCalls = Collections.newSetFromMap(new IdentityHashMap<>());

        if (!loadGame(importLegacySave)) {
            String warning = storageWarning;
            resetToDefaultSettings();
            if (warning != null) storageWarning = warning;
        }
    }

    private static Path defaultSavePath() {
        String userHome = System.getProperty("user.home");
        if (userHome == null || userHome.isBlank()) {
            return Path.of(SAVE_FILE).toAbsolutePath();
        }
        return Path.of(userHome, ".auto-reseller", SAVE_FILE);
    }

    public void resetToDefaultSettings() {
        this.balance = 100000;
        this.day = 1;
        this.hour = 9;
        this.minute = 0;
        this.reputation = 50;
        this.garageSlots = 1;
        this.gameCompleted = false;
        this.callCooldownTimer = 0;
        this.transactionHistory = new ArrayList<>();
        this.purchasePrices = new HashMap<>();
        this.totalPurchases = 0;
        this.totalSales = 0;
        this.totalSpent = 0;
        this.totalEarned = 0;
        this.welcomePending = true;
        this.garage.clear();
        this.activeSales.clear();
        this.activeBuyerCalls.clear();
        generateMarket();
        saveGame();
    }

    public void setBuyerCallListener(BuyerCallListener listener) {
        this.buyerCallListener = listener;
    }

    public void setFraudDetectionListener(FraudDetectionListener listener) {
        this.fraudDetectionListener = listener;
    }

    public void setStorageWarningListener(Consumer<String> listener) {
        this.storageWarningListener = listener;
    }

    public int getBalance() { return balance; }
    public int getDay() { return day; }
    public int getHour() { return hour; }
    public int getMinute() { return minute; }
    public int getReputation() { return reputation; }
    public int getGarageSlots() { return garageSlots; }
    public boolean isGameCompleted() { return gameCompleted; }
    public int getTotalPurchases() { return totalPurchases; }
    public int getTotalSales() { return totalSales; }
    public long getTotalSpent() { return totalSpent; }
    public long getTotalEarned() { return totalEarned; }
    public long getNetProfit() { return totalEarned - totalSpent; }
    public Path getSavePath() { return savePath; }

    public List<String> getTransactionHistory() {
        return Collections.unmodifiableList(new ArrayList<>(transactionHistory));
    }

    public List<Car> getGarage() {
        return Collections.unmodifiableList(new ArrayList<>(garage));
    }

    public List<MarketOffer> getMarketOffers() {
        return Collections.unmodifiableList(new ArrayList<>(marketOffers));
    }

    public Map<Car, Integer> getActiveSales() {
        return Collections.unmodifiableMap(new HashMap<>(activeSales));
    }

    public boolean isBuyerCallActive(Car car) {
        synchronized (activeBuyerCalls) {
            return activeBuyerCalls.contains(car);
        }
    }

    /** Освобождает блокировку звонка после закрытия модального окна. */
    public void finishBuyerCall(Car car) {
        if (car == null) return;
        synchronized (activeBuyerCalls) {
            activeBuyerCalls.remove(car);
        }
    }

    public boolean consumeWelcomePending() {
        boolean result = welcomePending;
        welcomePending = false;
        return result;
    }

    public String consumeStorageWarning() {
        String result = storageWarning;
        storageWarning = null;
        return result;
    }

    public void markGameCompleted() {
        if (!gameCompleted && balance >= 10_000_000) {
            gameCompleted = true;
            saveGame();
        }
    }

    public boolean upgradeGarage() {
        if (garageSlots >= MAX_GARAGE_SLOTS) return false;
        long cost = 150_000L * garageSlots;
        if (balance < cost) return false;
        balance -= (int) cost;
        garageSlots++;
        saveGame();
        return true;
    }

    public void tickTime() {
        if (hour >= 20) return;
        minute++;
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
        if (random.nextDouble() >= 0.4) return;

        List<Car> eligibleCars = new ArrayList<>();
        synchronized (activeBuyerCalls) {
            for (Car car : activeSales.keySet()) {
                if (car != null && garage.contains(car) && !activeBuyerCalls.contains(car)) {
                    eligibleCars.add(car);
                }
            }
        }
        if (eligibleCars.isEmpty()) return;

        Car selectedCar = eligibleCars.get(random.nextInt(eligibleCars.size()));
        int playerPrice = activeSales.getOrDefault(selectedCar, 0);
        if (playerPrice <= 0) return;

        if (selectedCar.isMileageClocked() && random.nextDouble() < 0.35) {
            int reputationLoss = Math.min(15, reputation);
            reputation = Math.max(0, reputation - reputationLoss);
            int fine = balance > 1 ? Math.min(25000, balance - 1) : 0;
            balance -= fine;
            addHistory("ШТРАФ ЗА СКРУТКУ", selectedCar.getModel()
                    + " — покупатель обнаружил изменённый пробег", -fine);
            saveGame();
            if (fraudDetectionListener != null) {
                fraudDetectionListener.onFraudDetected(selectedCar, fine, reputationLoss);
            }
            return;
        }

        synchronized (activeBuyerCalls) {
            if (!activeBuyerCalls.add(selectedCar)) return;
        }
        try {
            int buyerOffer = generateBuyerOffer(selectedCar, playerPrice);
            buyerCallListener.onBuyerCall(selectedCar, playerPrice, buyerOffer);
        } catch (RuntimeException ex) {
            finishBuyerCall(selectedCar);
            throw ex;
        }
    }

    public int generateBuyerOffer(Car car, int playerPrice) {
        if (car == null || playerPrice <= 0) return 0;
        double baselineOffer = car.calculateCurrentValue();
        int randomDev = random.nextInt(30000) - 15000;
        int finalOffer = (int) (baselineOffer + randomDev);
        int floor = Math.max(1, (int) (car.calculateCurrentValue() * 0.5));
        return Math.min(playerPrice, Math.max(floor, finalOffer));
    }

    public boolean canSpendTime(int hoursNeeded, int minutesNeeded) {
        if (hoursNeeded < 0 || minutesNeeded < 0) return false;
        long totalMinutes = (long) hour * 60 + minute + (long) hoursNeeded * 60 + minutesNeeded;
        return totalMinutes <= 20L * 60;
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

    public String nextDayWithEvent() {
        day++;
        hour = 9;
        minute = 0;
        generateMarket();

        double eventChance = random.nextDouble();
        String eventMessage = "☀ Наступило новое утро. На рынке обновились объявления.";

        if (eventChance < 0.20) {
            if (garage.isEmpty()) {
                eventMessage = "Ночью в гараже никого не было: ущерба удалось избежать.";
            } else {
                int penalty = 8000 + random.nextInt(12000);
                balance = Math.max(0, balance - penalty);
                eventMessage = "Ночные форс-мажоры: воры разбили стекло на одной из машин. "
                        + "На ремонт и уборку ушло " + penalty + " ₽.";
            }
        } else if (eventChance < 0.35) {
            reputation = Math.min(100, reputation + 5);
            eventMessage = "Местные слухи: о вас хорошо отозвались на автомобильном форуме. "
                    + "Рейтинг увеличился на 5%.";
        } else if (eventChance < 0.45) {
            int tax = 4000;
            balance = Math.max(0, balance - tax);
            eventMessage = "Налоги: списана пошлина за размещение коммерческих объявлений "
                    + "в размере " + tax + " ₽.";
        }

        saveGame();
        return eventMessage;
    }

    public void generateMarket() {
        marketOffers.clear();
        for (int i = 0; i < 4; i++) {
            List<CarTemplate> currentGroup;
            String currentClassName;
            double selector = random.nextDouble();

            if (balance > 500000 || selector > 0.7) {
                currentGroup = PREMIUM_CARS;
                currentClassName = "Премиум";
            } else if (balance > 200000 || selector > 0.3) {
                currentGroup = MIDDLE_CARS;
                currentClassName = "Средний";
            } else {
                currentGroup = BUDGET_CARS;
                currentClassName = "Бюджет";
            }

            CarTemplate template = currentGroup.get(random.nextInt(currentGroup.size()));
            int latestYear = java.time.Year.now().getValue();
            int earliestYear = Math.min(2002, latestYear);
            int year = earliestYear + random.nextInt(latestYear - earliestYear + 1);
            int mileage = 40000 + random.nextInt(250000);
            int conditionSeed = 15 + random.nextInt(75);

            Car car = new Car(template.model(), currentClassName, year, mileage,
                    template.baseIdealPrice(), template.premiumFactor(), conditionSeed);

            if (!currentClassName.equals("Бюджет") && random.nextDouble() < 0.20) {
                car.setStolen(true);
            }

            double greed = 1.01 + random.nextDouble() * 0.10;
            int initialPrice = Math.max(1, (int) (car.calculateCurrentValue() * greed));
            double absoluteGreedLimit = 0.84 + random.nextDouble() * 0.08;
            marketOffers.add(new MarketOffer(car, initialPrice, "Частник", absoluteGreedLimit));
        }
    }

    public boolean checkCarLegality(MarketOffer offer) {
        if (offer == null || !marketOffers.contains(offer) || offer.getCar().isLegallyChecked()) return false;
        if (balance < 5000 || !spendTime(0, 20)) return false;
        balance -= 5000;
        offer.getCar().setLegallyChecked(true);
        saveGame();
        return true;
    }

    public boolean performInspection(MarketOffer offer) {
        if (offer == null || !marketOffers.contains(offer) || offer.getCar().isDiagnosed()) return false;
        if (balance < 10000 || !spendTime(0, 30)) return false;
        balance -= 10000;
        offer.getCar().setDiagnosed(true);
        saveGame();
        return true;
    }

    public boolean solveLegalIssues(Car car) {
        if (car == null || !garage.contains(car) || !car.isStolen()) return false;
        if (balance < 35000 || !spendTime(1, 0)) return false;
        balance -= 35000;
        car.clearLegalStatus();
        saveGame();
        return true;
    }

    public boolean buyCarWithPrice(MarketOffer offer, int finalPrice) {
        if (offer == null || !marketOffers.contains(offer)) return false;
        if (finalPrice < offer.getAbsoluteMinPrice() || finalPrice > offer.getOfferPrice()) return false;
        if (garage.size() >= garageSlots) return false;
        if (totalSpent > Long.MAX_VALUE - finalPrice) return false;
        if (balance < finalPrice || !canSpendTime(0, 30)) return false;
        if (!spendTime(0, 30)) return false;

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

    public ActionResult repairComponentResult(Car car, String componentName, boolean useOriginal) {
        if (car == null) return ActionResult.INVALID_CAR;
        if (!garage.contains(car)) return ActionResult.NOT_IN_GARAGE;

        CarComponent component = getComponent(car, componentName);
        if (component == null) return ActionResult.COMPONENT_NOT_FOUND;
        if (component.getCondition() >= 100) return ActionResult.ALREADY_REPAIRED;
        if (!useOriginal && component.getCondition() >= 75) return ActionResult.ANALOG_NOT_AVAILABLE;

        int cost = car.calculateRepairCost(componentName, useOriginal);
        if (cost <= 0) return ActionResult.COMPONENT_NOT_FOUND;
        if (balance < cost) return ActionResult.INSUFFICIENT_FUNDS;
        if (!canSpendTime(0, 45)) return ActionResult.NOT_ENOUGH_TIME;
        if (!spendTime(0, 45)) return ActionResult.NOT_ENOUGH_TIME;

        balance -= cost;
        component.setCondition(useOriginal ? 100 : 75);
        saveGame();
        return ActionResult.SUCCESS;
    }

    public boolean repairComponent(Car car, String componentName, boolean useOriginal) {
        return repairComponentResult(car, componentName, useOriginal) == ActionResult.SUCCESS;
    }

    private CarComponent getComponent(Car car, String componentName) {
        if (car == null || componentName == null) return null;
        return switch (componentName) {
            case "ДВС" -> car.getEngine();
            case "КПП" -> car.getGearbox();
            case "Подвеска" -> car.getSuspension();
            case "Кузов" -> car.getBody();
            case "Салон" -> car.getInterior();
            default -> null;
        };
    }

    public ActionResult performDetailingResult(Car car, String type) {
        if (car == null || type == null) return ActionResult.INVALID_CAR;
        if (!garage.contains(car)) return ActionResult.NOT_IN_GARAGE;
        boolean polishing = type.equals("Полировка");
        boolean cleaning = type.equals("Химчистка");
        if (!polishing && !cleaning) return ActionResult.INVALID_PRICE;
        if ((polishing && car.isPolished()) || (cleaning && car.isDryCleaned())) {
            return ActionResult.ALREADY_COMPLETED;
        }

        int cost = polishing ? 8000 : 6000;
        if (balance < cost) return ActionResult.INSUFFICIENT_FUNDS;
        if (!canSpendTime(0, 30)) return ActionResult.NOT_ENOUGH_TIME;
        if (!spendTime(0, 30)) return ActionResult.NOT_ENOUGH_TIME;

        balance -= cost;
        if (polishing) car.polish();
        else car.dryClean();
        saveGame();
        return ActionResult.SUCCESS;
    }

    public boolean performDetailing(Car car, String type) {
        return performDetailingResult(car, type) == ActionResult.SUCCESS;
    }

    /** Продаваемую машину сначала необходимо снять с объявления. */
    public boolean resolveMileageClock(Car car, boolean success) {
        if (car == null || !garage.contains(car) || activeSales.containsKey(car)) return false;
        if (balance < 5000 || car.getMileage() <= 5000) return false;

        // Диагностический прибор оплачивается независимо от исхода мини-игры.
        balance -= 5000;
        if (success) {
            car.clockMileage(50000);
        } else {
            car.clockMileage(-30000);
        }
        saveGame();
        return true;
    }

    public boolean putUpForSale(Car car, int targetPrice) {
        if (car == null || !garage.contains(car) || targetPrice <= 0 || car.isStolen()) return false;
        activeSales.put(car, targetPrice);
        saveGame();
        return true;
    }

    public boolean removeFromSale(Car car) {
        if (car == null || !garage.contains(car) || !activeSales.containsKey(car)) return false;
        activeSales.remove(car);
        finishBuyerCall(car);
        saveGame();
        return true;
    }

    public boolean completeSale(Car car, int finalPrice) {
        if (car == null || finalPrice <= 0 || !garage.contains(car)) return false;
        Integer listedPrice = activeSales.get(car);
        if (listedPrice == null || finalPrice > listedPrice) return false;
        if ((long) balance + finalPrice > Integer.MAX_VALUE) return false;
        if (totalEarned > Long.MAX_VALUE - finalPrice) return false;

        int purchasePrice = purchasePrices.getOrDefault(car, 0);
        balance += finalPrice;
        purchasePrices.remove(car);
        totalSales++;
        totalEarned += finalPrice;
        addHistory("ПРОДАЖА", car.getModel() + " (закупка " + purchasePrice + " ₽)", finalPrice);
        garage.remove(car);
        activeSales.remove(car);
        finishBuyerCall(car);
        reputation = Math.min(100, reputation + 3);
        saveGame();
        return true;
    }

    public String getCarPurchaseFailureReason(MarketOffer offer, int price) {
        if (offer == null || !marketOffers.contains(offer)) return "Это объявление больше недоступно.";
        if (price < offer.getAbsoluteMinPrice()) return "Предложение ниже минимальной цены продавца.";
        if (price > offer.getOfferPrice()) return "Предложенная цена превышает цену продавца.";
        if (garage.size() >= garageSlots) return "Гараж переполнен. Освободите место.";
        if (balance < price) return "Недостаточно денег для покупки по согласованной цене.";
        if (!canSpendTime(0, 30)) return "Рабочий день закончился. Покупку можно оформить завтра.";
        return "Покупка не выполнена. Объявление или состояние игры изменилось.";
    }

    public String getAuctionPurchaseFailureReason(int finalPrice) {
        if (finalPrice <= 0) return "Некорректная ставка.";
        if (balance < finalPrice) return "Не хватает денег для оплаты выигранного лота.";
        if (garage.size() >= garageSlots) return "Гараж переполнен. Освободите место.";
        return "Покупка не выполнена. Состояние игры изменилось.";
    }

    private void addHistory(String type, String description, int amount) {
        transactionHistory.add(0, "День " + day + " | " + type + " | " + description + " | " + amount + " ₽");
        if (transactionHistory.size() > MAX_SAVED_HISTORY) {
            transactionHistory.remove(transactionHistory.size() - 1);
        }
    }

    /** Начисление средств. Сохранение выполняется вызывающим интерфейсом пакетно. */
    public boolean earn(int amount) {
        if (amount <= 0 || (long) balance + amount > Integer.MAX_VALUE) return false;
        balance += amount;
        return true;
    }

    /** Штраф принимает только положительную сумму; отрицательное значение не может увеличить баланс. */
    public void penalizePlayer(int amount) {
        if (amount <= 0) return;
        balance = Math.max(0, balance - amount);
        saveGame();
    }

    public Car generateAuctionCar() {
        String[] models = {"Lada Priora", "Ford Focus II", "Toyota Camry 40", "BMW E39", "Mercedes W211"};
        String model = models[random.nextInt(models.length)];
        String carClass = "Средний";
        int baseIdeal = 450000;
        double premium = 1.2;

        if (model.contains("Camry") || model.contains("BMW") || model.contains("Mercedes")) {
            carClass = "Премиум";
            baseIdeal = 950000;
            premium = 2.2;
        }

        int year = 2000 + random.nextInt(18);
        int mileage = 150000 + random.nextInt(150000);
        int conditionSeed = 3 + random.nextInt(12);
        Car car = new Car(model, carClass, year, mileage, baseIdeal, premium, conditionSeed);
        if (random.nextDouble() < 0.40) car.setStolen(true);
        return car;
    }

    public boolean buyAuctionCar(Car car, int finalPrice) {
        if (car == null || finalPrice <= 0) return false;
        if (garage.size() >= garageSlots || balance < finalPrice) return false;
        if (totalSpent > Long.MAX_VALUE - finalPrice) return false;

        balance -= finalPrice;
        garage.add(car);
        purchasePrices.put(car, finalPrice);
        totalPurchases++;
        totalSpent += finalPrice;
        addHistory("ПОКУПКА С АУКЦИОНА", car.getModel(), finalPrice);
        saveGame();
        return true;
    }

    public boolean payAuctionFee() {
        if (balance < 5000) return false;
        balance -= 5000;
        addHistory("АУКЦИОН", "Входной билет", -5000);
        saveGame();
        return true;
    }

    public boolean saveGame() {
        Path temporaryFile = null;
        try {
            Path parent = savePath.getParent();
            if (parent != null) Files.createDirectories(parent);
            if (parent == null) throw new IOException("Не удалось определить папку сохранения");

            temporaryFile = Files.createTempFile(parent, "reseller_save_", ".tmp");
            try (FileOutputStream fileOutput = new FileOutputStream(temporaryFile.toFile());
                 ObjectOutputStream output = new ObjectOutputStream(fileOutput)) {
                output.writeInt(balance);
                output.writeInt(day);
                output.writeInt(hour);
                output.writeInt(minute);
                output.writeInt(reputation);
                output.writeInt(garageSlots);
                output.writeObject(new ArrayList<>(garage));
                output.writeObject(new HashMap<>(activeSales));
                output.writeObject(new ArrayList<>(marketOffers));
                output.writeBoolean(gameCompleted);
                output.writeObject(new ArrayList<>(transactionHistory));
                output.writeObject(new HashMap<>(purchasePrices));
                output.writeInt(totalPurchases);
                output.writeInt(totalSales);
                output.writeLong(totalSpent);
                output.writeLong(totalEarned);
                output.flush();
                fileOutput.getFD().sync();
            }

            Path backup = backupPath(savePath);
            if (Files.exists(savePath)) {
                Files.copy(savePath, backup, StandardCopyOption.REPLACE_EXISTING);
            }

            try {
                Files.move(temporaryFile, savePath,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporaryFile, savePath, StandardCopyOption.REPLACE_EXISTING);
            }
            storageWarning = null;
            return true;
        } catch (IOException ex) {
            storageWarning = "Не удалось сохранить игру: " + ex.getMessage();
            System.err.println(storageWarning);
            ex.printStackTrace(System.err);
            if (storageWarningListener != null) storageWarningListener.accept(storageWarning);
            return false;
        } finally {
            if (temporaryFile != null) {
                try {
                    Files.deleteIfExists(temporaryFile);
                } catch (IOException ignored) {
                    // Временный файл будет перезаписан или удалён при следующем запуске.
                }
            }
        }
    }

    public boolean loadGame() {
        return loadGame(false);
    }

    private boolean loadGame(boolean importLegacySave) {
        Path legacyPath = Path.of(SAVE_FILE).toAbsolutePath().normalize();
        List<Path> candidates = new ArrayList<>();
        if (Files.exists(savePath) || Files.exists(backupPath(savePath))) candidates.add(savePath);
        if (importLegacySave && !legacyPath.equals(savePath)
                && (Files.exists(legacyPath) || Files.exists(backupPath(legacyPath)))) {
            candidates.add(legacyPath);
        }

        boolean foundSave = !candidates.isEmpty() || Files.exists(backupPath(savePath));
        String lastError = null;
        for (Path candidate : candidates) {
            try {
                readSaveFile(candidate);
                if (!candidate.equals(savePath)) {
                    saveGame();
                    storageWarning = "Найдено старое сохранение. Оно перенесено в " + savePath + ".";
                }
                return true;
            } catch (Exception ex) {
                lastError = ex.getMessage();
                System.err.println("Не удалось прочитать сохранение " + candidate + ": " + lastError);
                ex.printStackTrace(System.err);
            }

            Path backup = backupPath(candidate);
            if (Files.exists(backup)) {
                try {
                    readSaveFile(backup);
                    restoreBackup(candidate, backup);
                    storageWarning = "Основной файл сохранения повреждён. Прогресс восстановлен из резервной копии.";
                    return true;
                } catch (Exception ex) {
                    lastError = ex.getMessage();
                    System.err.println("Не удалось прочитать резервную копию " + backup + ": " + lastError);
                    ex.printStackTrace(System.err);
                }
            }
        }

        if (foundSave) {
            preserveCorruptFile(savePath);
            preserveCorruptFile(backupPath(savePath));
            storageWarning = "Файл сохранения повреждён и не может быть прочитан. "
                    + "Повреждённая копия сохранена отдельно. Создана новая игра."
                    + (lastError == null ? "" : " Причина: " + lastError);
        }
        return false;
    }

    private void readSaveFile(Path file) throws IOException, ClassNotFoundException {
        try (FileInputStream fileInput = new FileInputStream(file.toFile());
             ObjectInputStream input = new ObjectInputStream(fileInput)) {
            input.setObjectInputFilter(GameEngine::saveObjectFilter);

            int loadedBalance = input.readInt();
            int loadedDay = input.readInt();
            int loadedHour = input.readInt();
            int loadedMinute = input.readInt();
            int loadedReputation = input.readInt();
            int loadedGarageSlots = input.readInt();

            Object garageObject = input.readObject();
            Object salesObject = input.readObject();
            Object marketObject = input.readObject();
            boolean loadedGameCompleted;
            try {
                loadedGameCompleted = input.readBoolean();
            } catch (EOFException oldSave) {
                loadedGameCompleted = false;
            }

            Object historyObject = new ArrayList<String>();
            Object purchasePricesObject = new HashMap<Car, Integer>();
            int loadedPurchases = 0;
            int loadedSales = 0;
            long loadedSpent = 0;
            long loadedEarned = 0;
            try {
                historyObject = input.readObject();
                purchasePricesObject = input.readObject();
                loadedPurchases = input.readInt();
                loadedSales = input.readInt();
                loadedSpent = input.readLong();
                loadedEarned = input.readLong();
            } catch (EOFException oldSaveWithoutStatistics) {
                // Старые версии сохраняли только состояние рынка, гаража и баланса.
            }

            List<Car> loadedGarage = toCarList(garageObject, MAX_SAVED_CARS, "гараж");
            Map<Car, Integer> loadedActiveSales = toCarPriceMap(salesObject, "объявления");
            List<MarketOffer> loadedMarket = toOfferList(marketObject, MAX_SAVED_OFFERS);
            List<String> loadedHistory = toStringList(historyObject, MAX_SAVED_HISTORY, "история");
            Map<Car, Integer> loadedPurchasePrices = toCarPriceMap(purchasePricesObject, "цены покупки");

            validateLoadedState(loadedBalance, loadedDay, loadedHour, loadedMinute,
                    loadedReputation, loadedGarageSlots, loadedGarage, loadedActiveSales,
                    loadedMarket, loadedHistory, loadedPurchasePrices,
                    loadedPurchases, loadedSales, loadedSpent, loadedEarned);

            this.balance = loadedBalance;
            this.day = loadedDay;
            this.hour = loadedHour;
            this.minute = loadedMinute;
            this.reputation = loadedReputation;
            this.garageSlots = loadedGarageSlots;
            this.garage = loadedGarage;
            this.activeSales = loadedActiveSales;
            this.marketOffers = loadedMarket;
            this.gameCompleted = loadedGameCompleted;
            this.transactionHistory = loadedHistory;
            this.purchasePrices = loadedPurchasePrices;
            this.totalPurchases = loadedPurchases;
            this.totalSales = loadedSales;
            this.totalSpent = loadedSpent;
            this.totalEarned = loadedEarned;
            this.callCooldownTimer = 0;
            this.welcomePending = false;
        }
    }

    private static ObjectInputFilter.Status saveObjectFilter(ObjectInputFilter.FilterInfo info) {
        if (info.depth() > 30 || info.references() > 10000 || info.streamBytes() > 10_000_000
                || info.arrayLength() > 10000) {
            return ObjectInputFilter.Status.REJECTED;
        }

        Class<?> type = info.serialClass();
        if (type == null) return ObjectInputFilter.Status.UNDECIDED;
        while (type.isArray()) type = type.getComponentType();
        if (type.isPrimitive() || type == Object.class || type == String.class
                || type == Integer.class || type == Number.class
                || type == ArrayList.class || type == HashMap.class
                || type.getName().equals("java.util.HashMap$Node")
                || type.getName().equals("java.util.Map$Entry")
                || type == Car.class || type == CarComponent.class || type == MarketOffer.class) {
            return ObjectInputFilter.Status.ALLOWED;
        }
        return ObjectInputFilter.Status.REJECTED;
    }

    private static List<Car> toCarList(Object value, int maxSize, String label) throws IOException {
        if (!(value instanceof List<?> source) || source.size() > maxSize) {
            throw new IOException("Некорректный список: " + label);
        }
        List<Car> result = new ArrayList<>();
        for (Object item : source) {
            if (!(item instanceof Car car)) throw new IOException("Некорректный элемент в списке: " + label);
            result.add(car);
        }
        return result;
    }

    private static List<MarketOffer> toOfferList(Object value, int maxSize) throws IOException {
        if (!(value instanceof List<?> source) || source.size() > maxSize) {
            throw new IOException("Некорректный список объявлений");
        }
        List<MarketOffer> result = new ArrayList<>();
        for (Object item : source) {
            if (!(item instanceof MarketOffer offer)) throw new IOException("Некорректное объявление в сохранении");
            result.add(offer);
        }
        return result;
    }

    private static List<String> toStringList(Object value, int maxSize, String label) throws IOException {
        if (!(value instanceof List<?> source) || source.size() > maxSize) {
            throw new IOException("Некорректный список: " + label);
        }
        List<String> result = new ArrayList<>();
        for (Object item : source) {
            if (!(item instanceof String text)) throw new IOException("Некорректная запись: " + label);
            result.add(text);
        }
        return result;
    }

    private static Map<Car, Integer> toCarPriceMap(Object value, String label) throws IOException {
        if (!(value instanceof Map<?, ?> source) || source.size() > MAX_SAVED_CARS) {
            throw new IOException("Некорректная карта: " + label);
        }
        Map<Car, Integer> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            if (!(entry.getKey() instanceof Car car) || !(entry.getValue() instanceof Integer price)) {
                throw new IOException("Некорректная запись в карте: " + label);
            }
            result.put(car, price);
        }
        return result;
    }

    private static void validateLoadedState(int loadedBalance, int loadedDay, int loadedHour,
                                            int loadedMinute, int loadedReputation, int loadedGarageSlots,
                                            List<Car> loadedGarage, Map<Car, Integer> loadedSales,
                                            List<MarketOffer> loadedMarket, List<String> loadedHistory,
                                            Map<Car, Integer> loadedPurchasePrices, int loadedPurchases,
                                            int loadedSalesCount, long loadedSpent, long loadedEarned) throws IOException {
        if (loadedBalance < 0 || loadedDay < 1 || loadedHour < 0 || loadedHour > 23
                || loadedMinute < 0 || loadedMinute > 59 || loadedReputation < 0 || loadedReputation > 100
                || loadedGarageSlots < 1 || loadedGarageSlots > MAX_GARAGE_SLOTS
                || loadedGarage.size() > loadedGarageSlots || loadedPurchases < 0 || loadedSalesCount < 0
                || loadedSpent < 0 || loadedEarned < 0) {
            throw new IOException("Нарушены основные параметры сохранения");
        }

        Set<Car> garageSet = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Car car : loadedGarage) {
            if (car == null || car.getEngine() == null || car.getGearbox() == null
                    || car.getSuspension() == null || car.getBody() == null || car.getInterior() == null
                    || !garageSet.add(car)) {
                throw new IOException("Повреждён список автомобилей в гараже");
            }
        }
        for (Map.Entry<Car, Integer> entry : loadedSales.entrySet()) {
            if (!garageSet.contains(entry.getKey()) || entry.getValue() == null || entry.getValue() <= 0) {
                throw new IOException("Некорректное объявление о продаже в сохранении");
            }
        }
        for (Map.Entry<Car, Integer> entry : loadedPurchasePrices.entrySet()) {
            if (!garageSet.contains(entry.getKey()) || entry.getValue() == null || entry.getValue() < 0) {
                throw new IOException("Некорректная цена покупки в сохранении");
            }
        }
        for (MarketOffer offer : loadedMarket) {
            if (offer == null || offer.getCar() == null || offer.getOfferPrice() <= 0
                    || offer.getAbsoluteMinPrice() <= 0 || offer.getAbsoluteMinPrice() > offer.getOfferPrice()) {
                throw new IOException("Повреждено объявление на авторынке");
            }
        }
        if (loadedHistory.stream().anyMatch(value -> value.length() > 2000)) {
            throw new IOException("Некорректная запись в истории");
        }
    }

    private static Path backupPath(Path path) {
        return path.resolveSibling(path.getFileName() + ".bak");
    }

    private static void restoreBackup(Path target, Path backup) throws IOException {
        Path parent = target.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path temp = Files.createTempFile(parent, "reseller_restore_", ".tmp");
        try {
            Files.copy(backup, temp, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static void preserveCorruptFile(Path path) {
        if (path == null || !Files.exists(path)) return;
        String suffix = ".corrupt-" + System.currentTimeMillis();
        try {
            Files.move(path, path.resolveSibling(path.getFileName() + suffix), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            System.err.println("Не удалось сохранить повреждённый файл " + path + ": " + ex.getMessage());
        }
    }
}
