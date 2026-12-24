package autoreseller;

import javax.swing.JLabel;
import java.io.File;
import java.io.FileOutputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;

/** Небольшой набор регрессионных проверок без сторонних библиотек. */
public final class RegressionTestSuite {
    private static int passed;

    private RegressionTestSuite() { }

    public static void main(String[] args) throws Exception {
        run("торг не меняет цену до покупки", RegressionTestSuite::bargainDoesNotMutateOffer);
        run("слишком низкая цена отклоняется", RegressionTestSuite::lowOfferIsRejected);
        run("возраст машины рассчитывается относительно текущего года", RegressionTestSuite::carAgeUsesCurrentYear);
        run("юридический арест продолжает влиять на стоимость", RegressionTestSuite::legalIssueAffectsValueUntilResolved);
        run("гараж показывает фактический статус даже без платной проверки", RegressionTestSuite::garageShowsActualLegalStatus);
        run("фото автомобиля целиком помещается в область карточки", RegressionTestSuite::carImageFitsCardWithoutCropping);
        run("коллекции движка недоступны для прямого изменения", RegressionTestSuite::engineCollectionsAreReadOnly);
        run("штраф не может увеличить баланс", RegressionTestSuite::negativePenaltyCannotEarnMoney);
        run("повреждённое сохранение восстанавливается из backup", RegressionTestSuite::saveBackupIsRestored);
        run("опасный класс отклоняется фильтром десериализации", RegressionTestSuite::deserializationFilterRejectsUnknownClasses);
        run("неверный путь продажи и скрутка пробега блокируются", RegressionTestSuite::invalidOperationsAreRejected);
        run("остановка мини-игры не позволяет победить", RegressionTestSuite::stoppedHackingGameCannotWin);
        run("ресурсы русских моделей доступны в classpath", RegressionTestSuite::russianCarImagesExist);

        if (args.length > 0) {
            run("старое сохранение из исходного архива читается", () -> legacySaveCanBeRead(Path.of(args[0])));
        }
        System.out.println("\nПроверки пройдены: " + passed);
    }

    private static void run(String name, CheckedRunnable test) throws Exception {
        test.run();
        passed++;
        System.out.println("[OK] " + name);
    }

    private static void bargainDoesNotMutateOffer() {
        MarketOffer offer = new MarketOffer(car("Тестовый автомобиль"), 100_000, "Частник", 0.8);
        int reply = offer.calculateBargainResponse(90_000);
        check(reply == 95_000, "Продавец должен предложить среднюю цену");
        check(offer.getOfferPrice() == 100_000, "Цена объявления не должна измениться после расчёта торга");
        check(offer.calculateBargainResponse(120_000) == 100_000, "При завышенной ставке продавец принимает свою цену");
        check(offer.getOfferPrice() == 100_000, "Цена объявления должна остаться прежней");
    }

    private static void lowOfferIsRejected() {
        MarketOffer offer = new MarketOffer(car("Тестовый автомобиль"), 100_000, "Частник", 0.8);
        check(offer.calculateBargainResponse(79_999) == -1, "Цена ниже минимальной должна отклоняться");
        check(offer.getOfferPrice() == 100_000, "Отказ не должен менять цену");
    }

    private static void carAgeUsesCurrentYear() {
        Car car = new Car("Новая машина", "Средний", 2026, 15_000, 1_000_000, 1.0, 100);
        int valueIn2026 = car.calculateMarketBasePrice(2026);
        int valueIn2027 = car.calculateMarketBasePrice(2027);
        check(valueIn2026 > valueIn2027, "Через год стоимость должна учитывать амортизацию");
        check(valueIn2026 > 0, "Новая машина должна иметь положительную стоимость");
    }

    private static void legalIssueAffectsValueUntilResolved() {
        Car car = new Car("Тестовый автомобиль", "Средний", 2020, 100_000, 500_000, 1.0, 100);
        int cleanValue = car.calculateCurrentValue();
        car.setStolen(true);
        car.setLegallyChecked(true);
        int arrestedValue = car.calculateCurrentValue();
        check(arrestedValue < cleanValue, "Обнаруженный арест должен снижать цену");
        check(car.getLegalStatus() == Car.LegalStatus.ARRESTED, "Статус должен отображаться как арест");
        car.clearLegalStatus();
        check(car.calculateCurrentValue() == cleanValue, "После снятия ареста ценовой штраф должен исчезнуть");
    }

