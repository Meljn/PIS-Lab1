public class ClientPhoneTest {
    public static void main(String[] args) {
        String[][] variants = {
            {"+79991234567", "+79991234567"},
            {"+7 (999) 123-45-67", "+79991234567"},
            {"  +7 999 123 45 67  ", "+79991234567"},
            {"8 (999) 123-45-67", "+79991234567"},
            {"89991234567", "+79991234567"},
            {"7 999 123 45 67", "+79991234567"},
            {"79991234567", "+79991234567"},
            {"+44 (20) 7946-0958", "+442079460958"},
            {"+8 123 456 7890", "+81234567890"},
            {"+1234567", "+1234567"},
            {"+123456789012345", "+123456789012345"}
        };

        for (String[] variant : variants) {
            String input = variant[0];
            String expected = variant[1];
            Client.validatePhone(input);

            Client client = createClient(input);
            check(
                    client.getPhone().equals(expected),
                    "Ошибка форматирования в конструкторе: " + input);

            Client fromString = new Client("1;Иванов;Иван;;" + input + ";Россия;Москва;д. 1");
            check(fromString.getPhone().equals(expected), "Ошибка форматирования строки: " + input);

            client.setPhone("+1234567");
            client.setPhone(input);
            check(client.getPhone().equals(expected), "Ошибка форматирования в сеттере: " + input);

            Client canonical = createClient(expected);
            check(
                    client.equals(canonical) && fromString.equals(canonical),
                    "Способ записи номера не должен влиять на равенство клиентов.");
            check(
                    client.hashCode() == canonical.hashCode(),
                    "Для одинакового номера хеш-коды должны совпадать.");
            check(
                    ClientMapper.toShort(client).getPhone().equals(expected),
                    "Маппер должен передавать нормализованный номер.");
            check(
                    client.toString().contains("Телефон: " + expected)
                            && client.toShortString().contains(expected),
                    "Полный и краткий вывод должны использовать единый формат.");
        }

        String[] invalid = {
            null,
            "",
            " ()- ",
            "9991234567",
            "8999123456",
            "+7",
            "+0 (123) 456",
            "+1234567890123456",
            "+7 (999) abc-45-67",
            "+7 (999) 123-45-67 доб. 12",
            "++79991234567",
            "+7+9991234567",
            "+7/999/1234567",
            "+１２３４５６７"
        };
        for (String input : invalid) {
            expectRejected(() -> Client.validatePhone(input));
            expectRejected(() -> createClient(input));

            Client existing = createClient("+79991234567");
            expectRejected(() -> existing.setPhone(input));
            check(
                    existing.getPhone().equals("+79991234567"),
                    "Неверный ввод не должен менять сохранённый телефон.");
        }

        System.out.println(
                "PASS: "
                        + variants.length
                        + " вариантов телефона в обоих конструкторах,"
                        + " сеттере, валидаторе, выводе и маппере; равенство и хеш-код; "
                        + invalid.length
                        + " неверных вариантов отклонены.");
    }

    private static Client createClient(String phone) {
        return new Client(1, "Иванов", "Иван", null, phone, "Россия", "Москва", "д. 1");
    }

    private static void expectRejected(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException e) {
            return;
        }
        throw new AssertionError("Неправильный телефон принят.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
