import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ClientYamlRepositoryTest {
    public static void main(String[] args) throws IOException {
        Path file = Files.createTempFile("client-yaml-test-", ".yaml");
        try {
            ClientFileSerializer serializer = new ClientYamlSerializer();
            check(
                    new ClientFileRepository(file, serializer).getCount() == 0,
                    "Пустой файл даёт пустой список.");
            String originalYaml =
                    """
                    - clientId: 7
                      lastName: Сидоров
                      firstName: Сергей
                      phone: '8 (999) 123-45-67'
                    - clientId: 12
                      lastName: Орлова
                      firstName: 123
                      phone:
                        number: '+79991234567'
                      city: Омск
                    - clientId: 3
                      lastName: Иванов
                      firstName: Иван
                    - clientId: 12
                      lastName: Петров
                    - {}
                    - null
                    """;
            Files.writeString(file, originalYaml);

            ClientFileRepository repository = new ClientFileRepository(file, serializer);
            List<Client> loaded = repository.readAll();
            check(
                    loaded.size() == 5 && loaded.get(3).getClientId() == 0,
                    "Объекты с пустыми полями и повторным ID должны загрузиться.");
            Client incomplete = repository.getById(12);
            check(
                    incomplete.getFirstName() == null
                            && incomplete.getPhone() == null
                            && "Омск".equals(incomplete.getCity()),
                    "Неверные типы должны очистить только соответствующие поля.");
            check(
                    "+79991234567".equals(repository.getById(7).getPhone()),
                    "Телефон нормализуется.");

            repository.sortByLastName();
            List<String> secondPage =
                    repository.getKNShortList(2, 2).stream().map(ClientShort::getLastName).toList();
            check(
                    secondPage.equals(List.of("Петров", "Сидоров")),
                    "Страницы учитывают сортировку.");
            check(
                    repository.getKNShortList(3, 2).get(0).getLastName() == null,
                    "Клиент без фамилии должен попасть в конец списка.");

            Client complete = repository.getById(7);
            long newId = repository.add(complete);
            check(newId == 13 && complete.getClientId() == 7, "Добавление выдаёт новый ID.");
            complete.setCity("Казань");
            check(
                    repository.replaceById(12, complete) && repository.deleteById(3),
                    "Замена и удаление должны находить запись по ID.");
            check(
                    Files.readString(file).equals(originalYaml),
                    "Файл меняется при явном сохранении.");
            repository.writeAll();

            ClientFileRepository reloaded = new ClientFileRepository(file, serializer);
            check(
                    reloaded.getCount() == 5
                            && reloaded.getById(3) == null
                            && "Казань".equals(reloaded.getById(12).getCity())
                            && "+79991234567".equals(reloaded.getById(newId).getPhone()),
                    "Запись и повторное чтение должны сохранить изменения и формат телефона.");
            check(
                    reloaded.getKNShortList(1, 10).get(3).getLastName() == null,
                    "Пустая запись и сохранённый порядок должны пережить запись в YAML.");

            Files.writeString(file, "- clientId: [7\n");
            try {
                reloaded.readAll();
                throw new AssertionError("Повреждённый YAML должен вызывать ошибку чтения.");
            } catch (IOException expected) {
                check(
                        reloaded.getCount() == 5,
                        "Ошибка чтения не должна затирать список в памяти.");
            }
        } finally {
            Files.deleteIfExists(file);
        }

        System.out.println(
                "PASS: чтение YAML, неполные записи, ID, страницы, сортировка, изменения и сохранение.");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
