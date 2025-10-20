package com.yupi.yupicture.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.yupicture.domain.space.service.SpaceDomainService;
import com.yupi.yupicture.infrastructure.exception.BusinessException;
import com.yupi.yupicture.infrastructure.exception.ErrorCode;
import com.yupi.yupicture.infrastructure.exception.ThrowUtils;
import com.yupi.yupicture.interfaces.dto.space.SpaceAddRequest;
import com.yupi.yupicture.interfaces.dto.space.SpaceQueryRequest;
import com.yupi.yupicture.domain.space.entity.Space;
import com.yupi.yupicture.domain.space.entity.SpaceUser;
import com.yupi.yupicture.domain.user.entity.User;
import com.yupi.yupicture.domain.space.vuleobject.SpaceLevelEnum;
import com.yupi.yupicture.domain.space.vuleobject.SpaceRoleEnum;
import com.yupi.yupicture.domain.space.vuleobject.SpaceTypeEnum;
import com.yupi.yupicture.interfaces.vo.space.SpaceVo;
import com.yupi.yupicture.interfaces.vo.user.UserVo;
import com.yupi.yupicture.application.service.SpaceApplicationService;
import com.yupi.yupicture.infrastructure.mapper.SpaceMapper;
import com.yupi.yupicture.application.service.SpaceUserApplicationService;
import com.yupi.yupicture.application.service.UserApplicationService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author wyy
 * @description 针对表【space(空间)】的数据库操作Service实现
 * @createDate 2025-10-09 15:25:59
 */
@Service
public class SpaceApplicationServiceImpl extends ServiceImpl<SpaceMapper, Space>
        implements SpaceApplicationService {

    @Resource
    private UserApplicationService userApplicationService;
    @Resource
    private TransactionTemplate transactionTemplate;
    @Resource
    private SpaceUserApplicationService spaceUserApplicationService;
    //关闭分表
//    @Resource
//    @Lazy
//    private DynamicShardingManager dynamicShardingManager;
    @Resource
    private SpaceDomainService spaceDomainService;

    /**
     * 创建空间
     *
     * @param spaceAddRequest 创建空间请求
     * @param loginUser       登录用户
     * @return 创建的空间ID
     */
    @Override
    public long addSpace(SpaceAddRequest spaceAddRequest, User loginUser) {
        //1、填充参数和默认值
        //转换实体类和DTO
        Space space = new Space();
        BeanUtils.copyProperties(spaceAddRequest, space);
        if (StrUtil.isBlank(space.getSpaceName())) {
            space.setSpaceName("默认空间");
        }
        if (space.getSpaceLevel() == null) {
            space.setSpaceLevel(SpaceLevelEnum.COMMON.getValue());
        }
        if (space.getSpaceType() == null) {
            space.setSpaceType(SpaceTypeEnum.PRIVATE.getValue());
        }
        //填充容量和大小
        this.fillSpaceBySpaceLevel(space);

        //2、校验参数
        space.validSpace(true);

        //3、权限校验，非管理员只能创建普通级别的空间
        Long userId = loginUser.getId();
        space.setUserId(userId);
        if (SpaceLevelEnum.COMMON.getValue() != space.getSpaceLevel() && !loginUser.isAdmin()) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限创建指定级别的空间");
        }

        //4、控制统一用户只能创建一个私有空间，以及一个团队空间
        String lock = String.valueOf(userId).intern();
        synchronized (lock) {
            Long newSpace = transactionTemplate.execute(status -> {
                //判断是否已有空间
                boolean exists = this.lambdaQuery()
                        .eq(Space::getUserId, userId)
                        .eq(Space::getSpaceType, space.getSpaceType())
                        .exists();
                //已有空间，不能在创建
                ThrowUtils.throwIf(exists, ErrorCode.OPERATION_ERROR, "已有空间");
                //创建
                boolean result = this.save(space);
                ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR, "创建空间失败");
                //如果是团队空间，关联新增团队成员记录
                if (SpaceTypeEnum.TEAM.getValue() == spaceAddRequest.getSpaceType()) {
                    SpaceUser spaceUser = new SpaceUser();
                    spaceUser.setSpaceId(space.getId());
                    spaceUser.setUserId(userId);
                    spaceUser.setSpaceRole(SpaceRoleEnum.ADMIN.getValue());
                    result = this.spaceUserApplicationService.save(spaceUser);
                    ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR, "创建团队空间成员记录失败");
                }
                //创建分表（仅对团队空间生效），未方便部署暂时注释
//                dynamicShardingManager.createSpacePictureTable(space);
                //返回新写入的数据id
                return space.getId();
            });
            return Optional.ofNullable(newSpace).orElse(-1L);
        }
    }

    /**
     * 获取单个空间封装
     *
     * @param space   空间
     * @param request 请求
     * @return 查询结果
     */
    @Override
    public SpaceVo getSpaceVo(Space space, HttpServletRequest request) {
        //对象封装类
        SpaceVo spaceVo = SpaceVo.objToVo(space);
        //关联查询用户
        Long userId = space.getUserId();
        if (userId != null && userId > 0) {
            User user = this.userApplicationService.getUserById(userId);
            UserVo userVo = this.userApplicationService.getUserVo(user);
            spaceVo.setUser(userVo);
        }
        return spaceVo;
    }

    /**
     * 分页获取空间封装
     *
     * @param spacePage 空间分页
     * @param request   请求
     * @return 封装结果
     */
    @Override
    public Page<SpaceVo> getSpaceVoPage(Page<Space> spacePage, HttpServletRequest request) {
        //获取空间列表
        List<Space> spaceList = spacePage.getRecords();
        //封装空间
        Page<SpaceVo> spaceVoPage = new Page<>(spacePage.getCurrent(), spacePage.getSize(), spacePage.getTotal());
        if (CollUtil.isEmpty(spaceList)) {
            return spaceVoPage;
        }

        //对象列表 => 封装对象列表
        List<SpaceVo> spaceVoList = spaceList.stream()
                .map(SpaceVo::objToVo)
                .collect(Collectors.toList());
        //1、关联查询用户
        Set<Long> userIdSet = spaceList.stream().map(Space::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = this.userApplicationService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        //2、填充信息
        spaceVoList.forEach(spaceVo -> {
            Long userId = spaceVo.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            spaceVo.setUser(this.userApplicationService.getUserVo(user));
        });
        spaceVoPage.setRecords(spaceVoList);
        return spaceVoPage;
    }

    /**
     * 获取查询条件
     *
     * @param spaceQueryRequest 请求体
     * @return 查询条件
     */
    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        return this.spaceDomainService.getQueryWrapper(spaceQueryRequest);
    }

    /**
     * 根据空间级别填充空间对象
     *
     * @param space 空间
     */
    @Override
    public void fillSpaceBySpaceLevel(Space space) {
        this.spaceDomainService.fillSpaceBySpaceLevel(space);
    }

    /**
     * 校验空间权限
     *
     * @param loginUser 登录用户
     * @param space     空间
     */
    @Override
    public void checkSpaceAuth(User loginUser, Space space) {
        this.spaceDomainService.checkSpaceAuth(loginUser, space);
    }
}




