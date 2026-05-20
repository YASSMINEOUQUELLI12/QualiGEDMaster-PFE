package com.qualiged.metadata.modelsmanager.repository;

import com.qualiged.metadata.modelsmanager.entity.MmAssociationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MmAssociationRepository extends JpaRepository<MmAssociationEntity, Long> {

    Page<MmAssociationEntity> findBySourceTypeId(Long sourceTypeId, Pageable pageable);
}