    private static void garageShowsActualLegalStatus() {
        Car car = car("Тестовый автомобиль");
        check(car.getLegalStatus() == Car.LegalStatus.NOT_CHECKED,
                "На рынке без оплаты проверки статус должен оставаться неизвестным");
        check(car.getActualLegalStatus() == Car.LegalStatus.CLEAR,
                "В гараже автомобиль без ареста должен отображаться как юридически чистый");

        car.setStolen(true);
        check(car.getLegalStatus() == Car.LegalStatus.NOT_CHECKED,
                "На рынке непроверенный результат не должен раскрываться до проверки");
        check(car.getActualLegalStatus() == Car.LegalStatus.ARRESTED,
                "В гараже фактический арест должен отображаться сразу");

        car.setLegallyChecked(true);
        check(car.getLegalStatus() == Car.LegalStatus.ARRESTED,
                "После платной проверки рынок должен показать арест");
        car.clearLegalStatus();
        check(car.getActualLegalStatus() == Car.LegalStatus.CLEAR,
                "После снятия ареста автомобиль должен отображаться как чистый");
    }

    private static void carImageFitsCardWithoutCropping() {
        java.awt.Dimension fitted = MainFrame.calculateFitImageSize(300, 200, 198, 123);
        check(fitted.width <= 198 && fitted.height <= 123,
                "Изображение не должно выходить за область JLabel");
        check(Math.abs((double) fitted.width / fitted.height - 1.5) < 0.02,
                "Исходные пропорции фотографии должны сохраняться");
        check(fitted.width < 300 && fitted.height < 200,
                "Изображение должно уменьшаться для карточки меньшего размера");

        JLabel label = new JLabel();
        label.setPreferredSize(new java.awt.Dimension(200, 125));
        label.setBorder(javax.swing.BorderFactory.createLineBorder(java.awt.Color.DARK_GRAY, 1));
        MainFrame.configureCarImage(label, car("ВАЗ-2107"));
        check(label.getIcon() != null, "Фотография ВАЗ-2107 должна загружаться в карточку");
        check(label.getIcon().getIconWidth() <= 200 && label.getIcon().getIconHeight() <= 125,
                "Фактическая иконка должна быть не больше доступного окна");
    }

    private static void engineCollectionsAreReadOnly() throws Exception {
        Path directory = Files.createTempDirectory("auto-reseller-readonly-");
        GameEngine game = new GameEngine(directory.resolve("save.dat"));
        expect(UnsupportedOperationException.class, () -> game.getGarage().clear());
        expect(UnsupportedOperationException.class, () -> game.getMarketOffers().clear());
        expect(UnsupportedOperationException.class, () -> game.getActiveSales().clear());
    }

    private static void negativePenaltyCannotEarnMoney() throws Exception {
        Path directory = Files.createTempDirectory("auto-reseller-money-");
        GameEngine game = new GameEngine(directory.resolve("save.dat"));
        int start = game.getBalance();
        game.penalizePlayer(-1);
        check(game.getBalance() == start, "Отрицательный штраф не должен увеличивать баланс");
        check(!game.earn(-10), "Метод начисления должен отклонять отрицательные суммы");
        check(game.earn(10), "Положительное начисление должно проходить");
        check(game.getBalance() == start + 10, "Баланс должен увеличиться на 10 ₽");
        check(game.saveGame(), "Сохранение должно завершиться успешно");
        GameEngine loaded = new GameEngine(directory.resolve("save.dat"));
        check(loaded.getBalance() == start + 10, "Начисление должно сохраниться после записи");
    }

