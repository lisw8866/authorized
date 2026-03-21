package com.nova.authorized.enums;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum TenantStatus {

    INACTIVE(0, "未激活"),
	ACTIVE(1, "正常启用"),
	DISABLE(2, "被停用 / 冻结"),
	EXPIRED(3, "到期（订阅/试用）"),
	BANNED(9, "永久封禁");

	private final int code;

	private final String description;

	TenantStatus(int code, String description) {
		this.code = code;
		this.description = description;
	}

	public static TenantStatus of(int code) {
		return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
				.orElseThrow(
						() -> new IllegalArgumentException("Unknown tenant status code: " + code)
				);
	}
}
