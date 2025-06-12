package com.mpraviap.provider_service.shared.exception;

import lombok.Data;

/**
 *
 * @author manuelpravia
 */
@Data
public class RequestException extends RuntimeException{

    private String code;

    public RequestException(String code, String message) {
        super(message);
        this.code = code;
    }
}
