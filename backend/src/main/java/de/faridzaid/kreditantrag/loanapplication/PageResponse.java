package de.faridzaid.kreditantrag.loanapplication;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Our own page format, so the API does not depend on how Spring serializes {@link Page}. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    static <E, T> PageResponse<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
