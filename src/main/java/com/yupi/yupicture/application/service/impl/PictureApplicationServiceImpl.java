package com.yupi.yupicture.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yupi.yupicture.domain.picture.service.PictureDomainService;
import com.yupi.yupicture.infrastructure.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.yupi.yupicture.infrastructure.exception.BusinessException;
import com.yupi.yupicture.infrastructure.exception.ErrorCode;
import com.yupi.yupicture.interfaces.dto.picture.*;
import com.yupi.yupicture.domain.picture.entity.Picture;
import com.yupi.yupicture.domain.user.entity.User;
import com.yupi.yupicture.interfaces.vo.picture.PictureVo;
import com.yupi.yupicture.application.service.PictureApplicationService;
import com.yupi.yupicture.infrastructure.mapper.PictureMapper;
import com.yupi.yupicture.application.service.UserApplicationService;
import com.yupi.yupicture.interfaces.vo.user.UserVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author wyy
 * @description 针对表【picture(图片)】的数据库操作Service实现
 * @createDate 2025-09-21 16:02:20
 */
@Service
@Slf4j
public class PictureApplicationServiceImpl extends ServiceImpl<PictureMapper, Picture>
        implements PictureApplicationService {

    @Resource
    private PictureDomainService pictureDomainService;

    @Resource
    private UserApplicationService userApplicationService;

    /**
     * 上传图片
     *
     * @param inputSource        文件输入源
     * @param pictureUploadRequest 请求体
     * @param loginUser            当前用户
     * @return 返回
     */
    @Override
    public PictureVo uploadPicture(Object inputSource, PictureUploadRequest pictureUploadRequest, User loginUser) {
       return this.pictureDomainService.uploadPicture(inputSource, pictureUploadRequest, loginUser);
    }

    /**
     * 获取查询条件
     *
     * @param pictureQueryRequest 请求体
     * @return 查询条件
     */
    @Override
    public QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest) {
        return this.pictureDomainService.getQueryWrapper(pictureQueryRequest);
    }

    /**
     * 获取单个图片封装
     *
     * @param picture 图片
     * @param request 请求
     * @return 查询结果
     */
    @Override
    public PictureVo getPictureVo(Picture picture, HttpServletRequest request) {
        //对象封装类
        PictureVo pictureVo = PictureVo.objToVo(picture);
        //关联查询用户
        Long userId = picture.getUserId();
        if (userId != null && userId > 0) {
            User user = this.userApplicationService.getUserById(userId);
            UserVo userVo = this.userApplicationService.getUserVo(user);
            pictureVo.setUser(userVo);
        }
        return pictureVo;
    }

    /**
     * 分页获取图片封装
     *
     * @param picturePage 图片分页
     * @param request     请求
     * @return 封装结果
     */
    @Override
    public Page<PictureVo> getPictureVoPage(Page<Picture> picturePage, HttpServletRequest request) {
        //获取图片列表
        List<Picture> pictureList = picturePage.getRecords();
        //封装图片
        Page<PictureVo> pictureVoPage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());
        if (CollUtil.isEmpty(pictureList)) {
            return pictureVoPage;
        }

        //对象列表 => 封装对象列表
        List<PictureVo> pictureVoList = pictureList.stream()
                .map(PictureVo::objToVo)
                .collect(Collectors.toList());
        //1、关联查询用户
        Set<Long> userIdSet = pictureList.stream().map(Picture::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = this.userApplicationService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        //2、填充信息
        pictureVoList.forEach(pictureVo -> {
            Long userId = pictureVo.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            pictureVo.setUser(this.userApplicationService.getUserVo(user));
        });
        pictureVoPage.setRecords(pictureVoList);
        return pictureVoPage;
    }

    /**
     * 图片审核
     *
     * @param pictureReviewRequest 图片审核请求
     * @param loginUser            当前用户
     */
    @Override
    public void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser) {
        this.pictureDomainService.doPictureReview(pictureReviewRequest, loginUser);
    }

    /**
     * 填充审核参数
     *
     * @param picture   图片
     * @param loginUser 当前用户
     */
    @Override
    public void fillReviewParams(Picture picture, User loginUser) {
        this.pictureDomainService.fillReviewParams(picture, loginUser);
    }

    /**
     * 批量抓取和创建图片
     *
     * @param pictureUploadByBatchRequest 图片批量上传请求
     * @param loginUser                   当前用户
     * @return 批量上传结果
     */
    @Override
    public Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest, User loginUser) {
        return this.pictureDomainService.uploadPictureByBatch(pictureUploadByBatchRequest, loginUser);
    }

    /**
     * 清理图片
     *
     * @param oldPicture 旧图片
     */
    @Async
    @Override
    public void clearPicture(Picture oldPicture) {
        this.pictureDomainService.clearPicture(oldPicture);
    }

    /**
     * 校验空间图片的权限
     *
     * @param loginUser 当前用户
     * @param picture   图片
     */
    @Override
    public void checkPictureAuth(User loginUser, Picture picture) {
        this.pictureDomainService.checkPictureAuth(loginUser, picture);
    }

    /**
     * 删除图片
     *
     * @param pictureId 图片id
     * @param loginUser 当前用户
     */
    @Override
    public void deletePicture(Long pictureId, User loginUser) {
        this.pictureDomainService.deletePicture(pictureId, loginUser);
    }

    /**
     * 编辑图片
     *
     * @param picture           图片
     * @param loginUser          当前用户
     */
    @Override
    public void editPicture(Picture picture, User loginUser) {
        this.pictureDomainService.editPicture(picture, loginUser);
    }

    /**
     * 根据颜色搜索图片
     *
     * @param spaceId   空间id
     * @param picColor  图片颜色
     * @param loginUser 当前用户
     * @return 图片列表
     */
    @Override
    public List<PictureVo> searchPictureByColor(Long spaceId, String picColor, User loginUser) {
        return this.pictureDomainService.searchPictureByColor(spaceId, picColor, loginUser);
    }

    /**
     * 批量编辑图片
     *
     * @param pictureEditByBatchRequest 图片批量编辑请求
     * @param loginUser                 当前用户
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser) {
        this.pictureDomainService.editPictureByBatch(pictureEditByBatchRequest, loginUser);
    }


    /**
     * 创建图片扩图任务
     *
     * @param createPictureOutPaintingTaskRequest 创建图片扩图任务请求
     * @param loginUser                           当前用户
     */
    @Override
    public CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser) {
        return this.pictureDomainService.createPictureOutPaintingTask(createPictureOutPaintingTaskRequest, loginUser);
    }

    /**
     * 校验图片
     *
     * @param picture 图片
     */
    @Override
    public void validPicture(Picture picture) {
        if (picture == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        picture.validPicture();
    }
}




