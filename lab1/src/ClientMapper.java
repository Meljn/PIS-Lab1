public class ClientMapper {
    // Создаём краткую версию из текущих данных клиента.
    public static ClientShort toShort(Client client) {
        if (client == null) {
            throw new IllegalArgumentException("Клиент не должен быть null.");
        }

        String initials =
                (getInitial(client.getFirstName()) + " " + getInitial(client.getMiddleName()))
                        .trim();

        return new ClientShort(
                client.getClientId(), client.getLastName(), initials, client.getPhone());
    }

    private static String getInitial(String name) {
        if (name == null) {
            return "";
        }
        // Находим конец первой буквы с учётом Unicode.
        int end = name.offsetByCodePoints(0, 1);
        return name.substring(0, end) + ".";
    }
}
