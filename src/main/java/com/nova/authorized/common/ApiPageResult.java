package com.nova.authorized.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiPageResult<T> {

    private List<T> records;  // 当前页数据

    private long total;       // 总条数

    private long size;        // 每页大小

    private long current;     // 当前页
}
