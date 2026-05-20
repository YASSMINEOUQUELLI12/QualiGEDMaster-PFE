package com.qualiged.metadata.modelsmanager.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "mm_mandatory_aspects")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmMandatoryAspectEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "type_id", nullable = false)
    private Long typeId;

    @Column(name = "aspect_id", nullable = false)
    private Long aspectId;

    @Column(name = "display_order")
    @Builder.Default
    private Integer displayOrder = 0;
}
