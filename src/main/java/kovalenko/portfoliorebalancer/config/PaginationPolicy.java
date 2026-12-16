package kovalenko.portfoliorebalancer.config;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

/** Применяет настройки app.pagination: ограничивает размер страницы и задаёт сортировку по умолчанию. */
@Component
public class PaginationPolicy {

    private final PaginationProperties properties;

    public PaginationPolicy(PaginationProperties properties) {
        this.properties = properties;
    }

    public Pageable apply(Pageable pageable) {
        if (pageable.isUnpaged()) {
            return PageRequest.of(0, properties.defaultSize(), Sort.by("id"));
        }
        int size = Math.min(pageable.getPageSize(), properties.maxSize());
        Sort sort = pageable.getSort().isSorted() ? pageable.getSort() : Sort.by("id");
        return PageRequest.of(pageable.getPageNumber(), size, sort);
    }
}
