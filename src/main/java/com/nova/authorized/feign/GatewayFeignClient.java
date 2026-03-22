package com.nova.authorized.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/**
 * 网关 Feign 客户端 —— 用于业务需要解析 Token 的场景
 */
@FeignClient(name = "gateway-service")
public interface GatewayFeignClient {

    @GetMapping("/internal/token/parse")
    Map<String, Object> parseToken(@RequestParam("token") String token);
}
