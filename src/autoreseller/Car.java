package autoreseller;

import java.io.Serializable;

public class Car implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String model;
    private final int year;
    private int mileage;
    private final int baseIdealPrice;
    private final double premiumFactor;
    private final String carClass;

    private final CarComponent engine;
    private final CarComponent gearbox;
    private final CarComponent suspension;
    private final CarComponent body;
    private final CarComponent interior;

    private boolean isPolished = false;
    private boolean isDryCleaned = false;
    private boolean isDiagnosed = false;
    private boolean isLegallyChecked = false;
    private boolean isStolen = false;
    private boolean isMileageClocked = false;

    public Car(String model, String carClass, int year, int mileage, int baseIdealPrice, double premiumFactor, int conditionSeed) {
        this.model = model;
        this.carClass = carClass;
        this.year = year;
        this.mileage = Math.max(0, mileage);
        this.baseIdealPrice = baseIdealPrice;
        this.premiumFactor = premiumFactor;

        this.engine = new CarComponent("ДВС", Math.max(10, conditionSeed - 8));
        this.gearbox = new CarComponent("КПП", Math.max(15, conditionSeed - 3));
        this.suspension = new CarComponent("Подвеска", Math.max(15, conditionSeed + 5));
        this.body = new CarComponent("Кузов", Math.max(30, conditionSeed + 10));
        this.interior = new CarComponent("Салон", Math.max(35, conditionSeed + 15));
    }

    public int calculateMarketBasePrice() {
        int age = Math.max(1, 2026 - year);
        int standardMileage = age * 15000;
        double ageDepreciation = Math.pow(0.93, age);
        double mileageDiffFactor = 1.0 + ((standardMileage - mileage) / 300000.0);
        mileageDiffFactor = Math.max(0.6, Math.min(1.4, mileageDiffFactor));
        return (int) (baseIdealPrice * ageDepreciation * mileageDiffFactor);
    }

    public int calculateCurrentValue() {
        int marketBase = calculateMarketBasePrice();
        double totalWear = (500 - (engine.getCondition() + gearbox.getCondition() +
                suspension.getCondition() + body.getCondition() + interior.getCondition())) / 500.0;
        double penalty = totalWear * 0.65 * premiumFactor;
        double finalFactor = Math.max(0.15, 1.0 - penalty);
        double legalFactor = (isStolen && !isLegallyChecked) ? 0.5 : 1.0;
        double value = marketBase * finalFactor * legalFactor;
        if (isPolished) value += marketBase * 0.08;
        if (isDryCleaned) value += marketBase * 0.05;
        return (int) value;
    }

    public int calculateRepairCost(String componentName, boolean useOriginal) {
        int baseIdeal = calculateMarketBasePrice();
        double componentFactor = 1.0;
        int currentCondition = 100;
        if (componentName.equals("ДВС")) {
            currentCondition = engine.getCondition();
        } else if (componentName.equals("КПП")) {
            componentFactor = 0.7;
            currentCondition = gearbox.getCondition();
        } else if (componentName.equals("Подвеска")) {
            componentFactor = 0.4;
            currentCondition = suspension.getCondition();
        }
        double wearFactor = (100.0 - currentCondition) / 100.0;
        if (wearFactor <= 0) return 0;
        int cost = (int) (baseIdeal * (useOriginal ? 0.28 : 0.12) * componentFactor * wearFactor);
        return Math.max(4000, cost);
    }

    /**
     * Положительное значение уменьшает пробег, отрицательное — увеличивает.
     * Пробег не может стать меньше 5000 км или уйти в отрицательное значение.
     */
    void clockMileage(int reduction) {
        if (reduction > 0) {
            if (mileage <= 5000) return;
            mileage = Math.max(5000, mileage - reduction);
        } else if (reduction < 0) {
            long increased = (long) mileage - reduction;
            mileage = (int) Math.min(Integer.MAX_VALUE, increased);
        } else {
            return;
        }
        isMileageClocked = true;
    }

    public void clearLegalStatus() {
        this.isStolen = false;
        this.isLegallyChecked = true;
    }

    public String getModel() { return model; }
    public String getCarClass() { return carClass; }
    public int getYear() { return year; }
    public int getMileage() { return mileage; }
    public int getBaseIdealPrice() { return baseIdealPrice; }
    public CarComponent getEngine() { return engine; }
    public CarComponent getGearbox() { return gearbox; }
    public CarComponent getSuspension() { return suspension; }
    public CarComponent getBody() { return body; }
    public CarComponent getInterior() { return interior; }
    public boolean isPolished() { return isPolished; }
    public void polish() { this.isPolished = true; this.body.setCondition(100); }
    public boolean isDryCleaned() { return isDryCleaned; }
    public void dryClean() { this.isDryCleaned = true; this.interior.setCondition(100); }
    public boolean isDiagnosed() { return isDiagnosed; }
    public void setDiagnosed(boolean diagnosed) { isDiagnosed = diagnosed; }
    public boolean isLegallyChecked() { return isLegallyChecked; }
    public void setLegallyChecked(boolean checked) { this.isLegallyChecked = checked; }
    public boolean isStolen() { return isStolen; }
    public void setStolen(boolean stolen) { this.isStolen = stolen; }
    public boolean isMileageClocked() { return isMileageClocked; }
}
