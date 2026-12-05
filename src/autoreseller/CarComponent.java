package autoreseller;

import java.io.Serializable;

public class CarComponent implements Serializable {
    private static final long serialVersionUID = 1L;
    private final String name;
    private int condition;

    public CarComponent(String name, int condition) {
        this.name = name;
        setCondition(condition);
    }

    public String getName() { return name; }
    public int getCondition() { return condition; }

    public void setCondition(int condition) {
        if (condition < 0) this.condition = 0;
        else if (condition > 100) this.condition = 100;
        else this.condition = condition;
    }

    public String getStatusColor() {
        if (condition < 40) return "🔴 Красный (" + condition + "%)";
        if (condition < 80) return "🟡 Жёлтый (" + condition + "%)";
        return "🟢 Зелёный (" + condition + "%)";
    }
}
