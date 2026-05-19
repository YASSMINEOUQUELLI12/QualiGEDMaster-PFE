package com.qualiged.document.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DocumentCreateRequest {
    @NotBlank
    private String title;
    @NotBlank
    private String type;
    @NotBlank
    private String author;

    /** Métadonnée optionnelle indexée FULLTEXT. */
    private String description;

    /** Texte plein (ex. OCR) optionnel, indexé FULLTEXT. */
    private String contenu;
}
