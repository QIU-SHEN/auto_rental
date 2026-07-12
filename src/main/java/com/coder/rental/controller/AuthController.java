package com.coder.rental.controller;

import cn.hutool.core.convert.NumberWithFormat;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWTPayload;
import com.coder.rental.entity.Permission;
import com.coder.rental.entity.User;
import com.coder.rental.security.CustomerAuthticationException;
import com.coder.rental.service.IUserService;
import com.coder.rental.utils.JWTUtils;
import com.coder.rental.utils.RedisUtils;
import com.coder.rental.utils.Result;
import com.coder.rental.utils.RouteTreeUtils;
import com.coder.rental.vo.RouteVO;
import com.coder.rental.vo.TokenVO;
import com.coder.rental.vo.UserInfoVO;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.val;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 认证控制器
 * 处理与用户认证相关的请求，包括Token刷新等操作
 *
 * 核心功能：
 * 1. Token刷新：在Token即将过期时，使用旧Token换取新Token
 * 2. 清理旧Token：刷新成功后，删除Redis中的旧Token，防止被重复使用
 * 3. 返回新Token及其过期时间，供客户端更新本地存储
 *
 * @author Rental System Team
 * @version 1.0
 */
@RestController
@RequestMapping("/rental/auth/")
public class AuthController {

    /**
     * Redis工具类
     * 用于Token的存储、查询和删除操作
     * Token存储格式：key = "token:{token值}", value = {token值}
     */
    @Resource
    private RedisUtils redisUtils;

    @Resource
    private IUserService userService;

    /**
     * Token刷新接口
     * 在用户Token即将过期时调用，使用当前有效的Token换取一个新的Token
     * @param request HTTP请求对象，用于获取旧Token
     * @return Result 包含新Token和过期时间的响应结果
     */
    @PostMapping("/refreshToken")
    public Result refreshToken(HttpServletRequest request) {
        //提取旧Token
        String token = request.getHeader("token");
        if (StrUtil.isEmpty(token)) {
            token = request.getParameter("token");
        }
        // 从Spring Security上下文获取认证信息
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // 从认证信息中获取UserDetails对象（包含用户名、密码、权限等）
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        // 使用JWT工具类解析Token，从JWT的payload中提取username字段
        String username = JWTUtils.parseToken(token)
                .getClaim("username").toString();

        String newToken = "";

        // 校验：旧Token中的用户名 与 当前登录用户的用户名 是否一致
        if (StrUtil.equals(username, userDetails.getUsername())) {
            // 构建Token payload数据
            Map<String, Object> map = new HashMap<>();
            map.put("username", userDetails.getUsername());

            newToken = JWTUtils.createToken(map);
        } else {
            throw new CustomerAuthticationException("token数据异常");
        }

        // 从新生成的Token中解析过期时间（EXPIRES_AT字段）
        // NumberWithFormat是Hutool提供的数字格式化类，用于处理JWT中的时间戳
        NumberWithFormat claim = (NumberWithFormat) JWTUtils.parseToken(newToken)
                .getClaim(JWTPayload.EXPIRES_AT);

        // 将过期时间戳转换为DateTime对象（Hutool的日期时间类）
        DateTime dateTime = (DateTime) claim.convert(DateTime.class, claim);
        long expireTime = dateTime.getTime();

        //封装返回数据
        TokenVO tokenVO = new TokenVO();
        tokenVO.setToken(newToken).setExpireTime(expireTime);

        // 删除Redis中存储的旧Token，使其立即失效
        redisUtils.del("token:" + token);

        long nowTime = DateTime.now().getTime();
        String newTokenKey = "token:" + newToken;
        long ttlSeconds = (expireTime - nowTime) / 1000;
        // 将新Token存储到Redis中，并设置过期时间（与JWT的过期时间保持一致）
        redisUtils.set(newTokenKey, newToken, ttlSeconds);

        // 返回新Token和过期时间给客户端
        return Result.success(tokenVO).setMsg("刷新token成功");
    }

    /**
     * 获取用户信息
     * @param token
     * @return
     */
    @GetMapping("/getInfo")
    public Result getUserInfo(String token) {
        //从securityContextHolder上下文中获取认证信息
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return Result.fail().setMsg("认证信息为空");
        }

        User user = (User) authentication.getPrincipal();
        /*List<String> list = userService.selectRoleName(user.getId());
        Object[] array = list.toArray();*/
        Object[] array = user.getPermissionList().stream().filter(Objects::nonNull)
                .map(Permission::getPermissionCode).toArray();
        UserInfoVO userInfoVO = new UserInfoVO(user.getId(),user.getUsername(),
                user.getAvatar(),user.getNickname(),array);
        return Result.success(userInfoVO).setMsg("获取用户信息成功");
    }

    /**
     * 获取用户菜单
     * @param token
     * @return
     */
    @GetMapping("/menuList")
    public Result getMenuList(String token) {
        //获取当前用户信息
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return Result.fail().setMsg("认证信息为空");
        }
        User user = (User) authentication.getPrincipal();
        //获取用户权限列表
        List<Permission> permissionList = user.getPermissionList();
        //获取用户菜单
        //将permission_type为2的按钮移除 不需要生成对应菜单
        permissionList.removeIf(permission -> Objects.equals(permission.getPermissionType(),2));
        List<RouteVO> routeVOList = RouteTreeUtils.buildRouteTree(permissionList, 0);
        return Result.success(routeVOList).setMsg("获取菜单列表成功");
    }

    /**
     * 登出系统
     * @param request
     * @param response
     * @return
     */
    @PostMapping("/logout")
    public Result logout(HttpServletRequest request, HttpServletResponse response) {
        String token = request.getHeader("token");
        if (StrUtil.isEmpty(token)) {
            token = request.getParameter("token");
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null) {
            //用户一旦登出系统 清除redis中token
            redisUtils.del("token:" + token);
            SecurityContextLogoutHandler handler = new SecurityContextLogoutHandler();
            handler.logout(request,response,authentication);
            return Result.success().setMsg("登出成功");
        }
        return Result.fail().setMsg("登出失败");
    }
}