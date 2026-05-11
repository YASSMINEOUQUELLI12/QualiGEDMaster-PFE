package com.qualiged.document.dto;

import com.qualiged.document.entity.DocumentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DocumentStatusUpdateRequest {
    @NotNull
    private DocumentStatus statut;
    private String validationComment;
}
