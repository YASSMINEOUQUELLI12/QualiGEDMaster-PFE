package com.qualiged.metadata.modelsmanager.entity;

import com.qualiged.metadata.modelsmanager.domain.MmPropertyOwnerType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "mm_properties")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmPropertyEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "owner_type", nullable = false, length = 32)
    private MmPropertyOwnerType ownerType;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 128)
    private String code;

    @Column(name = "data_type", nullable = false, length = 64)
    private String dataType;

    @Column(nullable = false)
    @Builder.Default
    private Boolean required = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean searchable = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean indexed = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean multiple = false;

    @Column(name = "unique_field", nullable = false)
    @Builder.Default
    private Boolean uniqueField = false;

    @Column(name = "default_value", length = 2000)
    private String defaultValue;

    @Column(name = "display_order")
    @Builder.Default
    private Integer displayOrder = 0;

    @Column(name = "ui_hint", length = 64)
    private String uiHint;
}
