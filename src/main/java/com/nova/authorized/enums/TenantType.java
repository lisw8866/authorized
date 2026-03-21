package com.nova.authorized.enums;

import lombok.Getter;

import java.util.Arrays;



@Getter
public enum TenantType {


	PLATFORM(0, "平台租户"),
	PERSONAL(1, "个人租户"),
	ORGANIZATION(2, "组织租户");

	private final int code;

	private final String description;

	TenantType(int code, String description) {
		this.code = code;
		this.description = description;
	}

	public static TenantType of(int code) {
		return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
				.orElseThrow(
						() -> new IllegalArgumentException("Unknown tenant type code: " + code)
				);
	}
}
