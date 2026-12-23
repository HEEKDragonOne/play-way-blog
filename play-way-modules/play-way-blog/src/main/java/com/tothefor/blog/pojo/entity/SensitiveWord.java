package com.tothefor.blog.pojo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tothefor.blog.enums.WordType;
import com.tothefor.blog.pojo.vo.SensitiveWordVO;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/** 敏感词实体，对应表 pw_sensitive_word */
@Data
@TableName("pw_sensitive_word")
@AutoMapper(target = SensitiveWordVO.class)
public class SensitiveWord implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 主键ID，自增 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 词内容 */
    @TableField("word")
    private String word;

    /** 名单类型：BLACK 黑名单 / WHITE 白名单 */
    @TableField("word_type")
    private WordType wordType;

    /** 词分类：广告、军火等违规类型，可为空 */
    @TableField("category")
    private String category;

    /** 是否启用：true 生效，false 停用（停用不参与词库加载） */
    @TableField("enabled")
    private Boolean enabled;

    /** 备注（来源、分类说明等） */
    @TableField("remark")
    private String remark;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
