package sk.annotation.library.jam.example.ex31;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

// Collects customer references during mapping and resolves them in one batch (no N+1 queries)
public class CustomerLoader {
    private final Map<Long, List<Consumer<CustomerDTO>>> requests = new LinkedHashMap<>();

    public void request(Long customerId, Consumer<CustomerDTO> target) {
        requests.computeIfAbsent(customerId, k -> new LinkedList<>()).add(target);
    }

    public Set<Long> getRequestedIds() {
        return requests.keySet();
    }

    public void loadAll(Function<Set<Long>, Map<Long, CustomerDTO>> batchLoader) {
        Map<Long, CustomerDTO> loaded = batchLoader.apply(requests.keySet());
        requests.forEach((id, targets) -> targets.forEach(t -> t.accept(loaded.get(id))));
    }
}
