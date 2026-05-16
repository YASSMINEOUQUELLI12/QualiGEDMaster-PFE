package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.MetadataModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MetadataModelRepository extends JpaRepository<MetadataModel, Long> {

    Optional<MetadataModel> findByTechnicalName(String technicalName);

    boolean existsByTechnicalName(String technicalName);

    Page<MetadataModel> findByIsActiveTrue(Pageable pageable);

    @Query("SELECT m FROM MetadataModel m LEFT JOIN FETCH m.contentTypes LEFT JOIN FETCH m.aspects WHERE m.id = :id")
    Optional<MetadataModel> findByIdWithDetails(@Param("id") Long id);
}
