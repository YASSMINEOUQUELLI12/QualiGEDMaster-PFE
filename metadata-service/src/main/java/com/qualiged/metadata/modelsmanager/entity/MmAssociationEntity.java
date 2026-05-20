package com.qualiged.metadata.modelsmanager.entity;

import com.qualiged.metadata.modelsmanager.domain.MmAssociationType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "mm_associations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmAssociationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_type_id", nullable = false)
    private Long sourceTypeId;

    @Column(name = "target_type_id", nullable = false)
    private Long targetTypeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "association_type", nullable = false, length = 32)
    private MmAssociationType associationType;
}
