package com.qualiged.metadata.modelsmanager.repository;

import com.qualiged.metadata.modelsmanager.entity.MmModelVersionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MmModelVersionRepository extends JpaRepository<MmModelVersionEntity, Long> {

    Page<MmModelVersionEntity> findByModelIdOrderByCreatedAtDesc(Long modelId, Pageable pageable);
}
