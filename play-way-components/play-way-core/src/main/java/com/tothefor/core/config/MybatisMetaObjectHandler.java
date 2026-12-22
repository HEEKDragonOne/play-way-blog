package com.tothefor.core.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;

/** MyBatis-Plus 审计字段自动填充：插入时填充 createTime / updateTime，更新时刷新 updateTime */
public class MybatisMetaObjectHandler implements MetaObjectHandler {

    /** 创建时间字段名 */
    private static final String CREATE_TIME = "createTime";

    /** 更新时间字段名 */
    private static final String UPDATE_TIME = "updateTime";

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        if (metaObject.hasSetter(CREATE_TIME) && getFieldValByName(CREATE_TIME, metaObject) == null) {
            setFieldValByName(CREATE_TIME, now, metaObject);
        }
        if (metaObject.hasSetter(UPDATE_TIME) && getFieldValByName(UPDATE_TIME, metaObject) == null) {
            setFieldValByName(UPDATE_TIME, now, metaObject);
        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        if (metaObject.hasSetter(UPDATE_TIME)) {
            setFieldValByName(UPDATE_TIME, LocalDateTime.now(), metaObject);
        }
    }
}
