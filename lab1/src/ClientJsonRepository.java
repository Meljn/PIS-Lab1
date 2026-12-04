import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class ClientJsonRepository {
    private static final Gson JSON = new GsonBuilder()
            .setStrictness(Strictness.STRICT)
            .setPrettyPrinting()
            .serializeNulls()
            .create();

    private final Path file;
    private List<Client> clients;

    public ClientJsonRepository(Path file) throws IOException {
        this.file = file.toAbsolutePath().normalize();
        clients = loadClients();
    }

    // Перечитывает файл. Если чтение завершилось ошибкой, список в памяти сохраняется.
    public List<Client> readAll() throws IOException {
        clients = loadClients();
        return clients.stream().map(Client::copy).toList();
    }

    // Сначала записываем весь список во временный файл, затем заменяем исходный.
    public void writeAll() throws IOException {
        Path directory = Files.createDirectories(file.getParent());
        Path temporaryFile = Files.createTempFile(directory, "clients-", ".json.tmp");
        try {
            Files.writeString(temporaryFile, JSON.toJson(clients));
            try {
                Files.move(temporaryFile, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    public Client getById(long id) {
        int index = findIndexById(id);
        return index < 0 ? null : clients.get(index).copy();
    }

    public List<ClientShort> getKNShortList(int pageNumber, int pageSize) {
        if (pageNumber < 1 || pageSize < 1) {
            throw new IllegalArgumentException("Номер и размер страницы должны быть положительными.");
        }

        long start = (long) (pageNumber - 1) * pageSize;
        if (start >= clients.size()) {
            return List.of();
        }

        int end = (int) Math.min(start + pageSize, clients.size());
        return clients.subList((int) start, end).stream().map(ClientMapper::toShort).toList();
    }

    public void sortByLastName() {
        Collator russianOrder = Collator.getInstance(Locale.forLanguageTag("ru-RU"));
        clients.sort(Comparator.comparing(Client::getLastName, Comparator.nullsLast(russianOrder)));
    }

    public long add(Client client) {
        long maxId = clients.stream().mapToLong(Client::getClientId).max().orElse(0);
        long newId = Math.incrementExact(maxId);
        clients.add(copyWithId(client, newId));
        return newId;
    }

    public boolean replaceById(long id, Client replacement) {
        int index = findIndexById(id);
        if (index < 0) {
            return false;
        }

        clients.set(index, copyWithId(replacement, id));
        return true;
    }

    public boolean deleteById(long id) {
        int index = findIndexById(id);
        if (index < 0) {
            return false;
        }

        clients.remove(index);
        return true;
    }

    public int getCount() {
        return clients.size();
    }

    private int findIndexById(long id) {
        if (id <= 0) {
            return -1;
        }
        for (int i = 0; i < clients.size(); i++) {
            if (clients.get(i).getClientId() == id) {
                return i;
            }
        }
        return -1;
    }

    private static Client copyWithId(Client client, long id) {
        Client copy = Objects.requireNonNull(client, "Клиент должен быть указан.").copy();
        copy.setClientId(id);
        return copy;
    }

    private List<Client> loadClients() throws IOException {
        List<Client> loaded = new ArrayList<>();
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonElement root = JSON.fromJson(reader, JsonElement.class);
            if (root == null) {
                return loaded;
            }
            if (!root.isJsonArray()) {
                throw new IOException("В файле должен быть JSON-массив клиентов: " + file);
            }

            Set<Long> usedIds = new HashSet<>();
            for (JsonElement element : root.getAsJsonArray()) {
                if (element.isJsonObject()) {
                    loaded.add(readClient(element.getAsJsonObject(), usedIds));
                }
            }
        } catch (NoSuchFileException e) {
            // С новым файлом начинаем с пустого списка. Файл появится при сохранении.
        } catch (JsonParseException e) {
            throw new IOException("Не удалось прочитать JSON-файл: " + file, e);
        }
        return loaded;
    }

    private static Client readClient(JsonObject row, Set<Long> usedIds) {
        return Client.fromImportedData(
                readId(row.get("clientId"), usedIds),
                readText(row, "lastName"),
                readText(row, "firstName"),
                readText(row, "middleName"),
                readText(row, "phone"),
                readText(row, "country"),
                readText(row, "city"),
                readText(row, "address")
        );
    }

    private static String readText(JsonObject row, String name) {
        JsonElement value = row.get(name);
        if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            return value.getAsString();
        }
        return null;
    }

    private static String readId(JsonElement value, Set<Long> usedIds) {
        if (value == null || !value.isJsonPrimitive()) {
            return null;
        }

        try {
            long id = Long.parseLong(value.getAsString());
            // У повторной записи сохраняем поля клиента, освобождая её ID.
            return id > 0 && usedIds.add(id) ? Long.toString(id) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
