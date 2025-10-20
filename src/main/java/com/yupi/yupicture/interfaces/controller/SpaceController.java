package com.yupi.yupicture.interfaces.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yupi.yupicture.infrastructure.annotation.AuthCheck;
import com.yupi.yupicture.infrastructure.common.BaseResponse;
import com.yupi.yupicture.infrastructure.common.DeleteRequest;
import com.yupi.yupicture.infrastructure.common.ResultUtils;
import com.yupi.yupicture.domain.user.constant.UserConstant;
import com.yupi.yupicture.infrastructure.exception.BusinessException;
import com.yupi.yupicture.infrastructure.exception.ErrorCode;
import com.yupi.yupicture.infrastructure.exception.ThrowUtils;
import com.yupi.yupicture.interfaces.assembler.SpaceAssembler;
import com.yupi.yupicture.interfaces.dto.space.*;
import com.yupi.yupicturebackend.manage.auth.SpaceUserAuthManager;
import com.yupi.yupicture.domain.space.entity.Space;
import com.yupi.yupicture.domain.user.entity.User;
import com.yupi.yupicture.domain.space.vuleobject.SpaceLevelEnum;
import com.yupi.yupicture.interfaces.vo.space.SpaceVo;
import com.yupi.yupicture.application.service.SpaceApplicationService;
import com.yupi.yupicture.application.service.UserApplicationService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author wyy
 */
@RestController
@RequestMapping("/space")
@Slf4j
@Api(tags = "空间接口")
public class SpaceController {
    @Resource
    private UserApplicationService userApplicationService;
    @Resource
    private SpaceApplicationService spaceApplicationService;
    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    @ApiOperation("创建空间")
    @PostMapping("/add")
    public BaseResponse<Long> addSpace(@RequestBody SpaceAddRequest spaceAddRequest, HttpServletRequest request) {
        //校验参数
        ThrowUtils.throwIf(spaceAddRequest == null, ErrorCode.PARAMS_ERROR);
        //获取取当前登录用户
        User loginUser = this.userApplicationService.getLoginUser(request);
        //创建空间
        long newId = this.spaceApplicationService.addSpace(spaceAddRequest, loginUser);
        return ResultUtils.success(newId);
    }

    @ApiOperation("删除空间")
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteSpace(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        //校验参数
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        //获取当前登录用户
        User loginUser = this.userApplicationService.getLoginUser(request);
        //获取空间id
        Long id = deleteRequest.getId();
        //判断空间是否存在
        Space oldSpace = this.spaceApplicationService.getById(id);
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        //仅本人或管理员可以删除
        this.spaceApplicationService.checkSpaceAuth(loginUser, oldSpace);
        //操作数据库
        boolean result = this.spaceApplicationService.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);

        return ResultUtils.success(result);
    }

    @ApiOperation("更新空间(仅管理员可用)")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/update")
    public BaseResponse<Boolean> updateSpace(@RequestBody SpaceUpdateRequest spaceUpdateRequest, HttpServletRequest request) {
        //校验参数
        ThrowUtils.throwIf(spaceUpdateRequest == null || spaceUpdateRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);
        //将实体类和DTO类进行转换
        Space space = SpaceAssembler.toSpaceEntity(spaceUpdateRequest);
        //自动填充数据
        this.spaceApplicationService.fillSpaceBySpaceLevel(space);
        //数据校验
        space.validSpace(false);
        //判断空间是否存在
        Long id = spaceUpdateRequest.getId();
        Space oldSpace = this.spaceApplicationService.getById(id);
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        //操作数据库
        boolean result = this.spaceApplicationService.updateById(space);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(result);
    }

    @ApiOperation("根据id获取空间(仅管理员可用)")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @GetMapping("/get")
    public BaseResponse<Space> getSpaceById(Long id) {
        //校验参数
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        //查询数据库
        Space space = this.spaceApplicationService.getById(id);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        return ResultUtils.success(space);
    }

    @ApiOperation("根据id获取空间(封装类)")
    @GetMapping("/get/vo")
    public BaseResponse<SpaceVo> getSpaceVoById(Long id, HttpServletRequest request) {
        //校验参数
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        //查询数据库
        Space space = this.spaceApplicationService.getById(id);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        SpaceVo spaceVo = this.spaceApplicationService.getSpaceVo(space, request);
        User loginUser = this.userApplicationService.getLoginUser(request);
        List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
        spaceVo.setPermissionList(permissionList);
        //获取封装类

        return ResultUtils.success(spaceVo);
    }

    @ApiOperation("分页获取空间列表(仅管理员可用)")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/list/page")
    public BaseResponse<Page<Space>> listSpaceByPage(@RequestBody SpaceQueryRequest spaceQueryRequest) {
        //分页参数
        int current = spaceQueryRequest.getCurrent();
        int size = spaceQueryRequest.getPageSize();
        //限制爬虫
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        //查询数据库
        Page<Space> spacePage = this.spaceApplicationService.page(new Page<>(current, size), this.spaceApplicationService.getQueryWrapper(spaceQueryRequest));
        return ResultUtils.success(spacePage);
    }

    @ApiOperation("分页获取空间列表(封装类)")
    @PostMapping("/list/page/vo")
    public BaseResponse<Page<SpaceVo>> listSpaceVoByPage(@RequestBody SpaceQueryRequest spaceQueryRequest, HttpServletRequest request) {
        //分页参数
        int current = spaceQueryRequest.getCurrent();
        int size = spaceQueryRequest.getPageSize();
        //限制爬虫
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        //查询数据库
        Page<Space> spacePage = this.spaceApplicationService.page(new Page<>(current, size), this.spaceApplicationService.getQueryWrapper(spaceQueryRequest));
        //获取封装类
        Page<SpaceVo> spaceVoPage = this.spaceApplicationService.getSpaceVoPage(spacePage, request);
        return ResultUtils.success(spaceVoPage);
    }

    @ApiOperation("编辑空间(给用户使用)")
    @PostMapping("/edit")
    public BaseResponse<Boolean> editSpace(@RequestBody SpaceEditRequest spaceEditRequest, HttpServletRequest request) {
        //校验参数
        ThrowUtils.throwIf(spaceEditRequest == null || spaceEditRequest.getId() <= 0, ErrorCode.PARAMS_ERROR);
        //将实体类和DTO类进行转换
        Space space = SpaceAssembler.toSpaceEntity(spaceEditRequest);
        //自动填充数据
        this.spaceApplicationService.fillSpaceBySpaceLevel(space);
        //设置编辑时间
        space.setEditTime(new Date());
        //数据校验
        space.validSpace(false);
        //获取当前登录用户
        User loginUser = this.userApplicationService.getLoginUser(request);
        //判断空间是否存在
        Long id = spaceEditRequest.getId();
        Space oldSpace = this.spaceApplicationService.getById(id);
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        //仅本人或管理员可编辑
        this.spaceApplicationService.checkSpaceAuth(loginUser, oldSpace);
        //操作数据库
        boolean result = this.spaceApplicationService.updateById(space);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(result);
    }

    @ApiOperation("获取空间等级列表")
    @GetMapping("/list/level")
    public BaseResponse<List<SpaceLevel>> listSpaceLevel() {
        List<SpaceLevel> spaceLevelList = Arrays.stream(SpaceLevelEnum.values())
                .map(spaceLevelEnum -> new SpaceLevel(
                        spaceLevelEnum.getValue(),
                        spaceLevelEnum.getText(),
                        spaceLevelEnum.getMaxCount(),
                        spaceLevelEnum.getMaxSize()))
                .collect(Collectors.toList());
        return ResultUtils.success(spaceLevelList);
    }
}