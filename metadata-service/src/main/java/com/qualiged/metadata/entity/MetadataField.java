package com.qualiged.metadata.entity;

import com.qualiged.metadata.entity.enums.FieldDataType;
import com.qualiged.metadata.entity.enums.UIComponentType;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Metadata Field entity - represents a dynamic field definition
 */
@Entity
@Table(name = "metadata_fields", indexes = {
    @Index(name = "idx_field_name", columnList = "fieldName"),
    @Index(name = "idx_field_content_type", columnList = "contentType_id"),
    @Index(name = "idx_field_section", columnList = "section")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetadataField {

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

    @Column(nullable = false)
    @Builder.Default
    private Boolean sortable = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean indexed = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean unique = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean readOnly = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean hidden = false;

    @Column
    private String defaultValue;

    @Column
    private String regex;

    @Column
    private String regexMessage;

    @Column
    private Double minValue;

    @Column
    private Double maxValue;

    @Column
    private Integer minLength;

    @Column
    private Integer maxLength;

    @Column
    private Integer displayOrder;

    @Column(length = 100)
    private String section;

    @Column(columnDefinition = "TEXT")
    private String options;

    @Column(columnDefinition = "TEXT")
    private String validationRules;

    @Column
    private String helpText;

    @Column
    private String tooltip;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_field_id")
    private MetadataField parentField;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contentType_id", nullable = false)
    private ContentType contentType;

    @OneToMany(mappedBy = "field", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<FieldConstraint> constraints = new ArrayList<>();

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;
}
