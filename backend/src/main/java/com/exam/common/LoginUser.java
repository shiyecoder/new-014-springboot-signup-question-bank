package com.exam.common;

import lombok.Data;

/**
 * 登录态上下文：AuthInterceptor 解析令牌后写入，业务层用 LoginUser.id() 取当前登录人。
 * 用 ThreadLocal 保存，请求结束必须 clear()，否则线程池复用会串号。
 */
@Data
public class LoginUser {

    private Long userId;
    private String username;
    private String realName;
    private String roleCode;

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long id() {
        LoginUser u = HOLDER.get();
        return u == null ? null : u.getUserId();
    }

    public static String role() {
        LoginUser u = HOLDER.get();
        return u == null ? null : u.getRoleCode();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
