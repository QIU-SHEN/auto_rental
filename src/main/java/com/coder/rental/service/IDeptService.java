package com.coder.rental.service;

import com.coder.rental.entity.Dept;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author qiushen
 * @since 2026-06-10
 */
public interface IDeptService extends IService<Dept> {

    List<Dept> selectList(Dept dept);

    List<Dept> selectTree();
}
