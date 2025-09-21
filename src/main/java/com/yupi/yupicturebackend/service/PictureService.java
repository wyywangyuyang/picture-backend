package com.yupi.yupicturebackend.service;

import com.yupi.yupicturebackend.model.dto.picture.PictureUploadRequest;
import com.yupi.yupicturebackend.model.entity.Picture;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yupi.yupicturebackend.model.entity.User;
import com.yupi.yupicturebackend.model.vo.PictureVo;
import org.springframework.web.multipart.MultipartFile;

/**
 * @author wyy
 * @description 针对表【picture(图片)】的数据库操作Service
 * @createDate 2025-09-21 16:02:20
 */
public interface PictureService extends IService<Picture> {

    /**
     * 上传图片
     *
     * @param multipartFile        文件
     * @param pictureUploadRequest 请求体
     * @param loginUser            当前用户
     * @return 返回
     */
    PictureVo uploadPicture(MultipartFile multipartFile, PictureUploadRequest pictureUploadRequest, User loginUser);

}
