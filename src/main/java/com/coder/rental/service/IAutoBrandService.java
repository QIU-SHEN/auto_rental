package com.coder.rental.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coder.rental.entity.AutoBrand;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author qiushen
 * @since 2026-06-10
 */
public interface IAutoBrandService extends IService<AutoBrand> {
    Page<AutoBrand> searchBypage(Page<AutoBrand> page,AutoBrand autoBrand);
}
