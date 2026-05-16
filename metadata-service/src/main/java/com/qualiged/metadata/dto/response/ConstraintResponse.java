package com.qualiged.metadata.dto.response;

import com.qualiged.metadata.entity.enums.ConstraintType;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConstraintResponse {

    private Long id;
    private ConstraintType constraintType;
    private String value;
    private String errorMessage;
    private Boolean isActive;
}
