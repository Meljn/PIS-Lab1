import java.io.IOException;

// Операции веб-приложения должны сохранять изменения до отправки ответа.
interface ClientStore extends ClientRepository {
    ClientRepository select(String prefix, ClientSort sort);

    default long addAndSave(Client client) throws IOException {
        return add(client);
    }

    default boolean replaceAndSave(long id, Client client) throws IOException {
        return replaceById(id, client);
    }

    default boolean deleteAndSave(long id) throws IOException {
        return deleteById(id);
    }
}
