package com.workpulse.exception;
import lombok.extern.slf4j.Slf4j; import org.springframework.dao.DataIntegrityViolationException; import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException; import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException; import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException; import org.springframework.web.servlet.resource.NoResourceFoundException; import java.util.List;
@RestControllerAdvice @Slf4j
public class GlobalExceptionHandler {
  private ResponseEntity<ApiError> build(HttpStatus s, String m, List<String> errs) { return ResponseEntity.status(s).body(new ApiError(s.value(), m, errs)); }
  @ExceptionHandler(ApiException.class) ResponseEntity<ApiError> api(ApiException e) { return build(e.getStatus(), e.getMessage(), List.of()); }
  @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ApiError> invalid(MethodArgumentNotValidException e) {
    List<String> errs = e.getBindingResult().getFieldErrors().stream().map(f -> f.getField() + ": " + f.getDefaultMessage()).toList();
    return build(HttpStatus.BAD_REQUEST, "Validation failed", errs); }
  @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class, org.springframework.web.bind.MissingServletRequestParameterException.class}) ResponseEntity<ApiError> unreadable(Exception e) {
    return build(HttpStatus.BAD_REQUEST, "Malformed request or invalid parameter value", List.of()); }
  @ExceptionHandler(NoResourceFoundException.class) ResponseEntity<ApiError> notFound(NoResourceFoundException e) { return build(HttpStatus.NOT_FOUND, "Resource not found", List.of()); }
  @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class) ResponseEntity<ApiError> method(Exception e) { return build(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed", List.of()); }
  @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class) ResponseEntity<ApiError> mediaType(Exception e) { return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported content type", List.of()); }
  @ExceptionHandler(jakarta.validation.ConstraintViolationException.class) ResponseEntity<ApiError> constraint(Exception e) { return build(HttpStatus.BAD_REQUEST, "Validation failed", List.of()); }
  @ExceptionHandler(AccessDeniedException.class) ResponseEntity<ApiError> denied(AccessDeniedException e) { return build(HttpStatus.FORBIDDEN, "Access denied", List.of()); }
  // Safety net for races on UNIQUE constraints (e.g. two simultaneous submits for the same date)
  @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<ApiError> integrity(DataIntegrityViolationException e) {
    log.warn("Data integrity violation: {}", e.getMostSpecificCause().getMessage());
    return build(HttpStatus.CONFLICT, "Record already exists or violates a data constraint", List.of()); }
  @ExceptionHandler(Exception.class) ResponseEntity<ApiError> other(Exception e) {
    log.error("Unhandled error", e); return build(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again.", List.of()); }
}
