import java.util.HashSet;

public class ClientDisplayAndEqualityTest {
    public static void main(String[] args) {
        String data = "1;Иванов;Иван;Иванович;+79991234567;Россия;Москва;ул. Пушкина, д. 10";
        Client client =
                new Client(
                        1,
                        "Иванов",
                        "Иван",
                        "Иванович",
                        "+79991234567",
                        "Россия",
                        "Москва",
                        "ул. Пушкина, д. 10");
        Client sameClient = new Client(data);
        Client thirdClient = new Client(data);

        check(client != sameClient, "Пример должен создавать два разных объекта.");
        check(client.equals(client), "Объект должен быть равен самому себе.");
        check(
                client.equals(sameClient) && sameClient.equals(client),
                "Одинаковые данные должны давать равенство в обе стороны.");
        check(
                sameClient.equals(thirdClient) && client.equals(thirdClient),
                "Равенство должно быть транзитивным.");
        check(!client.equals(null), "Клиент не равен null.");
        check(!client.equals(data), "Клиент не равен объекту другого класса.");
        check(
                client.hashCode() == sameClient.hashCode(),
                "У равных клиентов должны совпадать хеш-коды.");

        HashSet<Client> clients = new HashSet<>();
        clients.add(client);
        clients.add(sameClient);
        check(clients.size() == 1, "HashSet должен распознавать равных клиентов.");

        String[] differentData = {
            "2;Иванов;Иван;Иванович;+79991234567;Россия;Москва;ул. Пушкина, д. 10",
            "1;Петров;Иван;Иванович;+79991234567;Россия;Москва;ул. Пушкина, д. 10",
            "1;Иванов;Андрей;Иванович;+79991234567;Россия;Москва;ул. Пушкина, д. 10",
            "1;Иванов;Иван;Петрович;+79991234567;Россия;Москва;ул. Пушкина, д. 10",
            "1;Иванов;Иван;Иванович;+79990000000;Россия;Москва;ул. Пушкина, д. 10",
            "1;Иванов;Иван;Иванович;+79991234567;Беларусь;Москва;ул. Пушкина, д. 10",
            "1;Иванов;Иван;Иванович;+79991234567;Россия;Казань;ул. Пушкина, д. 10",
            "1;Иванов;Иван;Иванович;+79991234567;Россия;Москва;ул. Лесная, д. 1"
        };
        for (int i = 0; i < differentData.length; i++) {
            Client differentClient = new Client(differentData[i]);
            check(
                    !client.equals(differentClient) && !differentClient.equals(client),
                    "Различие поля " + i + " должно влиять на равенство.");
        }

        sameClient.setPhone("+79990000000");
        check(!client.equals(sameClient), "Изменение данных должно влиять на равенство.");
        sameClient.setPhone(client.getPhone());
        check(client.equals(sameClient), "Восстановление данных должно вернуть равенство.");

        Client withoutMiddleName =
                new Client("1;Иванов;Иван;;+79991234567;Россия;Москва;ул. Пушкина, д. 10");
        Client sameWithoutMiddleName =
                new Client("1;Иванов;Иван;;+79991234567;Россия;Москва;ул. Пушкина, д. 10");
        check(
                withoutMiddleName.equals(sameWithoutMiddleName),
                "Два отсутствующих отчества не должны мешать равенству.");
        check(
                withoutMiddleName.hashCode() == sameWithoutMiddleName.hashCode(),
                "Хеш-код должен учитывать возможность отсутствия отчества.");
        check(
                !client.equals(withoutMiddleName) && !withoutMiddleName.equals(client),
                "Наличие и отсутствие отчества должны различаться.");

        String full = client.toString();
        String[] fullFields = {
            "ID: 1",
            "Фамилия: Иванов",
            "Имя: Иван",
            "Отчество: Иванович",
            "Телефон: +79991234567",
            "Страна: Россия",
            "Город: Москва",
            "Адрес: ул. Пушкина, д. 10"
        };
        for (String field : fullFields) {
            check(full.contains(field), "В полной версии отсутствует поле: " + field);
        }
        check(
                withoutMiddleName.toString().contains("Отчество: не указано"),
                "Отсутствующее отчество должно выводиться понятно.");
        check(
                client.toShortString().equals("Иванов Иван, телефон: +79991234567"),
                "Краткая версия должна содержать фамилию, имя и телефон.");
        check(
                withoutMiddleName.toShortString().equals(client.toShortString()),
                "Отсутствующее отчество не должно влиять на краткую версию.");

        System.out.println(
                "PASS: полный и краткий вывод; равенство по всем 8 полям;"
                        + " свойства equals, hashCode, HashSet и отсутствие отчества.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
