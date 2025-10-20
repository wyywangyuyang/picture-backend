package com.yupi.yupicture.infrastructure.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用的删除请求类
 * @author wyy
 */
@Data
public class DeleteRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    private static final long serialVersionUID = 1L;
}
