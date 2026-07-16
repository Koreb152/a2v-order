package com.a2v.server.entity;

import lombok.Data;

@Data
public class Result <T>{
    private Integer code;
    private String msg;
    private T data;

    public static <T> Result<T> success() {
        Result<T> result = new Result<T>();
        result.setMsg("操作成功");
        result.setCode(200);
        return result;
    }

    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<T>();
        result.setMsg("操作成功");
        result.setCode(200);
        result.setData(data);
        return result;
    }

    //系统错误 500
    public static <T> Result<T> error(){
        Result<T> result = new Result<T>();
        result.setMsg("操作错误");
        result.setCode(500);
        return result;
    }

    //自定义错误
    public static <T> Result<T> error(Integer code,String msg){
        Result<T> result = new Result<T>();
        result.setMsg(msg);
        result.setCode(code);
        return result;
    }
}
