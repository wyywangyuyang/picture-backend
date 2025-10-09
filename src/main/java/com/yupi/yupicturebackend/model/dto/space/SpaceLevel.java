package com.yupi.yupicturebackend.model.dto.space;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serializable;

/**
 * 空间级别
 *
 * @author wyy
 */
@Data
@AllArgsConstructor
public class SpaceLevel implements Serializable {

    /**
     * 值
     */
    private int value;

    /**
     * 中文
     */
    private String text;

    /**
     * 最大数量
     */
    private long maxCount;

    /**
     * 最大图片体积
     */
    private long maxSize;

}
