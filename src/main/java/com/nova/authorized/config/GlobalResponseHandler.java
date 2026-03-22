package com.nova.authorized.config;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.common.ApiPageResult;
import com.nova.authorized.common.ApiResponse;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice
public class GlobalResponseHandler implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(@NonNull MethodParameter returnType, @NonNull Class<? extends HttpMessageConverter<?>> converterType) {

        /*
          String 在 Spring MVC 里是”特权阶级”
          controller 返回 String spring 在 advice 之前会转为 StringHttpMessageConverter
         */
        if (String.class.isAssignableFrom(returnType.getParameterType())) {
            return false;
        }
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, @NonNull MethodParameter returnType, @NonNull MediaType selectedContentType,
                                  @NonNull Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  @NonNull ServerHttpRequest request, @NonNull ServerHttpResponse response) {

        // 内部 Feign 接口直接返回原始数据，不包装 ApiResponse
        if (request.getURI().getPath().startsWith("/internal/")) {
            return body;
        }

        if (body == null) {
            return ApiResponse.ok();
        }
        // 这里需要多加一层判断 判断 ApiResponse 里面的对象是否符合要求
        if (body instanceof ApiResponse<?> apiResponse) {
            Object data = apiResponse.getData();
            // 过滤 mybatis Page 对象
            if (data instanceof IPage<?> pageData) {
                @SuppressWarnings("unchecked")
                ApiResponse<Object> rawResponse = (ApiResponse<Object>) apiResponse;
                rawResponse.setData(fromMybatisPage(pageData));
                return rawResponse;
            }
            return apiResponse;
        }
        // 过滤 mybatis Page 对象
        if (body instanceof IPage) {
            return ApiResponse.ok(fromMybatisPage((IPage<?>) body));
        }
        return ApiResponse.ok(body);
    }

    public static <T> ApiPageResult<T> fromMybatisPage(IPage<T> page) {
        return new ApiPageResult<>(page.getRecords(), page.getTotal(), page.getSize(), page.getCurrent());
    }
}

