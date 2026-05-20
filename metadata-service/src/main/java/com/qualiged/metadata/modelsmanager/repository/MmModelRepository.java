package com.qualiged.metadata.modelsmanager.repository;

import com.qualiged.metadata.modelsmanager.entity.MmModelEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface MmModelRepository extends JpaRepository<MmModelEntity, Long>, JpaSpecificationExecutor<MmModelEntity> {

    Optional<MmModelEntity> findByCode(String code);

    boolean existsByCode(String code);

    Page<MmModelEntity> findByNameContainingIgnoreCaseOrCodeContainingIgnoreCase(String n, String c, Pageable pageable);
}
