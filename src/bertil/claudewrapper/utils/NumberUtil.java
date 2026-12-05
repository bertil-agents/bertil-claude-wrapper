package bertil.claudewrapper.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class NumberUtil {

    // Writes a decimal number out in full with a dot, rounded to at most the given number of decimals and without trailing zeros.
    // Never uses scientific notation, so 0.00025754 stays "0.00025754" (not "2.5754E-4"), and float noise such as 0.0026328200000000006 becomes "0.00263282" with 8 decimals.
    public static String toPlainString(double value, int maxDecimals) {
        return BigDecimal.valueOf(value)
                .setScale(maxDecimals, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }

}
