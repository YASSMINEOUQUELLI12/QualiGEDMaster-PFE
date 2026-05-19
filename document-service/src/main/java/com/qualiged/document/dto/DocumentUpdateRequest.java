package com.qualiged.document.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DocumentUpdateRequest {
    @NotBlank
    private String title;
    @NotBlank
    private String type;
    @NotBlank
    private String author;

    private String description;

    private String contenu;
}
