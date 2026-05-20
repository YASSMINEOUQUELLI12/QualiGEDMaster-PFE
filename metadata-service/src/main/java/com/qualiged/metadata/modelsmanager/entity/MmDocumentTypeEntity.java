package com.qualiged.metadata.modelsmanager.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "mm_document_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmDocumentTypeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "model_id", nullable = false)
    private Long modelId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 128)
    private String code;

    @Column(name = "parent_type_id")
    private Long parentTypeId;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    @Builder.Default
    private Boolean creatable = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean archiveable = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean versionable = true;
}
