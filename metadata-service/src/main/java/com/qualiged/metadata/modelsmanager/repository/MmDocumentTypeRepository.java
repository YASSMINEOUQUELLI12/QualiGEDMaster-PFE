package com.qualiged.metadata.modelsmanager.repository;

import com.qualiged.metadata.modelsmanager.entity.MmDocumentTypeEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MmDocumentTypeRepository extends JpaRepository<MmDocumentTypeEntity, Long> {

    Page<MmDocumentTypeEntity> findByModelId(Long modelId, Pageable pageable);

    List<MmDocumentTypeEntity> findByModelIdOrderByCode(Long modelId);

    Optional<MmDocumentTypeEntity> findByModelIdAndCode(Long modelId, String code);

    boolean existsByModelIdAndCode(Long modelId, String code);

    @Query("SELECT t FROM MmDocumentTypeEntity t WHERE t.modelId = :modelId AND " +
           "(LOWER(t.name) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(t.code) LIKE LOWER(CONCAT('%', :q, '%')))")
    Page<MmDocumentTypeEntity> search(@Param("modelId") Long modelId, @Param("q") String q, Pageable pageable);
}
