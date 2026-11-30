package ru.mirea.museum.backend.filter;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import ru.mirea.museum.backend.domain.BookingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BookingSpecifications {

    private BookingSpecifications() {
    }

    public static Specification<BookingEntity> withFilter(BookingFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter.search() != null && !filter.search().isBlank()) {
                String pattern = "%" + filter.search().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("bookingCode")), pattern),
                        builder.like(builder.lower(root.join("visitor", JoinType.LEFT).get("lastName")), pattern),
                        builder.like(builder.lower(root.join("visitor", JoinType.LEFT).get("email")), pattern),
                        builder.like(builder.lower(root.join("exhibition", JoinType.LEFT).get("title")), pattern)
                ));
            }
            if (filter.exhibitionId() != null) {
                predicates.add(builder.equal(root.get("exhibition").get("id"), filter.exhibitionId()));
            }
            if (filter.status() != null) {
                predicates.add(builder.equal(root.get("status"), filter.status()));
            }
            if (filter.paid() != null) {
                predicates.add(builder.equal(root.get("paid"), filter.paid()));
            }
            if (filter.priority() != null) {
                predicates.add(builder.equal(root.get("priority"), filter.priority()));
            }
            if (filter.archived() != null) {
                predicates.add(builder.equal(root.get("archived"), filter.archived()));
            }
            if (filter.tag() != null && !filter.tag().isBlank()) {
                query.distinct(true);
                predicates.add(builder.equal(
                        builder.lower(root.join("tags", JoinType.LEFT)),
                        filter.tag().trim().toLowerCase(Locale.ROOT)));
            }
            if (filter.price() != null && filter.priceOperation() != null) {
                Predicate pricePredicate = switch (filter.priceOperation()) {
                    case LESS_THAN -> builder.lessThan(root.get("price"), filter.price());
                    case EQUAL -> builder.equal(root.get("price"), filter.price());
                    case GREATER_THAN -> builder.greaterThan(root.get("price"), filter.price());
                };
                predicates.add(pricePredicate);
            }

            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
