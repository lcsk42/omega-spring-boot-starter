package com.lcsk42.frameworks.starter.convention.model.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.With;
import org.springframework.util.StringUtils;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用于请求追踪的唯一标识符。
     */
    @With
    private String requestId;

    /**
     * 表示结果状态的响应码。
     */
    private String code;

    /**
     * 结果中返回的实际数据。
     */
    @SuppressWarnings("squid:S1948")
    private T data;

    /**
     * 提供结果更多上下文信息的可读消息。
     */
    private String message;

    /**
     * 构造一个表示无附加数据操作成功的响应。
     *
     * @return 无数据的成功结果对象。
     */
    public static Result<Void> ok() {
        return Result.<Void>builder().build();
    }

    /**
     * 构造一个带有指定数据的操作成功响应。
     *
     * @param data 结果中要返回的数据。
     * @return 包含数据的成功结果对象。
     */
    public static <T> Result<T> ok(T data) {
        return Result.<T>builder().data(data).build();
    }

    /**
     * 使用自定义错误码和消息构造一个失败响应。
     *
     * @param errorCode 错误码。
     * @param errorMessage 错误消息。
     * @return 包含指定错误信息的失败结果对象。
     */
    public static Result<Void> fail(String errorCode, String errorMessage) {
        return Result.<Void>builder().code(errorCode).message(errorMessage).build();
    }

    /**
     * 使用自定义错误码和消息构造一个失败响应。
     *
     * @param errorCode 错误码。
     * @param errorMessage 错误消息。
     * @return 包含指定错误信息的失败结果对象。
     */
    public static <T> Result<T> fail(String errorCode, String errorMessage, T data) {
        return Result.<T>builder().code(errorCode).message(errorMessage).data(data).build();
    }

    /**
     * 判断响应是否成功。
     *
     * @return 当响应码为空时返回 true，否则返回 false。
     */
    public boolean isSucceed() {
        return !StringUtils.hasLength(code);
    }
}
