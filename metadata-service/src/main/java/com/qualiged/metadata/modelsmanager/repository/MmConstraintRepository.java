package com.qualiged.metadata.modelsmanager.repository;

import com.qualiged.metadata.modelsmanager.entity.MmConstraintEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MmConstraintRepository extends JpaRepository<MmConstraintEntity, Long> {

    List<MmConstraintEntity> findByPropertyId(Long propertyId);
}
