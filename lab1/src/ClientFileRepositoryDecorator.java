import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public class ClientFileRepositoryDecorator implements ClientRepository {
    private static final Comparator<Client> BY_ID =
            Comparator.comparing((Client client) -> client.getClientId() == 0)
                    .thenComparingLong(Client::getClientId);

    private final ClientFileRepository repository;
    private final String lastNamePrefix;
    private final ClientSort sort;

    public ClientFileRepositoryDecorator(
            ClientFileRepository repository, String lastNamePrefix, ClientSort sort) {
        this.repository =
                Objects.requireNonNull(repository, "Файловый репозиторий должен быть указан.");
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
        long offset = ClientFileRepository.pageOffset(pageNumber, pageSize);
        Stream<Client> matches = matchingClients(prefix);
        Stream<Client> ordered =
                switch (order) {
                    case DEFAULT -> matches;
                    case BY_ID -> matches.sorted(BY_ID);
                    case LAST_NAME_ASC ->
                            matches.sorted(
                                    ClientFileRepository.lastNameOrder(false).thenComparing(BY_ID));
                    case LAST_NAME_DESC ->
                            matches.sorted(
                                    ClientFileRepository.lastNameOrder(true).thenComparing(BY_ID));
                };

        return ordered.skip(offset).limit(pageSize).map(ClientMapper::toShort).toList();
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
        return (int) matchingClients(prefix).count();
    }

    private Stream<Client> matchingClients(String prefix) {
        String filter = prefix == null ? "" : prefix.strip();
        // Берём текущие данные из памяти, включая изменения до вызова writeAll().
        Stream<Client> clients = repository.snapshot().stream();
        if (filter.isEmpty()) {
            return clients;
        }
        return clients.filter(client -> {
            String lastName = client.getLastName();
            return lastName != null && lastName.regionMatches(true, 0, filter, 0, filter.length());
        });
    }
}
