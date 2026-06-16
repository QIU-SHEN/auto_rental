package com.coder.rental.security;

import cn.hutool.core.util.StrUtil;
import com.coder.rental.utils.JWTUtils;
import com.coder.rental.utils.RedisUtils;
import jakarta.annotation.Resource;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Token验证过滤器
 *
 * 继承OncePerRequestFilter（Spring框架提供的过滤器抽象类），确保每个请求只经过一次该过滤器
 * 在Spring Security中应用广泛，用于在请求到达Controller之前进行Token的验证和用户认证
 *
 * 核心功能：
 * 1. 拦截请求，从Header或Parameter中提取Token
 * 2. 验证Token的有效性（是否为空、是否过期、是否匹配）
 * 3. 解析Token获取用户信息并加载到Spring Security上下文中
 * 4. 对登录接口进行特殊的Token验证处理
 *
 * @author Rental System Team
 * @version 1.0
 */
@Component
public class VerifyTokenFilter extends OncePerRequestFilter {

    /**
     * 登录接口URL，从配置文件中注入
     */
    @Value("${request.login-url}")
    private String loginUrl;

    /**
     * Redis工具类，用于存储和验证Token
     * 通过Redis实现Token的分布式存储和过期管理
     */
    @Resource
    private RedisUtils redisUtils;

    /**
     * 自定义用户详情服务
     * 用于根据用户名查询用户的认证信息和权限列表
     */
    @Resource
    private CustomerUserDetailsService customerUserDetailsService;

    /**
     * 登录失败处理器
     * 当Token验证失败时，调用该处理器返回错误信息给客户端
     */
    @Resource
    private LoginFailHandler loginFailHandler;

    /**
     * 过滤器核心方法，每个请求都会经过该方法
     * OncePerRequestFilter确保该方法在一次请求中只被执行一次
     *
     * @param request  HTTP请求对象，包含请求头、参数、URI等信息
     * @param response HTTP响应对象，用于返回错误信息
     * @param filterChain 过滤器链，用于将请求传递给下一个过滤器
     * @throws ServletException Servlet异常
     * @throws IOException IO异常
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 获取当前请求的URI路径
        String url = request.getRequestURI();

        // 判断是否为登录接口
        // 登录接口需要进行Token验证（可能是刷新Token或验证旧Token的场景）
        if (!StrUtil.equals(url, loginUrl)) {
            try {
                // 执行Token验证逻辑
                validateToken(request, response);
            } catch (AuthenticationException e) {
                loginFailHandler.onAuthenticationFailure(request, response, e);
                return;
            }
        }

        doFilter(request, response, filterChain);
    }

    /**
     * 验证Token的核心逻辑
     * 包括Token的提取、校验、解析和用户认证信息的设置
     *
     * @param request  HTTP请求对象
     * @param response HTTP响应对象
     * @throws AuthenticationException 认证异常，包括Token为空、过期、错误、解析失败、用户不存在等
     */
    private void validateToken(HttpServletRequest request,
                               HttpServletResponse response) throws AuthenticationException {

        // ========== 第一步：提取Token ==========
        // 优先从请求头（Header）中获取token参数
        String token = request.getHeader("token");

        // 如果Header中没有，则尝试从请求参数（Parameter）中获取
        // 支持GET请求通过URL参数传递token的场景
        if (StrUtil.isEmpty(token)) {
            token = request.getParameter("token");
        }

        // 检查Token是否为空
        if (StrUtil.isEmpty(token)) {
            throw new CustomerAuthticationException("token为空");
        }

        // ========== 第二步：验证Token在Redis中是否存在且有效 ==========
        // 构建Redis中存储Token的Key，格式：token:{实际token值}
        String tokenKey = "token:" + token;

        // 从Redis中获取存储的Token值
        String tokenValue = redisUtils.get(tokenKey);

        // 检查Redis中是否存在该Token
        if (StrUtil.isEmpty(tokenValue)) {
            throw new CustomerAuthticationException("token已过期");
        }

        // 验证请求中的Token是否与Redis中存储的Token一致
        // 防止Token被篡改或伪造
        if (!StrUtil.equals(token, tokenValue)) {
            throw new CustomerAuthticationException("token错误");
        }

        // ========== 第三步：解析Token获取用户信息 ==========
        // 使用JWT工具类解析Token，从JWT的payload中提取username字段
        String username = JWTUtils.parseToken(token)
                .getClaim("username").toString();

        // 检查用户名是否解析成功
        if (StrUtil.isEmpty(username)) {
            throw new CustomerAuthticationException("token解析失败");
        }

        // ========== 第四步：根据用户名加载用户详情 ==========
        // 调用自定义的UserDetailsService查询用户信息（包括密码和权限）
        UserDetails userDetails = customerUserDetailsService.loadUserByUsername(username);

        // 检查用户是否存在
        if (userDetails == null) {
            throw new CustomerAuthticationException("用户不存在");
        }

        // ========== 第五步：构建Spring Security认证令牌 ==========
        // 创建UsernamePasswordAuthenticationToken对象
        // 参数说明：
        //   - 第一个参数：UserDetails对象（用户详情）
        //   - 第二个参数：凭证（通常为密码，这里传null因为Token已验证）
        //   - 第三个参数：用户的权限集合
        UsernamePasswordAuthenticationToken authenticationToken =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        // 设置认证详情，包括请求的IP地址、Session ID等信息
        // WebAuthenticationDetailsSource会根据当前请求构建Details对象
        authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        // ========== 第六步：将认证信息存入SecurityContext ==========
        // SecurityContextHolder是Spring Security的核心组件，用于存储当前线程的安全上下文
        // 将认证信息设置到SecurityContext中，后续的请求处理（如权限校验）就可以获取到当前登录用户信息
        SecurityContextHolder.getContext().setAuthentication(authenticationToken);

        // Token验证通过，用户认证信息已成功设置到Spring Security上下文
    }
}