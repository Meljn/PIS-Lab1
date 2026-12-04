import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class Main {
    public static void main(String[] args) throws IOException {
        Path source = args.length == 0 ? Path.of("data", "clients.yaml") : Path.of(args[0]);
        Path workingFile = Files.createTempFile("lab2-clients-", ".yaml");
        try {
            Files.copy(source, workingFile, StandardCopyOption.REPLACE_EXISTING);
            ClientYamlRepository repository = new ClientYamlRepository(workingFile);

            System.out.println("Загружено клиентов из YAML: " + repository.readAll().size());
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

            ClientYamlRepository reloaded = new ClientYamlRepository(workingFile);
            System.out.println("Город после замены и повторного чтения: " + reloaded.getById(newId).getCity());
            System.out.println("Клиентов после сохранения: " + reloaded.getCount());
        } finally {
            Files.deleteIfExists(workingFile);
        }
    }
}
