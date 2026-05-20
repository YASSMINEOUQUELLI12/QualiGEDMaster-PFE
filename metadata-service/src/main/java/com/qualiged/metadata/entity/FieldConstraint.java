package com.qualiged.metadata.entity;

import com.qualiged.metadata.entity.enums.ConstraintType;
import jakarta.persistence.*;
import lombok.*;

/**
 * Field Constraint entity - validation constraints for fields
 */
@Entity
@Table(name = "field_constraints", indexes = {
    @Index(name = "idx_constraint_field", columnList = "field_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FieldConstraint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConstraintType constraintType;

    @Column(length = 500)
    private String value;

    @Column(length = 500)
    private String errorMessage;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "field_id", nullable = false)
    private MetadataField field;
}
