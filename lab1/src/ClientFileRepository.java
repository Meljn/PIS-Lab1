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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class ClientFileRepository implements ClientStore {
    private final Path file;
    private final ClientFileSerializer serializer;
    private List<Client> clients;

    public ClientFileRepository(Path file, ClientFileSerializer serializer) throws IOException {
        this.file = file.toAbsolutePath().normalize();
        this.serializer = Objects.requireNonNull(serializer, "Сериализатор должен быть указан.");
        clients = loadClients();
    }

    // Перечитывает файл. Если чтение завершилось ошибкой, список в памяти сохраняется.
    public List<Client> readAll() throws IOException {
        clients = loadClients();
        return snapshot();
    }

    List<Client> snapshot() {
        return clients.stream().map(Client::copy).toList();
    }

    // Сначала записываем весь список во временный файл, затем заменяем исходный.
    public void writeAll() throws IOException {
        writeClients(clients);
    }

    private void writeClients(List<Client> source) throws IOException {
        List<Map<String, Object>> rows =
                source.stream().map(ClientFileRepository::writeClient).toList();
        Path directory = Files.createDirectories(file.getParent());
        Path temporaryFile = Files.createTempFile(directory, "clients-", ".tmp");
        try {
            Files.writeString(temporaryFile, serializer.writeRows(rows));
            try {
                Files.move(
                        temporaryFile,
                        file,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    @Override
    public Client getById(long id) {
        int index = findIndexById(id);
        return index < 0 ? null : clients.get(index).copy();
    }

    @Override
    public List<ClientShort> getKNShortList(int pageNumber, int pageSize) {
        long start = pageOffset(pageNumber, pageSize);
        if (start >= clients.size()) {
            return List.of();
        }

        int end = (int) Math.min(start + pageSize, clients.size());
        return clients.subList((int) start, end).stream().map(ClientMapper::toShort).toList();
    }

    static long pageOffset(int pageNumber, int pageSize) {
        if (pageNumber < 1 || pageSize < 1) {
            throw new IllegalArgumentException(
                    "Номер и размер страницы должны быть положительными.");
        }
        return (long) (pageNumber - 1) * pageSize;
    }

    public void sortByLastName() {
        clients.sort(lastNameOrder(false));
    }

    static Comparator<Client> lastNameOrder(boolean descending) {
        Collator russianOrder = Collator.getInstance(Locale.forLanguageTag("ru-RU"));
        Comparator<String> byName = russianOrder::compare;
        if (descending) {
            byName = byName.reversed();
        }
        return Comparator.comparing(Client::getLastName, Comparator.nullsLast(byName));
    }

    @Override
    public long add(Client client) {
        return appendClient(clients, client);
    }

    @Override
    public ClientRepository select(String prefix, ClientSort sort) {
        return new ClientFileRepositoryDecorator(this, prefix, sort);
    }

    @Override
    public long addAndSave(Client client) throws IOException {
        List<Client> updated = new ArrayList<>(clients);
        long newId = appendClient(updated, client);
        writeClients(updated);
        clients = updated;
        return newId;
    }

    private static long appendClient(List<Client> target, Client client) {
        long maxId = target.stream().mapToLong(Client::getClientId).max().orElse(0);
        long newId = Math.incrementExact(maxId);
        target.add(copyWithId(client, newId));
        return newId;
    }

    @Override
    public boolean replaceById(long id, Client replacement) {
        int index = findIndexById(id);
        if (index < 0) {
            return false;
        }

        clients.set(index, copyWithId(replacement, id));
        return true;
    }

    @Override
    public boolean replaceAndSave(long id, Client replacement) throws IOException {
        int index = findIndexById(id);
        if (index < 0) {
            return false;
        }
        List<Client> updated = new ArrayList<>(clients);
        updated.set(index, copyWithId(replacement, id));
        writeClients(updated);
        clients = updated;
        return true;
    }

    @Override
    public boolean deleteById(long id) {
        int index = findIndexById(id);
        if (index < 0) {
            return false;
        }

        clients.remove(index);
        return true;
    }

    @Override
    public boolean deleteAndSave(long id) throws IOException {
        int index = findIndexById(id);
        if (index < 0) {
            return false;
        }
        List<Client> updated = new ArrayList<>(clients);
        updated.remove(index);
        writeClients(updated);
        clients = updated;
        return true;
    }

    @Override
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
            Set<Long> usedIds = new HashSet<>();
            for (Map<?, ?> row : serializer.readRows(reader)) {
                loaded.add(readClient(row, usedIds));
            }
        } catch (NoSuchFileException e) {
            // С новым файлом начинаем с пустого списка. Файл появится при сохранении.
        } catch (IOException e) {
            throw new IOException(
                    "Не удалось прочитать файл клиентов " + file + ". " + e.getMessage(), e);
        }
        return loaded;
    }

    private static Client readClient(Map<?, ?> row, Set<Long> usedIds) {
        return Client.fromImportedData(
                readId(row.get("clientId"), usedIds),
                readText(row, "lastName"),
                readText(row, "firstName"),
                readText(row, "middleName"),
                readText(row, "phone"),
                readText(row, "country"),
                readText(row, "city"),
                readText(row, "address"));
    }

    private static String readText(Map<?, ?> row, String name) {
        return row.get(name) instanceof String value ? value : null;
    }

    private static String readId(Object value, Set<Long> usedIds) {
        if (!(value instanceof String || value instanceof Number)) {
            return null;
        }

        try {
            long id = Long.parseLong(value.toString());
            // У повторной записи сохраняем поля клиента, освобождая её ID.
            return id > 0 && usedIds.add(id) ? Long.toString(id) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Map<String, Object> writeClient(Client client) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("clientId", client.getClientId());
        row.put("lastName", client.getLastName());
        row.put("firstName", client.getFirstName());
        row.put("middleName", client.getMiddleName());
        row.put("phone", client.getPhone());
        row.put("country", client.getCountry());
        row.put("city", client.getCity());
        row.put("address", client.getAddress());
        return row;
    }
}
