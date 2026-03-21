package com.nova.authorized.exception;

import com.nova.authorized.common.ApiStatusCode;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BusinessException extends RuntimeException {

    private final int code;

    public BusinessException(ApiStatusCode statusCode, String message) {
        super(message);
        this.code = statusCode.getCode();
    }

    public BusinessException(HttpStatus httpStatus, String message) {
        super(message);
        this.code = httpStatus.value();
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

}
