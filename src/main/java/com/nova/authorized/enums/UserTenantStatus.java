package com.nova.authorized.enums;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum UserTenantStatus {

    INACTIVE(0, "未激活"),
	ACTIVE(1, "正常"),
	LOCKED(2, "锁定"),
	DISABLED(3, "停用"),
	EXPIRED(4, "到期");

	private final int code;

	private final String description;

	UserTenantStatus(int code, String description) {
		this.code = code;
		this.description = description;
	}

	public static UserTenantStatus of(int code) {
		return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
				.orElseThrow(
						() -> new IllegalArgumentException("Unknown tenant status code: " + code)
				);
	}
}
