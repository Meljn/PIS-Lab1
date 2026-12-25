import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public record Sale(
        long id,
        Client client,
        Hotel hotel,
        LocalDate saleDate,
        LocalDate departureDate,
        int durationDays,
        BigDecimal priceBeforeDiscount,
        BigDecimal discountPercent) {

    public Sale {
        if (id < 0) {
            throw new IllegalArgumentException("Некорректный ID продажи.");
        }
        if (client == null || client.getClientId() <= 0) {
            throw new IllegalArgumentException("Выберите существующего клиента.");
        }
        client = client.copy();
        if (hotel == null || hotel.id() <= 0) {
            throw new IllegalArgumentException("Выберите существующий отель.");
        }
        if (saleDate == null
                || departureDate == null
                || saleDate.getYear() < 1
                || departureDate.getYear() > 9999
                || departureDate.isBefore(saleDate)) {
            throw new IllegalArgumentException("Проверьте даты. Выезд возможен со дня продажи.");
        }
        if (durationDays <= 0) {
            throw new IllegalArgumentException(
                    "Продолжительность должна быть не меньше одного дня.");
        }
        if (priceBeforeDiscount == null
                || priceBeforeDiscount.signum() <= 0
                || priceBeforeDiscount.scale() > 2
                || priceBeforeDiscount.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException(
                    "Укажите цену от 0,01 до 9 999 999 999,99 ₽ с точностью до копейки.");
        }
        if (discountPercent == null
                || discountPercent.signum() < 0
                || discountPercent.scale() > 2
                || discountPercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException(
                    "Скидка должна быть от 0 до 100 % с точностью до сотых.");
        }
        priceBeforeDiscount = priceBeforeDiscount.setScale(2);
        discountPercent = discountPercent.setScale(2);
    }

    // Client из ЛР2 изменяемый. Продажа хранит собственный снимок клиента.
    @Override
    public Client client() {
        return client.copy();
    }

    public BigDecimal finalPrice() {
        return priceBeforeDiscount
                .multiply(BigDecimal.ONE.subtract(discountPercent.movePointLeft(2)))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
