import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.Locale;

public class Main {
    private static final String DEMO_LAST_NAME_PREFIX = "С";

    public static void main(String[] args) throws IOException, SQLException {
        if (args.length == 0) {
            demonstrate(Path.of("data", "clients.json"), new ClientJsonSerializer());
            demonstrate(Path.of("data", "clients.yaml"), new ClientYamlSerializer());
            return;
        }
        if (args[0].equals("db")) {
            demonstrateDatabase();
            return;
        }
        if (args[0].equals("web")) {
            int port = args.length > 1 ? Integer.parseInt(args[1]) : 8080;
            ClientWebApp.start(port);
            return;
        }
        if (args[0].equals("agency")) {
            int port = args.length > 1 ? Integer.parseInt(args[1]) : 8081;
            AgencyWebApp.start(port);
            return;
        }

        Path source = Path.of(args[0]);
        String fileName = source.getFileName().toString().toLowerCase(Locale.ROOT);
        ClientFileSerializer serializer =
                fileName.endsWith(".json")
                        ? new ClientJsonSerializer()
                        : new ClientYamlSerializer();
        demonstrate(source, serializer);
    }

    private static void demonstrateDatabase() {
        String url = System.getenv("LAB2_DB_URL");
        String user = System.getenv("LAB2_DB_USER");
        String password = System.getenv("LAB2_DB_PASSWORD");
        if (url == null || url.isBlank() || user == null || user.isBlank()) {
            throw new IllegalArgumentException(
                    "Для запуска Main db укажите LAB2_DB_URL и LAB2_DB_USER.");
        }

        DatabaseConnectionManager.INSTANCE.initialize(url, user, password);
        ClientDbRepositoryAdapter repository =
                new ClientDbRepositoryAdapter(new ClientDbRepository());
        System.out.println("Клиентов в PostgreSQL: " + repository.getCount());
        System.out.println("Первая страница:");
        printShortPage(repository, 1, 5);

        ClientRepository filtered =
                new ClientDbRepositoryDecorator(
                        repository, DEMO_LAST_NAME_PREFIX, ClientSort.LAST_NAME_DESC);
        demonstrateFilteredPage(filtered);
    }

    private static void demonstrate(Path source, ClientFileSerializer serializer)
            throws IOException {
        System.out.println("\nФайл: " + source.getFileName());
        Path workingFile = Files.createTempFile("lab2-clients-", ".tmp");
        try {
            Files.copy(source, workingFile, StandardCopyOption.REPLACE_EXISTING);
            ClientFileRepository repository = new ClientFileRepository(workingFile, serializer);

            System.out.println("Загружено клиентов: " + repository.getCount());
            System.out.println("\nКлиент с ID 2:");
            System.out.println(repository.getById(2));

            repository.sortByLastName();
            System.out.println("\nВторая страница по два клиента:");
            printShortPage(repository, 2, 2);

            ClientRepository filtered =
                    new ClientFileRepositoryDecorator(
                            repository, DEMO_LAST_NAME_PREFIX, ClientSort.LAST_NAME_DESC);
            demonstrateFilteredPage(filtered);

            Client newClient =
                    Client.fromImportedData(
                            null,
                            "Орлова",
                            "Елена",
                            null,
                            "+79995555555",
                            "Россия",
                            "Москва",
                            null);
            long newId = repository.add(newClient);
            System.out.println("\nДобавлен клиент с ID " + newId);

            newClient.setCity("Санкт-Петербург");
            repository.replaceById(newId, newClient);
            System.out.println("Клиент с ID 1 удалён: " + repository.deleteById(1));
            repository.writeAll();

            ClientFileRepository reloaded = new ClientFileRepository(workingFile, serializer);
            System.out.println(
                    "Город после замены и повторного чтения: " + reloaded.getById(newId).getCity());
            System.out.println("Клиентов после сохранения: " + reloaded.getCount());
        } finally {
            Files.deleteIfExists(workingFile);
        }
    }

    private static void demonstrateFilteredPage(ClientRepository filtered) {
        System.out.println(
                "\nКлиентов с фамилией на «" + DEMO_LAST_NAME_PREFIX + "»: " + filtered.getCount());
        System.out.println("Первая страница по убыванию фамилии:");
        printShortPage(filtered, 1, 5);
    }

    private static void printShortPage(ClientRepository repository, int pageNumber, int pageSize) {
        repository.getKNShortList(pageNumber, pageSize).forEach(System.out::println);
    }
}
