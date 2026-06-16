package com.coder.rental.mapper;

import com.coder.rental.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author qiushen
 * @since 2026-06-10
 */
public interface UserMapper extends BaseMapper<User> {

    List<String> selectRoleNamesByUserId(Integer userId);
}
