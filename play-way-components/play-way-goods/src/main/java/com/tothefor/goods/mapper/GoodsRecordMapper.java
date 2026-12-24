package com.tothefor.goods.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.goods.entity.GoodsRecord;
import com.tothefor.goods.vo.GoodsIssueStatsVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 道具获取/消耗记录数据访问接口。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface GoodsRecordMapper extends BaseMapper<GoodsRecord> {

    /**
     * 按业务编码汇总各道具的发放（获取）与消耗数量。
     *
     * @param businessCode 业务编码，不能为空
     * @return 按道具分组的统计结果
     */
    List<GoodsIssueStatsVO> selectStats(@Param("businessCode") String businessCode);
}
