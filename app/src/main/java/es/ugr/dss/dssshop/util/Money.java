package es.ugr.dss.dssshop.util;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
public final class Money {
    private Money() { }
    public static String format(BigDecimal value) {
        return value == null ? "—" : NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-ES")).format(value);
    }
}
