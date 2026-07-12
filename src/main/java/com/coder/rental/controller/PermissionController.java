package com.coder.rental.controller;

import com.coder.rental.entity.Permission;
import com.coder.rental.service.IPermissionService;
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
@RequestMapping("/rental/permission")
public class PermissionController {
    @Resource
    private IPermissionService permissionService;

    @GetMapping
    public Result list(){
        return Result.success(permissionService.selectList());
    }

    @GetMapping("tree")
    public Result tree(){
        return Result.success(permissionService.selectTree());
    }

    @PostMapping
    public Result save(@RequestBody Permission permission){
        return permissionService.save(permission) ? Result.success() : Result.fail();
    }

    @PutMapping
    public Result update(@RequestBody Permission permission){
        return permissionService.updateById(permission) ? Result.success() : Result.fail();
    }

    @DeleteMapping("/{id}")
    public Result delete(@PathVariable Integer id){
        return permissionService.removeById(id) ? Result.success() : Result.fail();
    }

    @GetMapping("hasChildren/{id}")
    public Result hasChildren(@PathVariable Integer id){
        return permissionService.hasChildren(id) ? Result.success().setMsg("有"):Result.success().setMsg("无");
    }
}
