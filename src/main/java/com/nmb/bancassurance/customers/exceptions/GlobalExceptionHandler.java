package com.nmb.bancassurance.customers.exceptions;

import com.nmb.bancassurance.shared.dtos.APIResponder;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public APIResponder<Object> handleValidationExceptions(MethodArgumentNotValidException ex) {
        // We can customize the error response to include more details if needed
        // For simplicity, we just return the first validation error message
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("Validation failed");

        return APIResponder.error(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public APIResponder<Object> handleResourceNotFoundException(ResourceNotFoundException ex) {
        return APIResponder.error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidArgumentException.class)
    public APIResponder<Object> handleInvalidArgumentException(InvalidArgumentException ex) {
        return APIResponder.error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(AmbiguousNmbAccountException.class)
    public APIResponder<Object> handleAmbiguousNmbAccountException(AmbiguousNmbAccountException ex) {
        return APIResponder.error(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public APIResponder<Object> handleNoHandlerFoundException(NoHandlerFoundException ex) {
        log.warn("No handler found for request: {}", ex.getRequestURL());
        return APIResponder.error(HttpStatus.NOT_FOUND, "No handler found for the requested URL: " + ex.getRequestURL());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public APIResponder<Object> handleNoResourceFoundException(NoResourceFoundException ex) {
        log.warn("No resource found: {}", ex.getMessage());
        return APIResponder.error(HttpStatus.NOT_FOUND, "No requested static resource found ");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public APIResponder<Object> handleAccessDeniedException(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        return APIResponder.error(HttpStatus.FORBIDDEN, "Access Denied: Insufficient permissions to access this resource.");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public APIResponder<Object> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
        log.warn("Unsupported media type: {}", ex.getContentType());
        return APIResponder.error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type: " + ex.getContentType());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public APIResponder<Object> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex) {
        log.warn("Method argument type mismatch: {}", ex.getMessage());
        String expectedType = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown";
        return APIResponder.error(HttpStatus.BAD_REQUEST, "Invalid parameter: " + ex.getName() + ". Expected type: " + expectedType);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public APIResponder<Object> handleMessageNotReadableException(HttpMessageNotReadableException ex) {
        log.warn("Message not readable: {}", ex.getMessage());
        return APIResponder.error(HttpStatus.BAD_REQUEST, "Malformed JSON request: " + ex.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public APIResponder<Object> handleConstraintViolation(ConstraintViolationException ex) {
        String errorMessage = ex.getConstraintViolations().stream()
                .findFirst()
                .map(ConstraintViolation::getMessage)
                .orElse("Constraint violation occurred");
        log.warn("Constraint violation: {}", errorMessage);
        return APIResponder.error(HttpStatus.BAD_REQUEST, errorMessage);
    }

    @ExceptionHandler(InterServiceException.class)
    public APIResponder<Object> handleInterServiceException(InterServiceException ex) {
        log.warn("Inter-service exception: {}", ex.getMessage());
        return APIResponder.error(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(GatewayXException.class)
    public APIResponder<Object> handleGatewayXException(GatewayXException ex) {
        log.warn("GatewayX exception: {}", ex.getMessage());
        return APIResponder.error(ex.getStatus(), ex.getMessage());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public APIResponder<Object> handleMissingServletRequestPart(MissingServletRequestPartException ex) {
        log.warn("Missing request part: {}", ex.getRequestPartName());
        return APIResponder.error(HttpStatus.BAD_REQUEST, "Required file part '" + ex.getRequestPartName() + "' is missing from the request");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public APIResponder<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException ex) {
        log.warn("Missing request parameter: {}", ex.getParameterName());
        return APIResponder.error(HttpStatus.BAD_REQUEST, "Required parameter '" + ex.getParameterName() + "' is missing");
    }

    @ExceptionHandler(MultipartException.class)
    public APIResponder<Object> handleMultipartException(MultipartException ex) {
        log.warn("Multipart request error: {}", ex.getMessage());
        return APIResponder.error(HttpStatus.BAD_REQUEST, "Invalid multipart request: " + ex.getMessage());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public APIResponder<Object> handleMethodRequestNotSupported(HttpRequestMethodNotSupportedException ex) {
        log.warn("Method not supported: {}", ex.getMethod());
        return APIResponder.error( HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed: (" + ex.getMethod() + "). Please check the API documentation.");
    }

    @ExceptionHandler(Exception.class)
    public APIResponder<Object> handleAllExceptions(Exception ex) {
        log.error("UNHANDLED EXCEPTION: {}", ex.getLocalizedMessage(), ex);
        return APIResponder.error(HttpStatus.UNPROCESSABLE_ENTITY, "Something unexpected occurred. Please try again later.");
    }
}
