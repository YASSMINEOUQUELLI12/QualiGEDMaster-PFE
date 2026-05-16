package com.qualiged.metadata.modelsmanager.repository;

import com.qualiged.metadata.modelsmanager.entity.MmFormEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MmFormRepository extends JpaRepository<MmFormEntity, Long> {

    Optional<MmFormEntity> findByTypeId(Long typeId);

    boolean existsByTypeId(Long typeId);
}
