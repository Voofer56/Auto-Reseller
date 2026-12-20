package autoreseller;

import java.awt.Color;

/** Единая шкала состояния деталей для всех экранов. */
public final class ConditionColorMapper {
    private static final Color BAD = new Color(231, 76, 60);
    private static final Color AVERAGE = new Color(243, 156, 18);
    private static final Color GOOD = new Color(39, 174, 96);

    private ConditionColorMapper() { }

    public static Color colorFor(int condition) {
        int value = Math.max(0, Math.min(100, condition));
        if (value < 40) return BAD;
        if (value < 80) return AVERAGE;
        return GOOD;
    }

    public static String htmlColorFor(int condition) {
        Color color = colorFor(condition);
        return String.format(java.util.Locale.ROOT, "#%02x%02x%02x",
                color.getRed(), color.getGreen(), color.getBlue());
    }
}