    private static void saveBackupIsRestored() throws Exception {
        Path directory = Files.createTempDirectory("auto-reseller-backup-");
        Path save = directory.resolve("save.dat");
        GameEngine game = new GameEngine(save);
        int originalBalance = game.getBalance();
        check(game.earn(50), "Тестовое начисление должно пройти");
        check(game.saveGame(), "Второе сохранение должно завершиться успешно");
        check(Files.exists(Path.of(save + ".bak")), "Перед заменой должна создаваться резервная копия");
        Files.write(save, new byte[]{1, 2, 3, 4, 5});

        GameEngine recovered = new GameEngine(save);
        check(recovered.getBalance() == originalBalance, "Должна загрузиться предыдущая рабочая версия сохранения");
        String warning = recovered.consumeStorageWarning();
        check(warning != null && warning.contains("резерв"), "Пользователь должен получить уведомление о восстановлении");
        check(Files.size(save) > 5, "Основной файл должен быть восстановлен из backup");
    }

    private static void deserializationFilterRejectsUnknownClasses() throws Exception {
        Path directory = Files.createTempDirectory("auto-reseller-filter-");
        Path save = directory.resolve("save.dat");
        try (ObjectOutputStream output = new ObjectOutputStream(new FileOutputStream(save.toFile()))) {
            output.writeInt(100_000);
            output.writeInt(1);
            output.writeInt(9);
            output.writeInt(0);
            output.writeInt(50);
            output.writeInt(1);
            ArrayList<Object> unsafeList = new ArrayList<>();
            unsafeList.add(new File("not-a-valid-game-object"));
            output.writeObject(unsafeList);
        }

        GameEngine game = new GameEngine(save);
        check(game.getBalance() == 100_000, "После отказа от опасного объекта должна создаться новая игра");
        check(game.consumeStorageWarning() != null, "О повреждённом файле нужно сообщить пользователю");
    }

    private static void invalidOperationsAreRejected() throws Exception {
        Path directory = Files.createTempDirectory("auto-reseller-validation-");
        GameEngine game = new GameEngine(directory.resolve("save.dat"));
        Car external = car("Чужой автомобиль");
        check(!game.putUpForSale(external, 100_000), "Чужую машину нельзя выставить на продажу");
        check(!game.putUpForSale(external, -1), "Нельзя выставить отрицательную цену");
        check(!game.resolveMileageClock(external, true), "Нельзя менять пробег автомобиля вне гаража");
        MarketOffer offer = game.getMarketOffers().get(0);
        check(!game.buyCarWithPrice(offer, offer.getAbsoluteMinPrice() - 1),
                "Движок не должен принимать цену ниже минимума продавца");
    }

    private static void stoppedHackingGameCannotWin() {
        HackingGamePanel panel = new HackingGamePanel();
        panel.stopGame();
        check(!panel.triggerLockClick(), "После закрытия мини-игры нельзя получить победу по старой позиции ползунка");
    }

    private static void russianCarImagesExist() {
        check(MainFrame.class.getResource("/resources/vaz2107.png") != null, "Не найдено изображение ВАЗ-2107");
        check(MainFrame.class.getResource("/resources/gaz3110.png") != null, "Не найдено изображение ГАЗ-3110");
        check(MainFrame.class.getResource("/resources/zazchance.png") != null, "Не найдено изображение ЗАЗ Chance");
    }

    private static void legacySaveCanBeRead(Path path) throws Exception {
        GameEngine game = new GameEngine(path);
        check(game.getBalance() >= 0, "Баланс старого сохранения должен пройти проверку");
        check(game.getDay() >= 1, "День старого сохранения должен пройти проверку");
        check(game.consumeStorageWarning() == null,
                "Старое сохранение не должно отклоняться фильтром или заменяться новой игрой");
    }

    private static Car car(String model) {
        return new Car(model, "Средний", 2020, 100_000, 500_000, 1.0, 90);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void expect(Class<? extends Throwable> expected, CheckedRunnable action) throws Exception {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expected.isInstance(actual)) return;
            throw actual;
        }
        throw new AssertionError("Ожидалось исключение " + expected.getSimpleName());
    }

    @FunctionalInterface
    private interface CheckedRunnable {
        void run() throws Exception;
    }
}
