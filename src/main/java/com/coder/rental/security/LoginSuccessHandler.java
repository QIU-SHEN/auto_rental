package com.coder.rental.security;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.convert.NumberWithFormat;
import cn.hutool.core.date.DateTime;
import cn.hutool.extra.tokenizer.TokenizerUtil;
import cn.hutool.jwt.JWTPayload;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;
import com.coder.rental.entity.User;
import com.coder.rental.utils.JWTUtils;
import com.coder.rental.utils.RedisUtils;
import com.coder.rental.utils.ResultCode;
import jakarta.annotation.Resource;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户认证成功处理器
 */
@Component
public class LoginSuccessHandler implements AuthenticationSuccessHandler {

    @Resource
    private RedisUtils redisUtils;
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        //设置客户端响应内容类型为json
        response.setContentType("application/json;charset=UTF-8");
        // 从认证信息中提取用户对象
        User user = (User) authentication.getPrincipal();
        //生成token的处理
        Map<String, Object> map = new HashMap<>();
        map.put("username", user.getUsername());
        map.put("uerid", user.getId());
        String token= JWTUtils.createToken(map);
        // 解析token获取过期时间，并构建认证结果对象
        NumberWithFormat claim = (NumberWithFormat) JWTUtils.parseToken(token).getClaim(JWTPayload.EXPIRES_AT);
        long expireTime = Convert.toDate(claim).getTime();
        AuthenticationResult authenticationResult
                =new AuthenticationResult(user.getId(), ResultCode.SUCCESS,token,expireTime);
        // 将认证结果转换为JSON字符串
        String result = JSON.toJSONString(authenticationResult, SerializerFeature.DisableCircularReferenceDetect);
        // 向客户端发送认证结果
        ServletOutputStream outputStream = response.getOutputStream();
        outputStream.write(result.getBytes(StandardCharsets.UTF_8));
        outputStream.flush();
        outputStream.close();
        //把token存到radis中，设置过期时间
        String tokenKey="token:"+token;
        long nowTime = DateTime.now().getTime();
        redisUtils.set(tokenKey,token,(expireTime-nowTime)/1000);
    }
}
