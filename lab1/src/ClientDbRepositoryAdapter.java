import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

public class ClientDbRepositoryAdapter implements ClientRepository {
    private final ClientDbRepository dbRepository;

    public ClientDbRepositoryAdapter(ClientDbRepository dbRepository) {
        this.dbRepository =
                Objects.requireNonNull(dbRepository, "Репозиторий БД должен быть указан.");
    }

    @Override
    public Client getById(long id) {
        try {
            return dbRepository.getById(id);
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось получить клиента из PostgreSQL с ID " + id + ".", e);
        }
    }

    @Override
    public List<ClientShort> getKNShortList(int pageNumber, int pageSize) {
        return getKNShortList(pageNumber, pageSize, null, ClientSort.BY_ID);
    }

    List<ClientShort> getKNShortList(
            int pageNumber, int pageSize, String lastNamePrefix, ClientSort sort) {
        try {
            return dbRepository.getKNShortList(pageNumber, pageSize, lastNamePrefix, sort);
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось получить страницу клиентов из PostgreSQL.", e);
        }
    }

    @Override
    public long add(Client client) {
        try {
            return dbRepository.add(client);
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось добавить клиента в PostgreSQL.", e);
        }
    }

    @Override
    public boolean replaceById(long id, Client replacement) {
        try {
            return dbRepository.replaceById(id, replacement);
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось заменить клиента в PostgreSQL с ID " + id + ".", e);
        }
    }

    @Override
    public boolean deleteById(long id) {
        try {
            return dbRepository.deleteById(id);
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось удалить клиента из PostgreSQL с ID " + id + ".", e);
        }
    }

    @Override
    public int getCount() {
        return getCount(null);
    }

    int getCount(String lastNamePrefix) {
        try {
            return dbRepository.getCount(lastNamePrefix);
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Не удалось получить количество клиентов из PostgreSQL.", e);
        }
    }
}
