package com.tothefor.goods.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.goods.entity.Goods;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 奖品定义数据访问接口 */
public interface GoodsMapper extends BaseMapper<Goods> {

    /**
     * 按业务编码与奖品编码查询奖品定义
     *
     * @param businessCode 业务编码
     * @param goodsCode    奖品编码
     */
    Goods selectByCode(@Param("businessCode") String businessCode, @Param("goodsCode") String goodsCode);

    /**
     * 查询指定业务下的全部奖品定义
     *
     * @param businessCode 业务编码
     */
    List<Goods> selectAllByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 按业务编码、名称/编码/描述关键字与状态筛选奖品定义
     *
     * @param businessCode 业务编码
     * @param keyword      名称、编码或描述关键字，可为空
     * @param status       状态：1-启用，0-禁用，null-全部
     */
    List<Goods> selectGoodsByCondition(@Param("businessCode") String businessCode,
                                       @Param("keyword") String keyword,
                                       @Param("status") Integer status);

}
