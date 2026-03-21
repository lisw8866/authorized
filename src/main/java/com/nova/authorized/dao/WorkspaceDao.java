package com.nova.authorized.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.entity.dto.workspace.WorkspaceQueryRequest;
import com.nova.authorized.entity.po.Workspace;
import com.nova.authorized.entity.vo.WorkspaceMemberVO;
import com.nova.authorized.entity.vo.WorkspaceVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkspaceDao extends BaseMapper<Workspace> {

    IPage<WorkspaceVO> pageList(@Param("tenantId") Long tenantId, @Param("params") WorkspaceQueryRequest request, Page<?> page);

    List<WorkspaceVO> list(@Param("tenantId") Long tenantId, @Param("params") WorkspaceQueryRequest request);

    IPage<WorkspaceMemberVO> pageListMemberDetail(@Param("tenantId") Long tenantId, @Param("workspaceId") Long workspaceId, Page<?> page);
}
