package com.microservices.walletservice.common;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BaseResponse<T> {
    private int code;
    private String message;
    private T data;

    public static <T> BaseResponse<T> success(T data) { return BaseResponse.<T>builder().code(200).message("Success").data(data).build(); }
    public static <T> BaseResponse<T> success(String message, T data) { return BaseResponse.<T>builder().code(200).message(message).data(data).build(); }
    public static BaseResponse<Void> error(int code, String message) { return BaseResponse.<Void>builder().code(code).message(message).build(); }
}
