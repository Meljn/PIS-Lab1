import java.util.Objects;

public class Client {
    // Части имени разделяются пробелом, дефисом или апострофом.
    private static final String NAME_PATTERN =
            "\\p{L}[\\p{L}\\p{M}]*([ '\\-’]\\p{L}[\\p{L}\\p{M}]*)*";

    private long clientId;
    private String lastName;
    private String firstName;
    private String middleName;
    private String phone;
    private String country;
    private String city;
    private String address;

    private Client() {}

    Client copy() {
        Client copy = new Client();
        copy.clientId = clientId;
        copy.lastName = lastName;
        copy.firstName = firstName;
        copy.middleName = middleName;
        copy.phone = phone;
        copy.country = country;
        copy.city = city;
        copy.address = address;
        return copy;
    }

    public Client(
            long clientId,
            String lastName,
            String firstName,
            String middleName,
            String phone,
            String country,
            String city,
            String address) {
        validateClientId(clientId);
        setDetails(lastName, firstName, middleName, phone, country, city, address);
        this.clientId = clientId;
    }

    static Client createDraft(
            String lastName,
            String firstName,
            String middleName,
            String phone,
            String country,
            String city,
            String address) {
        Client client = new Client();
        client.setDetails(lastName, firstName, middleName, phone, country, city, address);
        return client;
    }

    private void setDetails(
            String lastName,
            String firstName,
            String middleName,
            String phone,
            String country,
            String city,
            String address) {
        validateLastName(lastName);
        validateFirstName(firstName);
        validateMiddleName(middleName);
        String normalizedPhone = normalizePhone(phone);
        validateCountry(country);
        validateCity(city);
        validateAddress(address);

        this.lastName = lastName;
        this.firstName = firstName;
        this.middleName = middleName;
        this.phone = normalizedPhone;
        this.country = country;
        this.city = city;
        this.address = address;
    }

    // Формат: id;фамилия;имя;отчество;телефон;страна;город;адрес.
    // Без отчества поле оставляем пустым. Символ ; внутри значений не используется.
    public Client(String data) {
        this(splitClientData(data));
    }

    // При загрузке неполных данных каждое поле проверяется отдельно.
    // Пустой ID хранится как 0, пустые текстовые поля — как null.
    public static Client fromImportedData(
            String clientId,
            String lastName,
            String firstName,
            String middleName,
            String phone,
            String country,
            String city,
            String address) {
        Client client = new Client();
        setImportedField(() -> client.setClientId(parseClientId(clientId)));
        setImportedField(() -> client.setLastName(lastName));
        setImportedField(() -> client.setFirstName(firstName));
        setImportedField(() -> client.setMiddleName(middleName));
        setImportedField(() -> client.setPhone(phone));
        setImportedField(() -> client.setCountry(country));
        setImportedField(() -> client.setCity(city));
        setImportedField(() -> client.setAddress(address));
        return client;
    }

    private static void setImportedField(Runnable setter) {
        try {
            setter.run();
        } catch (IllegalArgumentException ignored) {
            // Сеттер проверяет значение до присваивания, поэтому поле остаётся пустым.
        }
    }

    private Client(String[] parts) {
        this(
                parseClientId(parts[0]),
                parts[1],
                parts[2],
                parts[3].isEmpty() ? null : parts[3],
                parts[4],
                parts[5],
                parts[6],
                parts[7]);
    }

    private static String[] splitClientData(String data) {
        if (data == null) {
            throw new IllegalArgumentException("Строка с данными клиента не должна быть null.");
        }

        // -1 сохраняет пустое последнее поле, чтобы проверить отсутствие адреса.
        String[] parts = data.split(";", -1);
        if (parts.length != 8) {
            throw new IllegalArgumentException(
                    "В строке должно быть 8 полей, разделённых точкой с запятой.");
        }
        return parts;
    }

