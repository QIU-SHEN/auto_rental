package com.coder.rental.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coder.rental.entity.Role;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author qiushen
 * @since 2026-07-10
 */
public interface IRoleService extends IService<Role> {
    Page<Role> selectList(Page<Role> page, Role role);

    boolean hasUser(Integer id);

    boolean delete(String ids);
}
