package com.coder.rental.service;

import com.coder.rental.entity.AutoMaker;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;


/**
 * <p>
 *  服务类
 * </p>
 *
 * @author qiushen
 * @since 2026-06-10
 */
public interface IAutoMakerService extends IService<AutoMaker> {

    Page<AutoMaker> search(int start, int size, AutoMaker autoMaker);

}
