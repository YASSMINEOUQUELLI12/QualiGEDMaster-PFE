package com.qualiged.metadata.modelsmanager.repository;

import com.qualiged.metadata.modelsmanager.entity.MmAspectEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MmAspectRepository extends JpaRepository<MmAspectEntity, Long> {

    Page<MmAspectEntity> findByModelId(Long modelId, Pageable pageable);

    List<MmAspectEntity> findByModelIdOrderByCode(Long modelId);

    Optional<MmAspectEntity> findByModelIdAndCode(Long modelId, String code);

    boolean existsByModelIdAndCode(Long modelId, String code);

    @Query("SELECT a FROM MmAspectEntity a WHERE a.modelId = :modelId AND " +
           "(LOWER(a.name) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(a.code) LIKE LOWER(CONCAT('%', :q, '%')))")
    Page<MmAspectEntity> search(@Param("modelId") Long modelId, @Param("q") String q, Pageable pageable);
}
