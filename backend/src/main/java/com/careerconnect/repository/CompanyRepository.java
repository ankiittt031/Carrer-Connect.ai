package com.careerconnect.repository;

import com.careerconnect.entity.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CompanyRepository extends JpaRepository<Company, UUID> {
    Optional<Company> findBySlug(String slug);
    Optional<Company> findByNameIgnoreCase(String name);
    boolean existsBySlug(String slug);
    long countByVerifiedTrue();

    @Query("""
            SELECT c FROM Company c
            WHERE (:verified IS NULL OR c.verified = :verified)
              AND (:query IS NULL OR :query = ''
                   OR LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(COALESCE(c.industry, '')) LIKE LOWER(CONCAT('%', :query, '%')))
            """)
    Page<Company> searchCompanies(@Param("verified") Boolean verified, @Param("query") String query, Pageable pageable);
}
