package com.exam.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.exam.common.BizException;
import com.exam.entity.SysMenu;
import com.exam.entity.SysRole;
import com.exam.entity.SysRoleMenu;
import com.exam.mapper.SysMenuMapper;
import com.exam.mapper.SysRoleMapper;
import com.exam.mapper.SysRoleMenuMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 菜单与角色授权：
 * - 登录后按角色下发两级菜单（前端侧边栏据此渲染）
 * - 角色分配菜单时隐藏「菜单管理」项，避免越权修改菜单树（需求文档硬性要求 12）
 */
@Service
public class MenuService {

    /** 分配菜单时需要隐藏的菜单路由 */
    private static final String HIDDEN_IN_ASSIGN = "/admin/menus";

    @Resource
    private SysMenuMapper menuMapper;
    @Resource
    private SysRoleMapper roleMapper;
    @Resource
    private SysRoleMenuMapper roleMenuMapper;

    /** 某角色可见的菜单树 */
    public List<Map<String, Object>> menusOfRole(String roleCode) {
        SysRole role = roleMapper.selectOne(new QueryWrapper<SysRole>().eq("code", roleCode));
        if (role == null) {
            return new ArrayList<>();
        }
        List<Long> menuIds = roleMenuMapper.selectList(new QueryWrapper<SysRoleMenu>()
                        .eq("role_id", role.getId()))
                .stream().map(SysRoleMenu::getMenuId).collect(Collectors.toList());
        if (menuIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<SysMenu> menus = menuMapper.selectList(new QueryWrapper<SysMenu>()
                .in("id", menuIds).eq("visible", 1).orderByAsc("sort"));
        return buildTree(menus);
    }

    /** 全部菜单树（菜单管理页用） */
    public List<Map<String, Object>> allTree() {
        List<SysMenu> menus = menuMapper.selectList(new QueryWrapper<SysMenu>().orderByAsc("sort"));
        return buildTree(menus);
    }

    /** 分配菜单弹窗用的树：剔除「菜单管理」节点 */
    public List<Map<String, Object>> assignTree() {
        // 目录节点的 path 为 NULL，必须显式放行，否则 != 比较会因 NULL 语义把整层目录过滤掉
        List<SysMenu> menus = menuMapper.selectList(new QueryWrapper<SysMenu>()
                .and(w -> w.ne("path", HIDDEN_IN_ASSIGN).or().isNull("path"))
                .orderByAsc("sort"));
        return buildTree(menus);
    }

    public List<Long> roleMenuIds(Long roleId) {
        return roleMenuMapper.selectList(new QueryWrapper<SysRoleMenu>().eq("role_id", roleId))
                .stream().map(SysRoleMenu::getMenuId).collect(Collectors.toList());
    }

    /** 覆盖式保存角色菜单：先清后插，保证与前端勾选结果一致 */
    @Transactional(rollbackFor = Exception.class)
    public void saveRoleMenus(Long roleId, List<Long> menuIds) {
        if (roleMapper.selectById(roleId) == null) {
            throw new BizException("角色不存在");
        }
        roleMenuMapper.delete(new QueryWrapper<SysRoleMenu>().eq("role_id", roleId));
        if (menuIds == null) {
            return;
        }
        for (Long mid : menuIds) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(roleId);
            rm.setMenuId(mid);
            roleMenuMapper.insert(rm);
        }
    }

    public void save(SysMenu menu, boolean create) {
        if (menu.getName() == null || menu.getName().isBlank()) {
            throw new BizException("菜单名称不能为空");
        }
        if (menu.getParentId() == null) {
            menu.setParentId(0L);
        }
        if (menu.getSort() == null) {
            menu.setSort(99);
        }
        if (menu.getVisible() == null) {
            menu.setVisible(1);
        }
        if (create) {
            menu.setCreateTime(LocalDateTime.now());
            menuMapper.insert(menu);
        } else {
            menuMapper.updateById(menu);
        }
    }

    /** 删除菜单：同时清理角色关联，避免脏授权 */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        long children = menuMapper.selectCount(new QueryWrapper<SysMenu>().eq("parent_id", id));
        if (children > 0) {
            throw new BizException("请先删除下级菜单");
        }
        menuMapper.deleteById(id);
        roleMenuMapper.delete(new QueryWrapper<SysRoleMenu>().eq("menu_id", id));
    }

    /** 平铺结果按 parentId 组装成两级树 */
    private List<Map<String, Object>> buildTree(List<SysMenu> menus) {
        Map<Long, Map<String, Object>> nodes = new HashMap<>();
        for (SysMenu m : menus) {
            Map<String, Object> n = new HashMap<>();
            n.put("id", m.getId());
            n.put("name", m.getName());
            n.put("path", m.getPath());
            n.put("icon", m.getIcon());
            n.put("sort", m.getSort());
            n.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(m.getId(), n);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (SysMenu m : menus) {
            Map<String, Object> node = nodes.get(m.getId());
            Map<String, Object> parent = nodes.get(m.getParentId());
            if (m.getParentId() != null && m.getParentId() != 0 && parent != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> kids = (List<Map<String, Object>>) parent.get("children");
                kids.add(node);
            } else {
                roots.add(node);
            }
        }
        roots.sort(Comparator.comparing(o -> ((Integer) o.get("sort"))));
        return roots;
    }
}
