package org.example.pdflybackend.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Arrays;
import java.util.List;

@RestControllerAdvice
public class CustomExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<List<ErrorModel>> handleBusinessException(BusinessException ex) {
        HttpStatus status = ex.getErrors().stream()
                .map(error -> {
                    try {
                        return ErrorCode.valueOf(error.getCode()).getStatus();
                    } catch (IllegalArgumentException e) {
                        return HttpStatus.BAD_REQUEST;
                    }
                })
                .findFirst()
                .orElse(HttpStatus.BAD_REQUEST);

        return new ResponseEntity<>(ex.getErrors(), status);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<List<ErrorModel>> handleInvalidBody() {
        return new ResponseEntity<>(
                List.of(new ErrorModel(ErrorCode.INVALID_REQUEST_BODY)),
                HttpStatus.BAD_REQUEST
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<List<ErrorModel>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String paramName = ex.getName();
        Class<?> requiredType = ex.getRequiredType();

        if (requiredType != null && requiredType.isEnum()) {
            return new ResponseEntity<>(
                    List.of(new ErrorModel(
                            "INVALID_ENUM_VALUE",
                            "Invalid value for '" + paramName + "'. Allowed values: " + Arrays.toString(requiredType.getEnumConstants())
                    )),
                    HttpStatus.BAD_REQUEST
            );
        }

        return new ResponseEntity<>(
                List.of(new ErrorModel(paramName, "Invalid value")),
                HttpStatus.BAD_REQUEST
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<List<ErrorModel>> handleGenericException() {
        return new ResponseEntity<>(
                List.of(new ErrorModel(ErrorCode.INTERNAL_ERROR)),
                HttpStatus.INTERNAL_SERVER_ERROR
        );
    }
}