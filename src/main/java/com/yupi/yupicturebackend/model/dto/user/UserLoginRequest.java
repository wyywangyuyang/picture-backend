package com.yupi.yupicturebackend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户登录请求
 *
 * @author wyy
 */
@Data
public class UserLoginRequest implements Serializable {

    private static final long serialVersionUID = 2926047212422757352L;

    /**
     * 账号
     */
    private String userAccount;

    /**
     * 密码
     */
    private String userPassword;

}
