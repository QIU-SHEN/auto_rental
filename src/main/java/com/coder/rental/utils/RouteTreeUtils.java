package com.coder.rental.utils;

import com.coder.rental.entity.Permission;
import com.coder.rental.vo.RouteVO;
import org.springframework.beans.BeanUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 路由树构建工具类
 * 将权限列表递归转换为前端路由树结构，用于动态菜单生成和权限控制
 *
 * @author Rental System Team
 * @version 1.0
 */
public class RouteTreeUtils {

    /**
     * 构建路由树
     * 根据父级ID递归筛选权限，构建层级路由结构
     *
     * @param permissionList 权限列表（包含所有层级的权限数据）
     * @param pid 父级权限ID，从该节点开始构建子树
     * @return 路由树列表，每个节点包含路径、组件、元信息及子路由
     */
    public static List<RouteVO> buildRouteTree(List<Permission> permissionList, int pid) {
        // 存储当前层级的路由节点
        List<RouteVO> routeVOList = new ArrayList<>();

        // 安全处理权限列表为空的情况
        Optional.ofNullable(permissionList).orElse(new ArrayList<>())
                .stream()
                // 过滤出父级ID匹配的权限（权限对象不为空且pid匹配）
                .filter(permission -> permission != null && permission.getPid() == pid)
                .forEach(permission -> {
                    // 创建路由VO并设置基本属性
                    RouteVO routeVO = new RouteVO();
                    routeVO.setPath(permission.getRoutePath());      // 路由路径
                    routeVO.setName(permission.getRouteName());      // 路由名称

                    // 判断是否为根级菜单（pid=0）
                    if (permission.getPid() == 0) {
                        // 根菜单：使用系统Layout布局组件，始终显示
                        routeVO.setComponent("Layout");
                        routeVO.setAlwaysShow(true);
                    } else {
                        // 子菜单：使用具体页面组件，根据权限动态显示
                        routeVO.setComponent(permission.getRouteUrl());
                        routeVO.setAlwaysShow(false);
                    }

                    // 设置路由元信息：菜单标题、图标、权限标识列表
                    // permissionCode使用逗号分隔，转为数组供前端进行按钮级权限控制
                    routeVO.setMeta(routeVO.new Meta(
                            permission.getPermissionLabel(),          // 菜单显示名称
                            permission.getIcon(),                     // 菜单图标
                            permission.getPermissionCode().split(",") // 权限标识数组
                    ));

                    // 递归调用：以当前权限ID作为父级ID，构建其所有子路由
                    List<RouteVO> children = buildRouteTree(permissionList, permission.getId());
                    routeVO.setChildren(children);  // 设置子路由列表（即使为空也保证children字段存在）

                    // 将构建好的路由节点添加到当前层级列表
                    routeVOList.add(routeVO);
                });

        return routeVOList;
    }

    public static List<Permission> buildMenuTree(List<Permission> list, int pid) {
        List<Permission> menuList = new ArrayList<>();
        Optional.ofNullable(list).orElse(new ArrayList<>())
                .stream()
                .filter(permission -> permission != null && permission.getPid() == pid)
                .forEach(permission -> {
                    Permission menu = new Permission();
                    BeanUtils.copyProperties(permission, menu);
                    menu.setChildren(buildMenuTree(menuList, permission.getId()));
                    menuList.add(menu);
                });
        return menuList;
    }
}