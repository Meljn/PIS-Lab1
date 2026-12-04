import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ClientJsonRepositoryTest {
    public static void main(String[] args) throws IOException {
        Path file = Files.createTempFile("client-json-test-", ".json");
        try {
            ClientFileSerializer serializer = new ClientJsonSerializer();
            check(
                    new ClientFileRepository(file, serializer).getCount() == 0,
                    "Пустой файл даёт пустой список.");
            String originalJson =
                    """
                    [
                      {"clientId":7,"lastName":"Сидоров","firstName":"Сергей","phone":"8 (999) 123-45-67"},
                      {"clientId":12,"lastName":"Орлова","firstName":123,"phone":{"number":"123"},"city":"Омск"},
                      {"clientId":3,"lastName":"Иванов","firstName":"Иван"},
                      {"clientId":12,"lastName":"Петров"},
                      {},
                      null,
                      {"clientId":"ошибка","lastName":"Андреев"}
                    ]
                    """;
            Files.writeString(file, originalJson);

            ClientFileRepository repository = new ClientFileRepository(file, serializer);
            List<Client> loaded = repository.readAll();
            check(loaded.size() == 6, "Все JSON-объекты должны загрузиться, включая пустой.");
            check(
                    loaded.get(3).getClientId() == 0
                            && loaded.get(4).getClientId() == 0
                            && loaded.get(5).getClientId() == 0
                            && repository.getById(0) == null,
                    "Пустой, повторный и неверный ID должны считаться неприсвоенными.");
            check(
                    repository.getById(12).getFirstName() == null
                            && repository.getById(12).getPhone() == null
                            && "Омск".equals(repository.getById(12).getCity()),
                    "Ошибки типов должны очистить только соответствующие поля.");
            check(
                    "+79991234567".equals(repository.getById(7).getPhone()),
                    "Телефон нормализуется.");
            loaded.get(0).setLastName("Копия");
            check(
                    "Сидоров".equals(repository.getById(7).getLastName()),
                    "Изменение результата чтения не должно изменить репозиторий.");

            repository.sortByLastName();
            check(
                    lastNames(repository.getKNShortList(1, 2)).equals(List.of("Андреев", "Иванов")),
                    "Сортировка должна работать до формирования страницы.");
            check(
                    lastNames(repository.getKNShortList(2, 2)).equals(List.of("Орлова", "Петров")),
                    "Вторая страница должна содержать следующие две записи.");
            check(
                    repository.getKNShortList(1, 4).size() == 4
                            && repository.getKNShortList(2, 4).size() == 2,
                    "Последняя страница может быть неполной.");
            check(
                    repository.getKNShortList(3, 2).get(1).getLastName() == null,
                    "Незаполненная фамилия должна быть в конце списка.");
            check(
                    repository.getKNShortList(Integer.MAX_VALUE, Integer.MAX_VALUE).isEmpty(),
                    "Страница вне списка должна быть пустой даже при больших параметрах.");

            Client draft = repository.getById(7);
            long newId = repository.add(draft);
            check(
                    newId == 13 && draft.getClientId() == 7,
                    "Добавление выдаёт новый ID без изменения исходника.");
            draft.setCity("Казань");
            check(
                    repository.getById(newId).getCity() == null,
                    "Репозиторий хранит собственную копию.");
            check(
                    repository.replaceById(12, draft)
                            && repository.getById(12).getClientId() == 12
                            && "Казань".equals(repository.getById(12).getCity()),
                    "При замене должны поменяться поля, а ID сохраниться.");
            check(
                    !repository.replaceById(99, draft)
                            && repository.deleteById(3)
                            && !repository.deleteById(3),
                    "Замена и удаление должны сообщать об отсутствии ID.");
            check(
                    repository.getById(3) == null && repository.getCount() == 6,
                    "Количество и поиск должны отражать изменения списка.");
            check(
                    Files.readString(file).equals(originalJson),
                    "Файл меняется при явном сохранении.");

            repository.writeAll();
            ClientFileRepository reopened = new ClientFileRepository(file, serializer);
            check(
                    reopened.getCount() == 6
                            && reopened.getById(3) == null
                            && "Казань".equals(reopened.getById(12).getCity())
                            && reopened.getById(13) != null,
                    "Добавление, замена и удаление должны сохраняться в JSON.");
            check(
                    reopened.getKNShortList(2, 3).get(1).getLastName() == null,
                    "Пустая запись и сохранённый порядок должны пережить запись в файл.");

            Files.writeString(file, "[{broken}]");
            try {
                reopened.readAll();
                throw new AssertionError("Повреждённый JSON должен вызывать ошибку чтения.");
            } catch (IOException expected) {
                check(
                        reopened.getCount() == 6,
                        "Ошибка чтения не должна затирать список в памяти.");
            }

            long largeId = 9_007_199_254_740_993L;
            Files.writeString(file, "[{\"clientId\":" + largeId + "}]");
            reopened.readAll();
            reopened.writeAll();
            check(
                    reopened.readAll().get(0).getClientId() == largeId,
                    "При чтении и записи JSON большой целый ID должен сохраняться точно.");
        } finally {
            Files.deleteIfExists(file);
        }

        System.out.println(
                "PASS: чтение JSON, неполные записи, ID, страницы, сортировка, изменения и сохранение.");
    }

    private static List<String> lastNames(List<ClientShort> clients) {
        return clients.stream().map(ClientShort::getLastName).toList();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
