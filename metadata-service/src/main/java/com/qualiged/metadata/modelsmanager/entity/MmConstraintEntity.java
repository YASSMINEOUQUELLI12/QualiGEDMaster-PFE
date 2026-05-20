package com.qualiged.metadata.modelsmanager.entity;

import com.qualiged.metadata.modelsmanager.domain.MmConstraintType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "mm_constraints")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmConstraintEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "property_id", nullable = false)
    private Long propertyId;

    @Enumerated(EnumType.STRING)
    @Column(name = "constraint_type", nullable = false, length = 32)
    private MmConstraintType constraintType;

    @Column(name = "values_json", columnDefinition = "TEXT")
    private String valuesJson;

    @Column(name = "regex_pattern", length = 2000)
    private String regexPattern;

    @Column(name = "min_value")
    private Double minValue;

    @Column(name = "max_value")
    private Double maxValue;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;
}
