package com.coder.rental.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.coder.rental.entity.Permission;
import com.coder.rental.entity.User;
import com.coder.rental.mapper.PermissionMapper;
import com.coder.rental.mapper.UserMapper;
import com.coder.rental.service.IPermissionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.coder.rental.utils.RouteTreeUtils;
import com.coder.rental.vo.RolePermissionVO;
import jakarta.annotation.Resource;
import lombok.val;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author qiushen
 * @since 2026-06-10
 */
@Service
public class PermissionServiceImpl extends ServiceImpl<PermissionMapper, Permission> implements IPermissionService {

    @Resource
    private UserMapper userMapper;

    @Override
    public List<Permission> selectPermissionListByUserId(Integer userId) {
        return baseMapper.selectPermissionListByUserId(userId);
    }

    @Override
    public List<Permission> selectList() {
        QueryWrapper<Permission> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByAsc("order_num");
        List<Permission> permissions = baseMapper.selectList(queryWrapper);
        return RouteTreeUtils.buildMenuTree(permissions,0);
    }

    @Override
    public List<Permission> selectTree() {
        QueryWrapper<Permission> queryWrapper = new QueryWrapper<>();
        queryWrapper.ne("permission_type", 2);
        queryWrapper.orderByAsc("order_num");
        List<Permission> permissions = baseMapper.selectList(queryWrapper);
        Permission permission = new Permission();
        permission.setId(0).setPid(-1).setPermissionLabel("根目录");
        permissions.add(permission);
        return RouteTreeUtils.buildMenuTree(permissions,-1);
    }

    @Override
    public boolean hasChildren(Integer id) {
        QueryWrapper<Permission> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("pid",id);
        return baseMapper.selectCount(queryWrapper)>0;
    }

    @Override
    public RolePermissionVO selectPermissionTree(Integer userId, Integer roleId) {

        // 根据用户 ID 查询当前登录用户信息
        User user = userMapper.selectById(userId);

        // 用于保存当前登录用户可以分配的权限列表
        List<Permission> list = null;

        /*
         * 判断当前登录用户是否为管理员：
         * 1. 如果是管理员，则可以查看并分配系统中的全部权限；
         * 2. 如果不是管理员，则只能查看并分配自己已经拥有的权限。
         */
        if (user != null && user.getIsAdmin() == 1) {

            // 管理员查询系统中的全部权限
            list = baseMapper.selectList(null);

        } else {

            // 普通用户只查询自己拥有的权限
            list = baseMapper.selectPermissionListByUserId(userId);
        }

        /*
         * 将当前用户可以分配的权限列表转换为树形结构。
         * 参数 0 表示从父节点 ID 为 0 的根节点开始构建权限树。
         */
        List<Permission> permissionList =
                RouteTreeUtils.buildMenuTree(list, 0);

        /*
         * 查询目标角色原本已经拥有的权限。
         * roleId 表示当前需要进行权限分配的角色 ID。
         */
        List<Permission> rolePermissionList =
                baseMapper.selectPermissionListByRoleId(roleId);

        /*
         * 提取当前登录用户可分配权限的 ID。
         *
         * stream().map(Permission::getId)
         * 表示将 Permission 对象转换为对应的权限 ID。
         *
         * 使用 ArrayList 包装，是因为 Stream.toList()
         * 返回的列表可能不可修改，而后面需要调用 retainAll()。
         */
        List<Integer> ids = new ArrayList<>(
                list.stream()
                        .map(Permission::getId)
                        .toList()
        );

        // 提取目标角色原本已经拥有的权限 ID
        List<Integer> ids1 = rolePermissionList.stream()
                .map(Permission::getId)
                .toList();

        /*
         * 取两个权限 ID 集合的交集：
         *
         * ids：当前登录用户可以分配的权限；
         * ids1：目标角色原本已经拥有的权限。
         *
         * 执行完成后，ids 中只保留：
         * “当前用户有权分配，并且目标角色已经拥有”的权限 ID。
         */
        ids.retainAll(ids1);

        /*
         * 将权限 ID 列表转换为 Object 数组，
         * 用于前端权限树回显已经勾选的权限节点。
         */
        Object[] array = ids.toArray();

        // 创建角色权限返回对象
        RolePermissionVO rolePermissionVO = new RolePermissionVO();

        /*
         * checkedList：
         * 目标角色原本已经勾选的权限 ID。
         *
         * permissionList：
         * 当前登录用户可以分配的完整权限树。
         */
        rolePermissionVO
                .setCheckedList(array)
                .setPermissionList(permissionList);

        // 返回角色权限树和已经勾选的权限列表
        return rolePermissionVO;
    }

}
