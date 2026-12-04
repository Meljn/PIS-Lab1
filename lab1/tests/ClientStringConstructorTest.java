public class ClientStringConstructorTest {
    public static void main(String[] args) {
        Client client = new Client(
                "3;Сидоров;Сидор;Сидорович;+79991234567;Россия;Москва;ул. Лесная, д. 2"
        );
        if (client.getClientId() != 3
                || !client.getLastName().equals("Сидоров")
                || !client.getFirstName().equals("Сидор")
                || !client.getMiddleName().equals("Сидорович")
                || !client.getPhone().equals("+79991234567")
                || !client.getCountry().equals("Россия")
                || !client.getCity().equals("Москва")
                || !client.getAddress().equals("ул. Лесная, д. 2")) {
            throw new AssertionError("Поля клиента прочитаны из строки неправильно.");
        }

        Client withoutMiddleName = new Client(
                "4;Петров;Пётр;;+79997654321;Россия;Казань;ул. Баумана, д. 1"
        );
        if (withoutMiddleName.getMiddleName() != null) {
            throw new AssertionError("Пустое отчество должно преобразовываться в null.");
        }

        Client maximumId = new Client(
                Long.MAX_VALUE + ";Петров;Пётр;;+79997654321;Россия;Казань;д. 1"
        );
        if (maximumId.getClientId() != Long.MAX_VALUE) {
            throw new AssertionError("Потеряна часть идентификатора типа long.");
        }

        String[] invalidData = {
                null,
                "",
                "1;Иванов",
                "1;Иванов;Иван;;+79991234567;Россия;Москва;д. 1;лишнее поле",
                "abc;Иванов;Иван;;+79991234567;Россия;Москва;д. 1",
                "9223372036854775808;Иванов;Иван;;+79991234567;Россия;Москва;д. 1",
                "0;Иванов;Иван;;+79991234567;Россия;Москва;д. 1",
                "-1;Иванов;Иван;;+79991234567;Россия;Москва;д. 1",
                ";Иванов;Иван;;+79991234567;Россия;Москва;д. 1",
                "1;;Иван;;+79991234567;Россия;Москва;д. 1",
                "1;Иванов; ;;+79991234567;Россия;Москва;д. 1",
                "1;Иванов;Иван; ;+79991234567;Россия;Москва;д. 1",
                "1;Иванов;Иван;;+7 (999) abc-45-67;Россия;Москва;д. 1",
                "1;Иванов;Иван;;+79991234567;;Москва;д. 1",
                "1;Иванов;Иван;;+79991234567;Россия;;д. 1",
                "1;Иванов;Иван;;+79991234567;Россия;Москва;",
                "1; Иванов;Иван;;+79991234567;Россия;Москва;д. 1"
        };

        int rejected = 0;
        for (String data : invalidData) {
            try {
                new Client(data);
            } catch (IllegalArgumentException e) {
                if (e.getMessage() == null || e.getMessage().isBlank()) {
                    throw new AssertionError("У ошибки должно быть понятное сообщение.");
                }
                rejected++;
                continue;
            }
            throw new AssertionError("Конструктор принял неправильную строку: " + data);
        }

        System.out.println("PASS: поля строки, пустое отчество и максимальный ID проверены; "
                + rejected + " неправильных строк отклонены.");
    }
}

