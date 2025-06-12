package com.mpraviap.provider_service.shared.exception;

import lombok.Data;
import org.springframework.http.HttpStatus;

/**
 *
 * @author manuelpravia
 */
@Data
public class BusinessException extends RuntimeException{

    private String code;
    private HttpStatus status;

    public BusinessException(String code, HttpStatus status, String message) {
        super(message);
        this.code = code;
        this.status = status;
    }
}
