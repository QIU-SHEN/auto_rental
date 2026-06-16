package com.coder.rental.utils;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 统一返回结果
 */
@Data
@Accessors(chain = true)
public class Result<T> {
    private Integer code;
    private String msg;
    private Boolean success;
    private T data;

    public Result() {}

    /**
     * 增加、删除、修改操作成功方法
     * @return
     * @param <T>
     */
    public static <T> Result<T> success() {
        return new Result<T>().setSuccess(true)
                .setCode(ResultCode.SUCCESS).setMsg("操作成功");
    }

    /**
     * 查询成功方法
     * @param data
     * @return
     * @param <T>
     */
    public static <T> Result<T> success(T data) {
        return new Result<T>().setSuccess(true)
                .setCode(ResultCode.SUCCESS)
                .setMsg("操作成功").setData(data);
    }

    /**
     * 失败方法
     * @return
     * @param <T>
     */
    public static <T> Result<T> fail() {
        return new Result<T>().setSuccess(false)
                .setCode(ResultCode.ERROR).setMsg("操作失败");
    }
}
