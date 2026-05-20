package com.qualiged.metadata.entity;

import com.qualiged.metadata.entity.enums.FieldDataType;
import com.qualiged.metadata.entity.enums.UIComponentType;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Aspect Field entity - fields belonging to an aspect
 */
@Entity
@Table(name = "aspect_fields", indexes = {
    @Index(name = "idx_aspect_field_name", columnList = "fieldName"),
    @Index(name = "idx_aspect_field_aspect", columnList = "aspect_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AspectField {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String fieldName;

    @Column(nullable = false, length = 200)
    private String label;

    @Column(length = 200)
    private String placeholder;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FieldDataType dataType;

    @Enumerated(EnumType.STRING)
    @Column
    @Builder.Default
    private UIComponentType uiComponent = UIComponentType.TEXTBOX;

    @Column(nullable = false)
    @Builder.Default
    private Boolean required = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean searchable = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean filterable = true;

    @Column
    private String defaultValue;

    @Column
    private String regex;

    @Column
    private Integer displayOrder;

    @Column(length = 100)
    private String section;

    @Column(columnDefinition = "TEXT")
    private String options;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aspect_id", nullable = false)
    private Aspect aspect;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
