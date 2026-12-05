package autoreseller;

import java.io.Serializable;

public class MarketOffer implements Serializable {
    private static final long serialVersionUID = 1L; // Идентификатор версии для сохранений

    private final Car car;
    private int currentSellerPrice;
    private final int absoluteMinPrice;
    private final String sellerType;
    private final String description;

    public MarketOffer(Car car, int initialPrice, String sellerType, String description, double greedFactor) {
        this.car = car;
        this.currentSellerPrice = initialPrice;
        this.absoluteMinPrice = (int) (initialPrice * greedFactor);
        this.sellerType = sellerType;
        this.description = description;
    }

    public Car getCar() { return car; }
    public int getOfferPrice() { return currentSellerPrice; }
    public String getSellerType() { return sellerType; }
    public String getDescription() { return description; }

    public int respondToBargainOffer(int playerOffer) {
        if (playerOffer >= currentSellerPrice) return currentSellerPrice;

        if (playerOffer < absoluteMinPrice) {
            currentSellerPrice = absoluteMinPrice;
            return absoluteMinPrice;
        }

        int gap = currentSellerPrice - playerOffer;
        currentSellerPrice -= (gap * 0.5);
        return currentSellerPrice;
    }
}
