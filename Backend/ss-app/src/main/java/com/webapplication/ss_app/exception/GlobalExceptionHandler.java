package com.webapplication.ss_app.exception;

import java.time.Instant;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@ControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String message) {
		Map<String, Object> body = Map.of("timestamp", Instant.now(), "error", message);
		return ResponseEntity.status(status).body(body);
	}

	@ExceptionHandler(EmailAlreadyExistsException.class)
	public ResponseEntity<Map<String, Object>> handleAlreadyExistsException(EmailAlreadyExistsException ex) {
		log.warn("EmailAlreadyExistsException: {}", ex.getMessage());
		return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(CatalogAlreadyExistsException.class)
	public ResponseEntity<Map<String, Object>> handleCatalogAlreadyExists(CatalogAlreadyExistsException ex) {
		log.warn("CatalogAlreadyExistsException: {}", ex.getMessage());
		return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(EmailNotVerifiedException.class)
	public ResponseEntity<Map<String, Object>> handleEmailNotVerified(EmailNotVerifiedException ex) {
		log.warn("EmailNotVerifiedException: {}", ex.getMessage());
		return buildResponse(HttpStatus.FORBIDDEN, ex.getMessage());
	}

	@ExceptionHandler(EmailDeliveryException.class)
	public ResponseEntity<Map<String, Object>> handleEmailDelivery(EmailDeliveryException ex) {
		log.error("EmailDeliveryException: {}", ex.getMessage(), ex);
		return buildResponse(HttpStatus.BAD_GATEWAY,
				"Could not send the email. Please try again later or contact support.");
	}

	@ExceptionHandler(TooManyAttemptsException.class)
	public ResponseEntity<Map<String, Object>> handleTooManyAttempts(TooManyAttemptsException ex) {
		log.warn("TooManyAttemptsException: {}", ex.getMessage());
		return buildResponse(HttpStatus.TOO_MANY_REQUESTS, ex.getMessage());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
		String message = ex.getBindingResult().getFieldErrors().stream()
				.findFirst()
				.map(error -> error.getField() + ": " + error.getDefaultMessage())
				.orElse("Invalid request");
		log.warn("Validation error: {}", message);
		return buildResponse(HttpStatus.BAD_REQUEST, message);
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		return buildResponse(HttpStatus.BAD_REQUEST, "Invalid value for " + ex.getName());
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException ex) {
		return buildResponse(HttpStatus.BAD_REQUEST, "Invalid request body");
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<Map<String, Object>> handleMaxUploadSize(MaxUploadSizeExceededException ex) {
		log.warn("MaxUploadSizeExceededException: {}", ex.getMessage());
		return buildResponse(HttpStatus.PAYLOAD_TOO_LARGE,
				"The file is too large. Maximum size is 5 MB per file.");
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<Map<String, Object>> handleDataIntegrity(DataIntegrityViolationException ex) {
		log.warn("DataIntegrityViolationException: {}", ex.getMessage());
		return buildResponse(HttpStatus.CONFLICT, "The operation conflicts with existing data");
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, Object>> handleUnexpected(Exception ex) {
		log.error("Unexpected error", ex);
		return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error");
	}

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex) {
		log.warn("ResourceNotFoundException: {}", ex.getMessage());
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
	}

	@ExceptionHandler(BadCredentialsException.class)
	public ResponseEntity<Map<String, Object>> handleResourceNotFoundException(BadCredentialsException ex) {
		log.warn("BadCredentialException: {}", ex.getMessage());
		return buildResponse(HttpStatus.UNAUTHORIZED, ex.getMessage());
	}

	@ExceptionHandler(AccountDeactivatedException.class)
	public ResponseEntity<Map<String, Object>> handleAccountDeactived(AccountDeactivatedException ex) {
		log.warn("AccountDeactivatedException: {}", ex.getMessage());
		return buildResponse(HttpStatus.FORBIDDEN, ex.getMessage());
	}

	@ExceptionHandler(InvalidTokenException.class)
	public ResponseEntity<Map<String, Object>> handleInvalidToken(InvalidTokenException ex) {
		log.warn("InvalidTokenException: {}", ex.getMessage());
		return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(InvalidCredentialsException.class)
	public ResponseEntity<Map<String, Object>> handleInvalidCredentialsException(InvalidCredentialsException ex) {
		log.warn("InvalidCredentialsException: {}", ex.getMessage());
		return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(BusinessRuleException.class)
	public ResponseEntity<Map<String, Object>> handleBusinessRule(BusinessRuleException ex) {
		log.warn("BusinessRuleException: {}", ex.getMessage());
		return buildResponse(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
		log.warn("IllegalArgumentException: {}", ex.getMessage());
		return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
	}

	@ExceptionHandler(ProfileAlreadyExistsException.class)
	public ResponseEntity<Map<String, Object>> ProfileAlreadyExistsException(ProfileAlreadyExistsException ex) {
		log.warn("ProfileAlreadyExistsException: {}", ex.getMessage());
		return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
	}

	@ExceptionHandler(AccountNotFoundException.class)
	public ResponseEntity<Map<String, Object>> AccountNotFoundException(AccountNotFoundException ex) {
		log.warn("AccountNotFoundException: {}", ex.getMessage());
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
	}
}
