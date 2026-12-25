
package com.jobagent.company.repository;

import com.jobagent.company.entity.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    Optional<Company> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    @Query("""
            SELECT c FROM Company c
            WHERE
                (:q IS NULL OR
                    LOWER(c.name) LIKE LOWER(CONCAT('%', :q, '%')) OR
                    LOWER(c.industry) LIKE LOWER(CONCAT('%', :q, '%')) OR
                    LOWER(c.location) LIKE LOWER(CONCAT('%', :q, '%')))
            AND (:industry IS NULL OR LOWER(c.industry) = LOWER(:industry))
            AND (:location IS NULL OR LOWER(c.location) = LOWER(:location))
            """)
    Page<Company> search(
            @Param("q") String q,
            @Param("industry") String industry,
            @Param("location") String location,
            Pageable pageable
    );
}
