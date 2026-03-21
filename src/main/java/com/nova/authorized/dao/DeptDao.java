package com.nova.authorized.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.entity.dto.dept.DeptQueryRequest;
import com.nova.authorized.entity.dto.dept.DeptUserQueryRequest;
import com.nova.authorized.entity.po.Dept;
import com.nova.authorized.entity.vo.DeptUserDetailVO;
import com.nova.authorized.entity.vo.DeptVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DeptDao extends BaseMapper<Dept>  {

    List<DeptVO> list(@Param("params") DeptQueryRequest request);

    IPage<DeptUserDetailVO> pageListUserDetail(@Param("params") DeptUserQueryRequest request, Page<?> page);

    IPage<DeptVO> pageList(@Param("params") DeptQueryRequest request, Page<?> page);

    IPage<DeptUserDetailVO> pageListMemberDetail(@Param("tenantId") Long tenantId, @Param("deptId") Long deptId, @Param("params") DeptUserQueryRequest request, Page<?> page);

}
