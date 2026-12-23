package com.tothefor.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tothefor.blog.pojo.entity.BlogFileCabinet;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/** 文件柜分享 Mapper */
@Mapper
public interface FileCabinetMapper extends BaseMapper<BlogFileCabinet> {

    /**
     * 原子扣减一次取件额度；已过期、已删除或次数用尽时返回 0。
     */
    int consumeView(@Param("code") String code);

    /**
     * 取件失败时返还一次额度。
     */
    int refundView(@Param("code") String code);

    /**
     * 管理端分页查询，不取文本内容大字段。
     *
     * @param page        分页参数
     * @param keyword     口令或标题关键词，可为空
     * @param onlyInvalid 只看已失效记录，可为空
     * @return 分页结果
     */
    Page<BlogFileCabinet> selectCabinetPage(Page<BlogFileCabinet> page,
                                            @Param("keyword") String keyword,
                                            @Param("onlyInvalid") Boolean onlyInvalid);

    /** 查询已过期或已达取件上限的记录，供失效清理分批处理使用 */
    List<BlogFileCabinet> selectInvalid(@Param("now") LocalDateTime now, @Param("limit") int limit);
}
