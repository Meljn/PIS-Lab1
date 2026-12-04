import org.snakeyaml.engine.v2.api.Dump;
import org.snakeyaml.engine.v2.api.DumpSettings;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;
import org.snakeyaml.engine.v2.common.FlowStyle;
import org.snakeyaml.engine.v2.exceptions.YamlEngineException;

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

public class ClientYamlRepository {
    private static final LoadSettings LOAD_SETTINGS = LoadSettings.builder().build();
    private static final DumpSettings DUMP_SETTINGS = DumpSettings.builder()
            .setDefaultFlowStyle(FlowStyle.BLOCK)
            .build();

    private final Path file;
    private List<Client> clients;

    public ClientYamlRepository(Path file) throws IOException {
        this.file = file.toAbsolutePath().normalize();
        clients = loadClients();
    }

    public List<Client> readAll() throws IOException {
        clients = loadClients();
        return clients.stream().map(Client::copy).toList();
    }

    public void writeAll() throws IOException {
        List<Map<String, Object>> rows = clients.stream().map(ClientYamlRepository::writeClient).toList();
        Path directory = Files.createDirectories(file.getParent());
        Path temporaryFile = Files.createTempFile(directory, "clients-", ".yaml.tmp");
        try {
            Files.writeString(temporaryFile, new Dump(DUMP_SETTINGS).dumpToString(rows));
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
            Object root = new Load(LOAD_SETTINGS).loadFromReader(reader);
            if (root == null) {
                return loaded;
            }
            if (!(root instanceof List<?> rows)) {
                throw new IOException("В файле должен быть YAML-список клиентов: " + file);
            }

            Set<Long> usedIds = new HashSet<>();
            for (Object element : rows) {
                if (element instanceof Map<?, ?> row) {
                    loaded.add(readClient(row, usedIds));
                }
            }
        } catch (NoSuchFileException e) {
            // С новым файлом начинаем с пустого списка. Файл появится при сохранении.
        } catch (YamlEngineException e) {
            throw new IOException("Не удалось прочитать YAML-файл: " + file, e);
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
                readText(row, "address")
        );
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
            return id > 0 && usedIds.add(id) ? Long.toString(id) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Записываем простые поля, чтобы YAML можно было читать и править вручную.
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
