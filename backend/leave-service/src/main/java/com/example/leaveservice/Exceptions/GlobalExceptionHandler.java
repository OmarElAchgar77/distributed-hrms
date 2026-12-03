package com.example.leaveservice.Exceptions;

import com.example.leaveservice.Exceptions.AbsenceExceptions.AbsenceNotFoundException;
import com.example.leaveservice.Exceptions.AttendanceExceptions.AlreadyCheckedInException;
import com.example.leaveservice.Exceptions.AttendanceExceptions.AlreadyCheckedOutException;
import com.example.leaveservice.Exceptions.AttendanceExceptions.InvalidCheckOutTimeException;
import com.example.leaveservice.Exceptions.AttendanceExceptions.NotCheckedInException;
import com.example.leaveservice.Exceptions.LeaveBalanceExceptions.InsufficientLeaveBalanceException;
import com.example.leaveservice.Exceptions.LeaveBalanceExceptions.InvalidBalanceAdjustmentException;
import com.example.leaveservice.Exceptions.LeaveRequestOverlapException.LeaveRequestOverlapException;
import com.example.leaveservice.Exceptions.OptimisticLockingException.ErrorResponse;
import com.example.leaveservice.Exceptions.ServiceUnavailableException.ServiceUnavailableException;
import feign.FeignException;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private ResponseEntity<Map<String, Object>> build(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }


    @ExceptionHandler(LeaveRequestOverlapException.class)
    public ResponseEntity<Map<String, Object>> handleLeaveOverlap(LeaveRequestOverlapException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({AlreadyCheckedInException.class, NotCheckedInException.class,
            AlreadyCheckedOutException.class, InvalidCheckOutTimeException.class,
            InvalidBalanceAdjustmentException.class, AbsenceNotFoundException.class,
            InsufficientLeaveBalanceException.class
    })
    public ResponseEntity<Map<String, Object>> handleAttendanceRules(RuntimeException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    //FOR TESTING PURPOSES
    @ExceptionHandler(AttendanceException.class)
    public ResponseEntity<Map<String, Object>> handleAttendance(AttendanceException ex) {
        return build(ex.getStatus(), ex.getMessage());}

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(EntityNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .reduce((a, b) -> a + ", " + b)
                .orElse("Validation error");
        return build(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, Object>> handleFeign(FeignException ex) {
        log.error("Employee service call failed", ex);
        return build(HttpStatus.BAD_GATEWAY, "Employee service unavailable");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleOthers(Exception ex) {
        log.error("Unexpected error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleServiceUnavailable(
            ServiceUnavailableException ex) {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "status", 503,
                        "message", ex.getMessage()
                ));
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT) // 409 Conflict
                .body(new ErrorResponse("Data was already updated by another request. Please refresh."));
    }
}