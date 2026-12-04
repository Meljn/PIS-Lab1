public class ClientImportTest {
    public static void main(String[] args) {
        Client incomplete =
                Client.fromImportedData(
                        "ошибка", "Петров", "123", "Иванович", "abc", " ", "Казань", null);
        check(incomplete.getClientId() == 0, "Некорректный ID должен остаться незаполненным.");
        check(
                incomplete.getFirstName() == null
                        && incomplete.getPhone() == null
                        && incomplete.getCountry() == null
                        && incomplete.getAddress() == null,
                "Некорректные и пустые поля должны стать null.");
        check(
                "Петров".equals(incomplete.getLastName())
                        && "Иванович".equals(incomplete.getMiddleName())
                        && "Казань".equals(incomplete.getCity()),
                "Ошибки не должны влиять на соседние поля.");
        check(
                incomplete.toString().contains("ID: не указано"),
                "Пустой ID должен быть понятен при выводе.");
        check(
                ClientMapper.toShort(incomplete).toString().equals("Петров И., телефон не указан"),
                "Маппер должен обработать отсутствующие имя и телефон.");

        Client empty = Client.fromImportedData(null, null, null, null, null, null, null, null);
        Client alsoEmpty = Client.fromImportedData("-1", "", "", "", "", "", "", "");
        check(
                empty.equals(alsoEmpty) && empty.hashCode() == alsoEmpty.hashCode(),
                "Сравнение и хеширование должны работать даже при пустых полях.");
        check(
                ClientMapper.toShort(empty).toString().equals("имя не указано, телефон не указан"),
                "Полностью пустая запись должна иметь краткое представление.");

        Client complete =
                Client.fromImportedData(
                        "5",
                        "Иванов",
                        "Андрей",
                        null,
                        "8 (999) 123-45-67",
                        "Россия",
                        "Москва",
                        "д. 1");
        Client strictClient = new Client("5;Иванов;Андрей;;+79991234567;Россия;Москва;д. 1");
        check(
                complete.equals(strictClient),
                "Корректные поля должны сохраняться и нормализоваться.");

        incomplete.setClientId(9);
        incomplete.setFirstName("Пётр");
        check(
                incomplete.getClientId() == 9 && "Пётр".equals(incomplete.getFirstName()),
                "Незаполненные поля можно заполнить позже.");

        System.out.println(
                "PASS: загрузка неполных клиентов, равенство, вывод и заполнение полей.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
