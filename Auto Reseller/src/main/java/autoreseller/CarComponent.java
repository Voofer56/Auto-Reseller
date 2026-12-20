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
        this.condition = Math.max(0, Math.min(100, condition));
    }
}
