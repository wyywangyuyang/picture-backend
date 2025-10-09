package com.yupi.yupicturebackend.model.dto.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * 创建上传文件请求
 *
 * @author wyy
 */
@Data
public class PictureUploadRequest implements Serializable {

    /**
     * 图片id （用于修改）
     */
    private Long id;

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 文件地址
     */
    private String fileUrl;

    /**
     * 图片名称
     */
    private String picName;

    private static final long serialVersionUID = 1L;
}
