import java.util.Arrays;

public class ClientValidationTest {
    public static void main(String[] args) {
        Object[] valid = {
            1L,
            "Иванов",
            "Иван",
            "Иванович",
            "+79991234567",
            "Россия",
            "Москва",
            "ул. Пушкина, д. 10, кв. 5"
        };
        String[] fieldNames = {
            "clientId", "lastName", "firstName", "middleName",
            "phone", "country", "city", "address"
        };
        Object[][] invalidValues = {
            {0L, -1L, Long.MIN_VALUE},
            {null, "", " ", "123", "-", " Иванов", "Иванов ", "Иван--Петров", "А".repeat(101)},
            {null, "", "\t", "Иван1", "'", "А".repeat(101)},
            {"", " ", "123", "-", "А".repeat(101)},
            {
                null,
                "",
                "+7",
                "+0123456",
                "9991234567",
                "+7 (999) abc-45-67",
                "+1234567890123456",
                "+１２３４５６７"
            },
            {null, "", " \t\n", "\u2003", "А".repeat(101)},
            {null, "", "\n", "\u2003", "А".repeat(101)},
            {null, "", " \t", "\u2003", "А".repeat(251)}
        };

        int rejectedScenarios = 0;
        for (int field = 0; field < fieldNames.length; field++) {
            for (Object invalidValue : invalidValues[field]) {
                final int currentField = field;
                Object[] invalid = valid.clone();
                invalid[field] = invalidValue;
                expectRejected(() -> createClient(invalid), "constructor: " + fieldNames[field]);

                Client client = createClient(valid);
                Object[] before = snapshot(client);
                expectRejected(
                        () -> setField(client, currentField, invalidValue),
                        "setter: " + fieldNames[field]);
                if (!Arrays.equals(before, snapshot(client))) {
                    throw new AssertionError("Rejected setter changed state: " + fieldNames[field]);
                }
                rejectedScenarios++;
            }
        }

        Object[] boundary = {
            Long.MAX_VALUE,
            "А".repeat(100),
            "Б".repeat(100),
            "В".repeat(100),
            "+123456789012345",
            "Г".repeat(100),
            "Д".repeat(100),
            "Е".repeat(250)
        };
        Client boundaryClient = createClient(boundary);
        if (!Arrays.equals(boundary, snapshot(boundaryClient))) {
            throw new AssertionError("Valid boundary values were not preserved.");
        }

        Client changedClient = createClient(valid);
        for (int field = 0; field < boundary.length; field++) {
            setField(changedClient, field, boundary[field]);
        }
        if (!Arrays.equals(boundary, snapshot(changedClient))) {
            throw new AssertionError("Valid setters did not update the client.");
        }

        Client optionalNameClient =
                new Client(
                        2,
                        "O’Neill",
                        "Анна-Мария",
                        null,
                        "+1234567",
                        "Кот-д’Ивуар",
                        "8 Марта",
                        "д. 1");
        optionalNameClient.setMiddleName("Ивановна");
        optionalNameClient.setMiddleName(null);
        if (optionalNameClient.getMiddleName() != null) {
            throw new AssertionError("A missing middle name must be allowed.");
        }
        optionalNameClient.setFirstName("Jose\u0301");
        Client.validatePhone(optionalNameClient.getPhone());

        System.out.println(
                "PASS: "
                        + rejectedScenarios
                        + " invalid-input scenarios checked in constructor and setter;"
                        + " rejected updates preserved all fields;"
                        + " valid boundaries, setters and optional middle name checked.");
    }

    private static Client createClient(Object[] values) {
        return new Client(
                (Long) values[0],
                (String) values[1],
                (String) values[2],
                (String) values[3],
                (String) values[4],
                (String) values[5],
                (String) values[6],
                (String) values[7]);
    }

    private static Object[] snapshot(Client client) {
        return new Object[] {
            client.getClientId(), client.getLastName(), client.getFirstName(),
            client.getMiddleName(), client.getPhone(), client.getCountry(),
            client.getCity(), client.getAddress()
        };
    }

    private static void setField(Client client, int field, Object value) {
        switch (field) {
            case 0 -> client.setClientId((Long) value);
            case 1 -> client.setLastName((String) value);
            case 2 -> client.setFirstName((String) value);
            case 3 -> client.setMiddleName((String) value);
            case 4 -> client.setPhone((String) value);
            case 5 -> client.setCountry((String) value);
            case 6 -> client.setCity((String) value);
            case 7 -> client.setAddress((String) value);
            default -> throw new AssertionError("Unknown field: " + field);
        }
    }

    private static void expectRejected(Runnable operation, String context) {
        try {
            operation.run();
        } catch (IllegalArgumentException expected) {
            if (expected.getMessage() == null || expected.getMessage().isBlank()) {
                throw new AssertionError("Missing validation message: " + context);
            }
            return;
        }
        throw new AssertionError("Invalid input was accepted: " + context);
    }
}
