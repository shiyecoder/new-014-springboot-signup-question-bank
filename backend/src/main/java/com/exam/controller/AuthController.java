package com.exam.controller;

import com.exam.common.LoginUser;
import com.exam.common.OpLog;
import com.exam.common.Result;
import com.exam.service.AuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 认证与个人信息：登录 / 注册 / 退出 / 资料 / 改密码
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Resource
    private AuthService authService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        return Result.ok(authService.login(body.get("username"), body.get("password")));
    }

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        return Result.ok(authService.register(body.get("username"), body.get("password"),
                body.get("realName"), body.get("phone")));
    }

    /** 无状态令牌，退出仅需前端清空；这里保留接口便于扩展黑名单 */
    @PostMapping("/logout")
    public Result<Void> logout() {
        LoginUser.clear();
        return Result.ok();
    }

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(authService.profile());
    }

    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody Map<String, String> body) {
        authService.updateProfile(body.get("realName"), body.get("phone"), body.get("avatar"));
        return Result.ok();
    }

    @PutMapping("/password")
    @OpLog(module = "个人信息", action = "修改密码")
    public Result<Void> password(@RequestBody Map<String, String> body) {
        authService.updatePassword(body.get("oldPassword"), body.get("newPassword"));
        return Result.ok();
    }

    @GetMapping("/health")
    public Result<String> health() {
        return Result.ok("ok");
    }
}
