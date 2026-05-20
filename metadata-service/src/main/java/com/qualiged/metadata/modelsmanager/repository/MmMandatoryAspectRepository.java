package com.qualiged.metadata.modelsmanager.repository;

import com.qualiged.metadata.modelsmanager.entity.MmMandatoryAspectEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MmMandatoryAspectRepository extends JpaRepository<MmMandatoryAspectEntity, Long> {

    List<MmMandatoryAspectEntity> findByTypeIdOrderByDisplayOrderAsc(Long typeId);

    boolean existsByTypeIdAndAspectId(Long typeId, Long aspectId);

    void deleteByTypeIdAndAspectId(Long typeId, Long aspectId);
}
