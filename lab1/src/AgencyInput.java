import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

final class AgencyInput {
    private AgencyInput() {}

    static long positiveId(String value, String label) {
        try {
            long id = Long.parseLong(value);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // Отсутствующий и некорректный ID требуют повторного выбора.
        }
        throw new IllegalArgumentException("Выберите " + label + ".");
    }

    static int integer(String value, String label) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("В поле «" + label + "» нужно целое число.", e);
        }
    }

    static LocalDate date(String value, String label) {
        try {
            return LocalDate.parse(value == null ? "" : value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Проверьте поле «" + label + "».", e);
        }
    }

    static BigDecimal decimal(String value, String label) {
        if (value == null || !value.matches("[0-9]{1,10}([.,][0-9]{1,2})?")) {
            throw new IllegalArgumentException(
                    "В поле «" + label + "» укажите число с точностью до сотых.");
        }
        return new BigDecimal(value.replace(',', '.'));
    }
}
