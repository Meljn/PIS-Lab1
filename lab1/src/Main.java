import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public class Main {
    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            demonstrate(Path.of("data", "clients.json"), new ClientJsonSerializer());
            demonstrate(Path.of("data", "clients.yaml"), new ClientYamlSerializer());
            return;
        }

        Path source = Path.of(args[0]);
        String fileName = source.getFileName().toString().toLowerCase(Locale.ROOT);
        ClientFileSerializer serializer = fileName.endsWith(".json")
                ? new ClientJsonSerializer() : new ClientYamlSerializer();
        demonstrate(source, serializer);
    }

    private static void demonstrate(Path source, ClientFileSerializer serializer) throws IOException {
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
            repository.getKNShortList(2, 2).forEach(System.out::println);

            Client newClient = Client.fromImportedData(null, "Орлова", "Елена", null,
                    "+79995555555", "Россия", "Москва", null);
            long newId = repository.add(newClient);
            System.out.println("\nДобавлен клиент с ID " + newId);

            newClient.setCity("Санкт-Петербург");
            repository.replaceById(newId, newClient);
            System.out.println("Клиент с ID 1 удалён: " + repository.deleteById(1));
            repository.writeAll();

            ClientFileRepository reloaded = new ClientFileRepository(workingFile, serializer);
            System.out.println("Город после замены и повторного чтения: " + reloaded.getById(newId).getCity());
            System.out.println("Клиентов после сохранения: " + reloaded.getCount());
        } finally {
            Files.deleteIfExists(workingFile);
        }
    }
}
