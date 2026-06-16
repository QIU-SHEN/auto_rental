package com.coder.rental.security;

import com.coder.rental.entity.Permission;
import com.coder.rental.entity.User;
import com.coder.rental.service.IPermissionService;
import com.coder.rental.service.IUserService;
import jakarta.annotation.Resource;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 自定义用户详情服务类
 * 实现Spring Security的UserDetailsService接口，用于加载用户认证和授权信息
 */
@Component
public class CustomerUserDetailsService implements UserDetailsService {

    @Resource
    private IUserService userService; // 用户服务接口，用于查询用户基本信息

    @Resource
    private IPermissionService permissionService; // 权限服务接口，用于查询用户权限列表

    /**
     * 根据用户名加载用户详细信息
     * 该方法在用户登录时由Spring Security框架自动调用
     *
     * @param username 登录时输入的用户账户名
     * @return UserDetails对象，包含用户的认证信息（密码）和授权信息（权限列表）
     * @throws UsernameNotFoundException 当用户不存在时抛出此异常
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 步骤1：根据用户名从数据库查询用户基本信息
        User user = userService.selectByUsername(username);

        // 步骤2：校验用户是否存在，若不存在则抛出异常
        if (user == null) {
            throw new UsernameNotFoundException("User not found");
        }

        // 步骤3：根据用户ID查询该用户拥有的所有权限列表
        List<Permission> permissions = permissionService.selectPermissionListByUserId(user.getId());

        // 步骤4：将查询到的权限列表设置到用户对象中（便于后续使用）
        user.setPermissionList(permissions);

        // 步骤5：将权限对象列表转换为Spring Security可识别的权限字符串数组
        // 5.1 通过Stream流处理：过滤空值 -> 提取权限编码 -> 再次过滤空值 -> 收集为列表
        List<String> list = permissions.stream()
                .filter(Objects::nonNull)               // 过滤掉空的权限对象
                .map(Permission::getPermissionCode)     // 获取每个权限对象的权限编码（如 "user:add"）
                .filter(Objects::nonNull)               // 过滤掉空的权限编码
                .toList();                              // 收集为字符串列表

        // 5.2 将权限字符串列表转换为数组（为下一步做准备）
        String[] array = list.toArray(new String[list.size()]);

        // 5.3 使用Spring Security的工具类将权限字符串数组转换为GrantedAuthority权限对象集合
        List<GrantedAuthority> authorityList = AuthorityUtils.createAuthorityList(array);

        // 步骤6：将权限集合设置到User对象中
        // User对象实现了UserDetails接口，因此可以存储授权信息供Spring Security使用
        user.setAuthorities(authorityList);

        // 步骤7：打印用户信息（便于调试和日志记录）
        System.out.println(user);

        // 步骤8：返回包含认证和授权信息的User对象
        return user;
    }
}