package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.blog.pojo.entity.BlogSetting;
import org.apache.ibatis.annotations.Mapper;

/** 站点配置 Mapper */
@Mapper
public interface BlogSettingMapper extends BaseMapper<BlogSetting> {
}
