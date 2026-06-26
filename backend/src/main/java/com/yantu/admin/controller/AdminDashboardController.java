package com.yantu.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yantu.admin.vo.AdminDashboardResponse;
import com.yantu.common.api.ApiResponse;
import com.yantu.resource.entity.Resource;
import com.yantu.resource.mapper.ResourceMapper;
import com.yantu.study.entity.StudyRecord;
import com.yantu.study.mapper.StudyRecordMapper;
import com.yantu.user.entity.SysUser;
import com.yantu.user.mapper.SysUserMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminDashboardController {
    private final SysUserMapper userMapper;
    private final ResourceMapper resourceMapper;
    private final StudyRecordMapper recordMapper;

    public AdminDashboardController(SysUserMapper userMapper, ResourceMapper resourceMapper, StudyRecordMapper recordMapper) {
        this.userMapper = userMapper;
        this.resourceMapper = resourceMapper;
        this.recordMapper = recordMapper;
    }

    @GetMapping("/dashboard")
    public ApiResponse<AdminDashboardResponse> dashboard() {
        long userCount = userMapper.selectCount(new LambdaQueryWrapper<SysUser>());
        long resourceCount = resourceMapper.selectCount(new LambdaQueryWrapper<Resource>());
        long pending = resourceMapper.selectCount(new LambdaQueryWrapper<Resource>().eq(Resource::getStatus, "PENDING"));
        long minutes = recordMapper.selectList(new LambdaQueryWrapper<StudyRecord>().eq(StudyRecord::getStatus, "COMPLETED"))
                .stream()
                .mapToLong(record -> record.getDurationMinutes() == null ? 0 : record.getDurationMinutes())
                .sum();
        return ApiResponse.success(new AdminDashboardResponse(userCount, resourceCount, pending, minutes));
    }
}
