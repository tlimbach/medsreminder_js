package de.schrebergartensolutions.medsreminder.web;

import java.time.format.DateTimeParseException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import de.schrebergartensolutions.medsreminder.exception.DeviceNotFoundException;
import de.schrebergartensolutions.medsreminder.web.dto.ErrorResponse;

@RestControllerAdvice
public class RestExceptionHandler {

  @ExceptionHandler(DeviceNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleDeviceNotFound(DeviceNotFoundException ex) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErrorResponse.of(ex.getMessage()));
  }

  @ExceptionHandler({ MethodArgumentNotValidException.class, BindException.class, IllegalArgumentException.class,
      DateTimeParseException.class })
  public ResponseEntity<ErrorResponse> handleValidation(Exception ex) {
    return ResponseEntity.badRequest().body(ErrorResponse.of(ex.getMessage()));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ErrorResponse.of(ex.getMessage()));
  }
}
