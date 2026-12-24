package autoreseller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class GameEngineJUnitTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void bargainResponseDoesNotChangeListingPrice() {
        Car car = new Car("Тестовый автомобиль", "Средний", 2020, 100_000, 500_000, 1.0, 90);
        MarketOffer offer = new MarketOffer(car, 100_000, "Частник", 0.8);

        assertEquals(95_000, offer.calculateBargainResponse(90_000));
        assertEquals(100_000, offer.getOfferPrice());
        assertEquals(-1, offer.calculateBargainResponse(70_000));
        assertEquals(100_000, offer.getOfferPrice());
    }

    @Test
    void carDepreciationUsesProvidedYear() {
        Car car = new Car("Новая машина", "Средний", 2026, 15_000, 1_000_000, 1.0, 100);
        assertTrue(car.calculateMarketBasePrice(2026) > car.calculateMarketBasePrice(2027));
    }

    @Test
    void legalArrestRemainsInValuationUntilResolved() {
        Car car = new Car("Тестовый автомобиль", "Средний", 2020, 100_000, 500_000, 1.0, 100);
        int cleanValue = car.calculateCurrentValue();
        car.setStolen(true);
        car.setLegallyChecked(true);
        assertTrue(car.calculateCurrentValue() < cleanValue);
        assertEquals(Car.LegalStatus.ARRESTED, car.getLegalStatus());
        car.clearLegalStatus();
        assertEquals(cleanValue, car.calculateCurrentValue());
    }

    @Test
    void garageShowsActualLegalStateEvenWhenMarketCheckWasNotPurchased() {
        Car car = new Car("Тестовый автомобиль", "Средний", 2020, 100_000, 500_000, 1.0, 90);
        assertEquals(Car.LegalStatus.NOT_CHECKED, car.getLegalStatus());
        assertEquals(Car.LegalStatus.CLEAR, car.getActualLegalStatus());

        car.setStolen(true);
        assertEquals(Car.LegalStatus.NOT_CHECKED, car.getLegalStatus());
        assertEquals(Car.LegalStatus.ARRESTED, car.getActualLegalStatus());
    }

    @Test
    void carImageIsScaledToFitWithoutChangingAspectRatio() {
        java.awt.Dimension fitted = MainFrame.calculateFitImageSize(300, 200, 198, 123);
        assertTrue(fitted.width <= 198);
        assertTrue(fitted.height <= 123);
        assertEquals(1.5, (double) fitted.width / fitted.height, 0.02);
    }

    @Test
    void engineReturnsReadOnlyCollectionSnapshots() {
        GameEngine game = new GameEngine(temporaryDirectory.resolve("save.dat"));
        assertThrows(UnsupportedOperationException.class, () -> game.getGarage().clear());
        assertThrows(UnsupportedOperationException.class, () -> game.getActiveSales().clear());
    }

    @Test
    void saveAndLoadPreserveBalance() {
        Path save = temporaryDirectory.resolve("save.dat");
        GameEngine first = new GameEngine(save);
        assertTrue(first.earn(123));
        assertTrue(first.saveGame());

        GameEngine second = new GameEngine(save);
        assertEquals(first.getBalance(), second.getBalance());
    }

    @Test
    void negativePenaltyCannotIncreaseBalance() {
        GameEngine game = new GameEngine(temporaryDirectory.resolve("save.dat"));
        int balance = game.getBalance();
        game.penalizePlayer(-1);
        assertEquals(balance, game.getBalance());
        assertFalse(game.earn(-1));
    }

    @Test
    void packagedCarImagesAreAvailable() {
        assertNotNull(MainFrame.class.getResource("/resources/vaz2107.png"));
        assertNotNull(MainFrame.class.getResource("/resources/gaz3110.png"));
        assertNotNull(MainFrame.class.getResource("/resources/zazchance.png"));
    }
}
