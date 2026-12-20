package com.gigindia.app.marketplace.service;

import com.gigindia.app.marketplace.domain.Gig;
import com.gigindia.app.marketplace.domain.GigStatus;
import com.gigindia.app.marketplace.dto.GigSearchFilter;
import com.gigindia.app.marketplace.dto.GigSummaryResponse;
import com.gigindia.app.marketplace.repository.GigRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GigSearchService {

    private final GigRepository gigRepository;

    @Transactional(readOnly = true) // <--- Keep DB session open during page mapping
    public Page<GigSummaryResponse> search(GigSearchFilter filter, Pageable pageable) {
        Specification<Gig> spec = buildSpec(filter);
        return gigRepository.findAll(spec, pageable).map(GigSummaryResponse::new);
    }

    private Specification<Gig> buildSpec(GigSearchFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Only show live gigs in search results.
            predicates.add(cb.equal(root.get("status"), GigStatus.ACTIVE));

            if (filter.getQuery() != null && !filter.getQuery().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("title")),
                        "%" + filter.getQuery().toLowerCase() + "%"));
            }

            if (filter.getCategoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), filter.getCategoryId()));
            }

            if (filter.getMinRating() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("avgRating"), filter.getMinRating()));
            }

            // Price/delivery filters touch the packages join — distinct avoids row duplication.
            if (filter.getMinPriceInr() != null || filter.getMaxPriceInr() != null
                    || filter.getMaxDeliveryDays() != null) {
                Join<Object, Object> packages = root.join("packages");
                if (filter.getMinPriceInr() != null) {
                    predicates.add(cb.greaterThanOrEqualTo(packages.get("priceInr"), filter.getMinPriceInr()));
                }
                if (filter.getMaxPriceInr() != null) {
                    predicates.add(cb.lessThanOrEqualTo(packages.get("priceInr"), filter.getMaxPriceInr()));
                }
                if (filter.getMaxDeliveryDays() != null) {
                    predicates.add(cb.lessThanOrEqualTo(packages.get("deliveryDays"), filter.getMaxDeliveryDays()));
                }
                query.distinct(true);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    // NOTE: sortBy (priceLowToHigh etc.) is intentionally not wired here — sorting on a
    // joined child column via plain Pageable.sort is unreliable with distinct(). Pass sort
    // via Pageable for createdAt/rating (top-level columns); for price sort, do it client-side
    // for the prototype, or come back to this with a dedicated query later.
}
