package com.coder.rental.vo;

import com.coder.rental.entity.Permission;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 用来存储RolePermission相关信息
 */
@Data
@Accessors(chain=true)
public class RolePermissionVO {
    //原有的权限id数组
    private Object[] checkedList;

    private List<Permission> permissionList;
}
