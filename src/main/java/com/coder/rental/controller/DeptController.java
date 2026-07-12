package com.coder.rental.controller;

import com.coder.rental.entity.Dept;
import com.coder.rental.service.IDeptService;
import com.coder.rental.utils.Result;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author qiushen
 * @since 2026-06-10
 */
@RestController
@RequestMapping("/rental/dept")
public class DeptController {
    @Resource
    private IDeptService deptService;

    @PostMapping
    public Result list(@RequestBody Dept dept){
        return Result.success().setData(deptService.selectList(dept));
    }

    @GetMapping
    public Result tree(){
        return Result.success().setData(deptService.selectTree());
    }

    @PostMapping("save")
    public Result save(@RequestBody Dept dept){
        return deptService.save(dept)?Result.success():Result.fail();
    }

    @PutMapping
    public Result update(@RequestBody Dept dept){
        return deptService.updateById(dept)?Result.success():Result.fail();
    }

    @DeleteMapping("/{id}")
    public Result delete(@RequestBody Dept dept){
        return deptService.removeById(dept)?Result.success():Result.fail();
    }
}
