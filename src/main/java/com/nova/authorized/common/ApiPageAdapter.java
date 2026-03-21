package com.nova.authorized.common;

import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;
import java.util.stream.Collectors;

public final class ApiPageAdapter {

    private ApiPageAdapter() {}

    /**
     * 将 ApiPageParam 转换成 MyBatis-Plus Page<T>
     *
     * @param <T> 实体类型
     * @param pageParam 分页参数
     * @return MyBatis-Plus Page<T> 对象
     */
    public static <T> Page<T> toPage(ApiPageParam pageParam) {

        Page<T> page = new Page<>(pageParam.getCurrent(), pageParam.getSize());

        // 如果前端传了排序字段，直接用（不映射、不校验）
        List<OrderItem> orders = pageParam.getSorts().stream()
                .map(sort -> sort.isAsc() ? OrderItem.asc(sort.getField())
                        : OrderItem.desc(sort.getField()))
                .collect(Collectors.toList());

        page.addOrder(orders);

        return page;
    }
}
