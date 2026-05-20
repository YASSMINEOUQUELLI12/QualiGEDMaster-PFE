package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.FieldConstraint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FieldConstraintRepository extends JpaRepository<FieldConstraint, Long> {

    List<FieldConstraint> findByFieldId(Long fieldId);

    List<FieldConstraint> findByFieldIdAndIsActiveTrue(Long fieldId);
}
