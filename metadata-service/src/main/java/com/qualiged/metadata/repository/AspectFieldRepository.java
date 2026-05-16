package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.AspectField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AspectFieldRepository extends JpaRepository<AspectField, Long> {

    List<AspectField> findByAspectId(Long aspectId);

    List<AspectField> findByAspectTechnicalName(String technicalName);
}
