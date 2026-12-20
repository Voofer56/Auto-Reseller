package autoreseller;

import java.io.Serializable;

/** Предложение автомобиля на авторынке. */
public class MarketOffer implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Car car;
    private final int currentSellerPrice;
    private final int absoluteMinPrice;
    private final String sellerType;

    public MarketOffer(Car car, int initialPrice, String sellerType, double greedFactor) {
        if (car == null) throw new IllegalArgumentException("Автомобиль не задан");
        if (initialPrice <= 0) throw new IllegalArgumentException("Цена должна быть положительной");
        this.car = car;
        this.currentSellerPrice = initialPrice;
        this.absoluteMinPrice = Math.max(1, Math.min(initialPrice, (int) (initialPrice * greedFactor)));
        this.sellerType = sellerType == null ? "Частник" : sellerType;
    }

    /** Совместимость с более ранними вызовами конструктора; описание в модели не хранится. */
    @Deprecated
    public MarketOffer(Car car, int initialPrice, String sellerType, String ignoredDescription, double greedFactor) {
        this(car, initialPrice, sellerType, greedFactor);
    }

    public Car getCar() {
        return car;
    }

    public int getOfferPrice() {
        return currentSellerPrice;
    }

    public int getAbsoluteMinPrice() {
        return absoluteMinPrice;
    }

    public String getSellerType() {
        return sellerType;
    }

    /**
     * Рассчитывает ответ продавца без изменения состояния предложения.
     * Возвращает -1, если предложение слишком низкое и продавец отказывается.
     */
    public int calculateBargainResponse(int playerOffer) {
        if (playerOffer <= 0 || playerOffer < absoluteMinPrice) {
            return -1;
        }
        if (playerOffer >= currentSellerPrice) {
            return currentSellerPrice;
        }

        long difference = (long) currentSellerPrice - playerOffer;
        return (int) (currentSellerPrice - difference / 2L);
    }
}
