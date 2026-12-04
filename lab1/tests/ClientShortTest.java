public class ClientShortTest {
    public static void main(String[] args) {
        ClientShort readyData = new ClientShort("Иванов", "А. И.", "+79991234567");
        check(
                readyData.getLastName().equals("Иванов")
                        && readyData.getInitials().equals("А. И.")
                        && readyData.getPhone().equals("+79991234567"),
                "ClientShort должен хранить готовые данные без преобразований.");
        check(
                readyData.toString().equals("Иванов А. И., +79991234567"),
                "Краткую версию можно создать без объекта Client.");

        Client client =
                new Client(
                        "1;Иванов;Андрей;Иванович;+79991234567;Россия;Москва;ул. Пушкина, д. 10");
        ClientShort shortClient = ClientMapper.toShort(client);

        check(shortClient.getLastName().equals("Иванов"), "Фамилия должна сохраниться.");
        check(shortClient.getInitials().equals("А. И."), "Имя и отчество должны стать инициалами.");
        check(shortClient.getPhone().equals("+79991234567"), "Телефон должен сохраниться.");
        check(
                shortClient.toString().equals("Иванов А. И., +79991234567"),
                "Краткие данные должны выводиться одной строкой.");

        Client withoutMiddleName =
                new Client("2;Петров;Пётр;;+79997654321;Россия;Казань;ул. Баумана, д. 1");
        ClientShort shortWithoutMiddleName = ClientMapper.toShort(withoutMiddleName);
        check(
                shortWithoutMiddleName.getInitials().equals("П."),
                "Без отчества должен остаться только инициал имени.");
        check(
                shortWithoutMiddleName.toString().equals("Петров П., +79997654321"),
                "Без отчества не должно быть лишних пробелов или null в выводе.");

        client.setLastName("Сидоров");
        client.setFirstName("Сергей");
        client.setMiddleName(null);
        client.setPhone("+79990000000");
        check(
                shortClient.toString().equals("Иванов А. И., +79991234567"),
                "Изменение исходного клиента не должно менять готовую краткую версию.");
        ClientShort updatedShortClient = ClientMapper.toShort(client);
        check(
                updatedShortClient.toString().equals("Сидоров С., +79990000000"),
                "Новая краткая версия должна использовать текущие данные клиента.");

        Client unicodeClient =
                new Client(
                        3,
                        "Иванов",
                        "\uD801\uDC00",
                        "\uD801\uDC01",
                        "+79991234567",
                        "Россия",
                        "Москва",
                        "д. 1");
        check(
                ClientMapper.toShort(unicodeClient)
                        .getInitials()
                        .equals("\uD801\uDC00. \uD801\uDC01."),
                "Буквы вне основной плоскости Unicode должны сохраняться целиком.");

        boolean nullRejected = false;
        try {
            ClientMapper.toShort(null);
        } catch (IllegalArgumentException e) {
            nullRejected = true;
            check(
                    e.getMessage() != null && !e.getMessage().isBlank(),
                    "Ошибка должна содержать понятное сообщение.");
        }
        check(nullRejected, "Нельзя создать краткую версию отсутствующего клиента.");

        System.out.println(
                "PASS: DTO с готовыми данными, маппер, инициалы, отсутствие отчества, вывод,"
                        + " независимость от исходного клиента, Unicode и проверка null.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
