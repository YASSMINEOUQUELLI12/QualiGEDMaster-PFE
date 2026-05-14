package com.qualiged.conversion.exception;

import com.qualiged.conversion.api.dto.ConvertDocumentResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.io.UncheckedIOException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ConvertDocumentResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ConvertDocumentResponse.failure(ex.getMessage(), "VALIDATION_ERROR"));
    }

    @ExceptionHandler(UncheckedIOException.class)
    public ResponseEntity<ConvertDocumentResponse> handleUncheckedIo(UncheckedIOException ex) {
        log.error("Conversion I/O error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ConvertDocumentResponse.failure(ex.getMessage(), "IO_ERROR"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ConvertDocumentResponse> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .orElse("Requête invalide");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ConvertDocumentResponse.failure(msg, "VALIDATION_ERROR"));
    }

    @ExceptionHandler(ConversionEngineException.class)
    public ResponseEntity<ConvertDocumentResponse> handleEngine(ConversionEngineException ex) {
        log.error("Conversion engine error", ex);
        // 422: conversion was attempted but could not complete (LibreOffice, I/O, timeout).
        // Avoid 503 — that implies the HTTP service itself is down and confuses monitoring and the UI.
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ConvertDocumentResponse.failure(ex.getMessage(), "ENGINE_ERROR"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ConvertDocumentResponse> handleMaxUpload(MaxUploadSizeExceededException ex) {
        log.warn("Upload too large: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(ConvertDocumentResponse.failure(
                        "Fichier trop volumineux pour le service de conversion (limite configurée sur le serveur).",
                        "PAYLOAD_TOO_LARGE"));
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ConvertDocumentResponse> handleMultipart(MultipartException ex) {
        log.warn("Multipart error: {}", ex.getMessage());
        Throwable root = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause() : ex;
        String rootMsg = root.getMessage() != null ? root.getMessage() : root.getClass().getSimpleName();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ConvertDocumentResponse.failure(
                        "Requête multipart invalide ou corrompue : " + rootMsg,
                        "MULTIPART_ERROR"));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ConvertDocumentResponse> handleMissingPart(MissingServletRequestPartException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ConvertDocumentResponse.failure(
                        "Partie « " + ex.getRequestPartName() + " » manquante. Envoyez le fichier dans un champ nommé « file ».",
                        "VALIDATION_ERROR"));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ConvertDocumentResponse> handleMissingParam(MissingServletRequestParameterException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ConvertDocumentResponse.failure(
                        "Paramètre requis manquant : " + ex.getParameterName(),
                        "VALIDATION_ERROR"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ConvertDocumentResponse> handleGeneric(Exception ex) {
        log.error("Unexpected error ({})", ex.getClass().getName(), ex);
        String detail = ex.getMessage() != null && !ex.getMessage().isBlank()
                ? ex.getMessage()
                : ex.getClass().getSimpleName();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ConvertDocumentResponse.failure(
                        "Erreur interne du service de conversion : " + detail,
                        "INTERNAL_ERROR"));
    }
}
