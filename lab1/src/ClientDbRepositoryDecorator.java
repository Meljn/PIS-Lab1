import java.util.List;
import java.util.Objects;

public class ClientDbRepositoryDecorator implements ClientRepository {
    private final ClientDbRepositoryAdapter repository;
    private final String lastNamePrefix;
    private final ClientSort sort;

    public ClientDbRepositoryDecorator(
            ClientDbRepositoryAdapter repository, String lastNamePrefix, ClientSort sort) {
        this.repository = Objects.requireNonNull(repository, "Репозиторий БД должен быть указан.");
        this.lastNamePrefix = lastNamePrefix;
        this.sort = Objects.requireNonNull(sort, "Порядок сортировки должен быть указан.");
    }

    @Override
    public Client getById(long id) {
        return repository.getById(id);
    }

    @Override
    public List<ClientShort> getKNShortList(int pageNumber, int pageSize) {
        return getKNShortList(pageNumber, pageSize, lastNamePrefix, sort);
    }

    public List<ClientShort> getKNShortList(
            int pageNumber, int pageSize, String prefix, ClientSort order) {
        return repository.getKNShortList(pageNumber, pageSize, prefix, order);
    }

    @Override
    public long add(Client client) {
        return repository.add(client);
    }

    @Override
    public boolean replaceById(long id, Client replacement) {
        return repository.replaceById(id, replacement);
    }

    @Override
    public boolean deleteById(long id) {
        return repository.deleteById(id);
    }

    @Override
    public int getCount() {
        return getCount(lastNamePrefix);
    }

    public int getCount(String prefix) {
        return repository.getCount(prefix);
    }
}
