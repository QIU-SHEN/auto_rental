package com.coder.rental.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coder.rental.entity.AutoBrand;
import com.coder.rental.mapper.AutoBrandMapper;
import com.coder.rental.service.IAutoBrandService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author qiushen
 * @since 2026-06-10
 */
@Service
public class AutoBrandServiceImpl extends ServiceImpl<AutoBrandMapper, AutoBrand> implements IAutoBrandService {

    /**
     *
     * @param page
     * @param autoBrand
     * @return
     */
    @Override
    public Page<AutoBrand> searchBypage(Page<AutoBrand> page, AutoBrand autoBrand) {
        return baseMapper.searchByPage(page,autoBrand);
    }
}
