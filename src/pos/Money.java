package pos;

import java.math.BigDecimal;

final class Money {
    private Money() {}

    static int parse(String input) {
        String s = input.trim();
        if (!s.matches("[0-9]{1,7}(\\.[0-9]{1,2})?"))
            throw new IllegalArgumentException("Use a cash amount with up to two decimals.");
        return new BigDecimal(s).movePointRight(2).intValueExact();
    }

    static String show(int fen) { return BigDecimal.valueOf(fen, 2).toPlainString(); }
}