    private static long parseClientId(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "ID в строке должен быть целым числом в диапазоне long.", e);
        }
    }

    public long getClientId() {
        return clientId;
    }

    public void setClientId(long clientId) {
        validateClientId(clientId);
        this.clientId = clientId;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        validateLastName(lastName);
        this.lastName = lastName;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        validateFirstName(firstName);
        this.firstName = firstName;
    }

    public String getMiddleName() {
        return middleName;
    }

    public void setMiddleName(String middleName) {
        validateMiddleName(middleName);
        this.middleName = middleName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = normalizePhone(phone);
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        validateCountry(country);
        this.country = country;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        validateCity(city);
        this.city = city;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        validateAddress(address);
        this.address = address;
    }

    @Override
    public String toString() {
        return "ID: "
                + (clientId == 0 ? "не указано" : Long.toString(clientId))
                + "\nФамилия: "
                + displayValue(lastName)
                + "\nИмя: "
                + displayValue(firstName)
                + "\nОтчество: "
                + displayValue(middleName)
                + "\nТелефон: "
                + displayValue(phone)
                + "\nСтрана: "
                + displayValue(country)
                + "\nГород: "
                + displayValue(city)
                + "\nАдрес: "
                + displayValue(address);
    }

    public String toShortString() {
        return displayValue(lastName)
                + " "
                + displayValue(firstName)
                + ", телефон: "
                + displayValue(phone);
    }

    private static String displayValue(String value) {
        return value == null ? "не указано" : value;
    }

    // Клиенты равны, если совпадают значения всех полей.
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }

        Client other = (Client) obj;
        return clientId == other.clientId
                && Objects.equals(lastName, other.lastName)
                && Objects.equals(firstName, other.firstName)
                && Objects.equals(middleName, other.middleName)
                && Objects.equals(phone, other.phone)
                && Objects.equals(country, other.country)
                && Objects.equals(city, other.city)
                && Objects.equals(address, other.address);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                clientId, lastName, firstName, middleName, phone, country, city, address);
    }

    public static void validateClientId(long clientId) {
        if (clientId <= 0) {
            throw new IllegalArgumentException("Идентификатор клиента должен быть положительным.");
        }
    }

    public static void validateLastName(String lastName) {
        validateName(lastName, "Фамилия");
    }

    public static void validateFirstName(String firstName) {
        validateName(firstName, "Имя");
    }

    public static void validateMiddleName(String middleName) {
        // Отчества может не быть.
        if (middleName != null) {
            validateName(middleName, "Отчество");
        }
    }

    public static void validatePhone(String phone) {
        normalizePhone(phone);
    }

    public static void validateCountry(String country) {
        validateText(country, "Страна", 100);
    }

    public static void validateCity(String city) {
        validateText(city, "Город", 100);
    }

    public static void validateAddress(String address) {
        validateText(address, "Адрес", 250);
    }

    private static String normalizePhone(String phone) {
        if (phone == null) {
            throw new IllegalArgumentException("Телефон не должен быть null.");
        }

        // Убираем пробелы, скобки и дефисы, оставляя остальные символы для проверки.
        String normalized = phone.replaceAll("[\\s()\\-]", "");

        // Номера из 11 цифр на 8 или 7 без плюса приводим к +7.
        if (normalized.matches("[78][0-9]{10}")) {
            normalized = "+7" + normalized.substring(1);
        }

        if (!normalized.matches("\\+[1-9][0-9]{6,14}")) {
            throw new IllegalArgumentException(
                    "Телефон должен содержать + и от 7 до 15 цифр, первая цифра не должна быть нулём. Допустимы пробелы, скобки и дефисы.");
        }
        return normalized;
    }

    private static void validateText(String value, String fieldName, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Поле \"" + fieldName + "\" не заполнено.");
        }

        // Учитываем символы Unicode при подсчёте длины.
        if (value.codePointCount(0, value.length()) > maxLength) {
            throw new IllegalArgumentException(
                    "Поле \""
                            + fieldName
                            + "\" не должно быть длиннее "
                            + maxLength
                            + " символов.");
        }
    }

    private static void validateName(String value, String fieldName) {
        validateText(value, fieldName, 100);

        if (!value.matches(NAME_PATTERN)) {
            throw new IllegalArgumentException(
                    "В поле \""
                            + fieldName
                            + "\" допустимы буквы, а между частями — пробел, дефис или апостроф.");
        }
    }
}
