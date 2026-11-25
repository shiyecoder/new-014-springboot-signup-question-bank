package com.exam.common;

import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 鉴权拦截器：
 * 1) 解析 Authorization: Bearer <token>，写入 LoginUser
 * 2) 按路径前缀校验角色：/api/admin 仅 ADMIN，/api/audit 允许 AUDITOR 与 ADMIN，
 *    /api/portal 仅 CANDIDATE；未登录 401，角色不符 403
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Resource
    private JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        String token = request.getHeader("Authorization");
        if (token == null || !token.startsWith("Bearer ")) {
            write(response, 401, "未登录或登录已过期");
            return false;
        }
        LoginUser user;
        try {
            Claims c = jwtUtil.parse(token.substring(7));
            user = new LoginUser();
            user.setUserId(Long.valueOf(c.getSubject()));
            user.setUsername((String) c.get("username"));
            user.setRoleCode((String) c.get("role"));
            LoginUser.set(user);
        } catch (Exception e) {
            write(response, 401, "登录令牌无效，请重新登录");
            return false;
        }

        String role = user.getRoleCode();
        if (uri.startsWith("/api/admin/") && !"ADMIN".equals(role)) {
            write(response, 403, "无权限访问机构管理接口");
            return false;
        }
        if (uri.startsWith("/api/audit/") && !("AUDITOR".equals(role) || "ADMIN".equals(role))) {
            write(response, 403, "无权限访问审核工作台接口");
            return false;
        }
        // 刷题与模考是考生专属；机构端只做题库维护，不参与作答
        if ((uri.startsWith("/api/practice/") || uri.startsWith("/api/mock-exam/")
                || uri.startsWith("/api/question/")) && !"CANDIDATE".equals(role)) {
            write(response, 403, "该接口仅考生可使用");
            return false;
        }
        // 通过率统计：机构与审核员都可查
        if (uri.startsWith("/api/stat/") && !("ADMIN".equals(role) || "AUDITOR".equals(role))) {
            write(response, 403, "无权限查看统计数据");
            return false;
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        LoginUser.clear();
    }

    private void write(HttpServletResponse response, int code, String msg) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + code + ",\"message\":\"" + msg + "\",\"data\":null}");
    }
}
