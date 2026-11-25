package com.exam.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.exam.common.BizException;
import com.exam.common.JwtUtil;
import com.exam.common.LoginUser;
import com.exam.entity.SysRole;
import com.exam.entity.SysUser;
import com.exam.mapper.SysRoleMapper;
import com.exam.mapper.SysUserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 账号与登录态：登录、注册、资料维护、改密码、当前用户信息（含权限点与动态菜单）
 */
@Slf4j
@Service
public class AuthService {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    @Resource
    private SysUserMapper userMapper;
    @Resource
    private SysRoleMapper roleMapper;
    @Resource
    private JwtUtil jwtUtil;
    @Resource
    private MenuService menuService;

    /**
     * 登录：账号或手机号均可，成功后回写最后登录时间
     */
    public Map<String, Object> login(String account, String password) {
        if (account == null || password == null || account.isBlank()) {
            throw new BizException("请输入账号与密码");
        }
        SysUser user = userMapper.selectOne(new QueryWrapper<SysUser>()
                .eq("username", account.trim())
                .or()
                .eq("phone", account.trim())
                .last("limit 1"));
        if (user == null) {
            throw new BizException(401, "账号不存在，请检查后重试");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(403, "账号已被禁用，请联系机构管理员");
        }
        if (!ENCODER.matches(password, user.getPassword())) {
            throw new BizException(401, "密码错误，请重新输入");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        String token = jwtUtil.create(user.getId(), user.getUsername(), user.getRoleCode());
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userInfo", brief(user));
        data.put("permissions", permissions(user.getRoleCode()));
        data.put("menus", menuService.menusOfRole(user.getRoleCode()));
        return data;
    }

    /**
     * 考生自助注册：账号即手机号，默认头像取种子图
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> register(String username, String password, String realName, String phone) {
        if (username == null || username.isBlank() || password == null || password.length() < 6) {
            throw new BizException("账号必填，密码不少于 6 位");
        }
        if (realName == null || realName.isBlank()) {
            throw new BizException("请填写真实姓名");
        }
        Long exists = userMapper.selectCount(new QueryWrapper<SysUser>().eq("username", username.trim()));
        if (exists > 0) {
            throw new BizException("该账号已被注册，请更换");
        }
        if (phone != null && !phone.isBlank()) {
            Long phoneExists = userMapper.selectCount(new QueryWrapper<SysUser>().eq("phone", phone.trim()));
            if (phoneExists > 0) {
                throw new BizException("该手机号已注册，可直接登录");
            }
        }
        SysUser user = new SysUser();
        user.setUsername(username.trim());
        user.setPassword(ENCODER.encode(password));
        user.setRealName(realName.trim());
        user.setPhone(phone == null ? null : phone.trim());
        user.setAvatar("/uploads/seed/avatar/06.jpg");
        user.setRoleCode("CANDIDATE");
        user.setStatus(1);
        userMapper.insert(user);
        return login(username.trim(), password);
    }

    /**
     * 当前登录人资料 + 角色 + 权限点 + 菜单（前端刷新时调用，保证头像等改动即时生效）
     */
    public Map<String, Object> profile() {
        SysUser user = requireUser();
        Map<String, Object> data = new HashMap<>();
        data.put("userInfo", brief(user));
        data.put("permissions", permissions(user.getRoleCode()));
        data.put("menus", menuService.menusOfRole(user.getRoleCode()));
        data.put("roleName", roleName(user.getRoleCode()));
        return data;
    }

    /**
     * 个人信息维护：姓名、手机号、头像（头像由上传接口返回 url 后回填）
     */
    public void updateProfile(String realName, String phone, String avatar) {
        SysUser user = requireUser();
        if (realName != null && !realName.isBlank()) {
            user.setRealName(realName.trim());
        }
        if (phone != null && !phone.isBlank()) {
            Long exists = userMapper.selectCount(new QueryWrapper<SysUser>()
                    .eq("phone", phone.trim()).ne("id", user.getId()));
            if (exists > 0) {
                throw new BizException("该手机号已被其他账号使用");
            }
            user.setPhone(phone.trim());
        }
        if (avatar != null && !avatar.isBlank()) {
            user.setAvatar(avatar);
        }
        userMapper.updateById(user);
    }

    public void updatePassword(String oldPassword, String newPassword) {
        SysUser user = requireUser();
        if (!ENCODER.matches(oldPassword == null ? "" : oldPassword, user.getPassword())) {
            throw new BizException("原密码不正确");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException("新密码不少于 6 位");
        }
        user.setPassword(ENCODER.encode(newPassword));
        userMapper.updateById(user);
    }

    public SysUser requireUser() {
        Long id = LoginUser.id();
        SysUser user = id == null ? null : userMapper.selectById(id);
        if (user == null) {
            throw new BizException(401, "登录状态已失效，请重新登录");
        }
        return user;
    }

    /** 对外输出的用户信息，绝不带密码 */
    public Map<String, Object> brief(SysUser u) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("realName", u.getRealName());
        m.put("phone", u.getPhone());
        m.put("avatar", u.getAvatar());
        m.put("roleCode", u.getRoleCode());
        m.put("roleName", roleName(u.getRoleCode()));
        m.put("lastLoginAt", u.getLastLoginAt());
        return m;
    }

    public List<String> permissions(String roleCode) {
        SysRole role = roleMapper.selectOne(new QueryWrapper<SysRole>().eq("code", roleCode));
        if (role == null || role.getPermissions() == null) {
            return new ArrayList<>();
        }
        try {
            return JSON.parseArray(role.getPermissions(), String.class);
        } catch (Exception e) {
            log.warn("权限点解析失败 role={}", roleCode);
            return new ArrayList<>();
        }
    }

    public String roleName(String roleCode) {
        SysRole role = roleMapper.selectOne(new QueryWrapper<SysRole>().eq("code", roleCode));
        return role == null ? roleCode : role.getName();
    }
}
