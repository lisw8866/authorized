package com.nova.authorized.common;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;

@Data
public class ApiPageParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 默认页码（从 1 开始） */
    public static final long DEFAULT_CURRENT = 1L;

    /** 默认分页大小 */
    public static final long DEFAULT_SIZE = 10L;

    /** 最大分页大小（防止拉爆 DB） */
    public static final long MAX_PAGE_SIZE = 10000L;

    /** 当前页，从 1 开始 */
    private Long current;

    /** 每页大小 */
    private Long size;

    /** 排序条件（业务白名单） */
    private List<Sort> sorts = Collections.emptyList();

    /* ======================= 规范化读取方法 ======================= */

    /**
     * 统一获取 current
     */
    public long getRawCurrent() {
        return this.current;
    }

    public long getCurrent() {
        return this.current == null || this.current <= 0 ? DEFAULT_CURRENT : this.current;
    }

    /**
     * 统一获取 size
     */
    public long getRawSize() {
        return this.size;
    }

    public long getSize() {
        if (this.size == null || this.size <= 0) {
            return DEFAULT_SIZE;
        }
        return Math.min(this.size, MAX_PAGE_SIZE);
    }

    /* ======================= 内部类 ======================= */

    /**
     * 排序参数（仅表达“业务意图”）
     */
    @Data
    public static class Sort implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /** 业务字段名（枚举名） */
        private String field;

        /** 是否升序，默认 true */
        private boolean asc = true;
    }
}
