package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.FormSection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FormSectionRepository extends JpaRepository<FormSection, Long> {

    List<FormSection> findByContentTypeIdOrderByDisplayOrderAsc(Long contentTypeId);

    List<FormSection> findByContentTypeTechnicalNameOrderByDisplayOrderAsc(String technicalName);
}
