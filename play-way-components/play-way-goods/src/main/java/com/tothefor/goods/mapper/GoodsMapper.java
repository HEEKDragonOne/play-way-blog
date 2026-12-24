package com.tothefor.goods.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tothefor.goods.entity.Goods;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 奖品定义数据访问接口，提供按业务范围与编码的查询。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface GoodsMapper extends BaseMapper<Goods> {

    /**
     * 按业务编码与表主键查询奖品定义，主键指 pw_goods.id，不是 goods_code。
     *
     * @param businessCode 业务编码，不能为空
     * @param goodsId    奖品定义主键（pw_goods.id），不是奖品编码
     * @return 奖品实体，不存在时返回 null
     */
    Goods selectByBusinessCodeAndId(@Param("businessCode") String businessCode, @Param("goodsId") Long goodsId);

    /**
     * 查询指定业务下的启用奖品。
     *
     * @param businessCode 业务编码，不能为空
     * @return 奖品实体列表，无数据时返回空列表
     */
    List<Goods> selectByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 按业务编码与奖品编码查询奖品定义，编码指 goods_code，不是表主键 id。
     *
     * @param businessCode 业务编码，不能为空
     * @param goodsCode  奖品编码（goods_code），不是奖品主键
     * @return 奖品实体，不存在时返回 null
     */
    Goods selectByCode(@Param("businessCode") String businessCode, @Param("goodsCode") String goodsCode);

    /**
     * 按业务编码与奖品编码查询奖品定义（含已禁用），供道具记录登记校验与名称快照使用。
     *
     * @param businessCode 业务编码，不能为空
     * @param goodsCode    奖品编码（goods_code）
     * @return 奖品实体，不存在时返回 null
     */
    Goods selectByBusinessCodeAndCode(@Param("businessCode") String businessCode, @Param("goodsCode") String goodsCode);

    /**
     * 查询指定业务下的全部奖品定义（含已禁用），供后台管理使用。
     *
     * @param businessCode 业务编码，不能为空
     * @return 奖品实体列表，无数据时返回空列表
     */
    List<Goods> selectAllByBusinessCode(@Param("businessCode") String businessCode);

    /**
     * 按业务编码、名称/编码/描述关键字与状态筛选奖品定义
     *
     * @param businessCode 业务编码，不能为空
     * @param keyword      名称、编码或描述关键字，可为空
     * @param status       状态：1-启用，0-禁用，null-全部
     * @return 奖品实体列表
     */
    List<Goods> selectGoodsByCondition(@Param("businessCode") String businessCode,
                                       @Param("keyword") String keyword,
                                       @Param("status") Integer status);

    /**
     * 按业务编码与主键删除奖品定义，避免跨业务误删。
     *
     * @param businessCode 业务编码，不能为空
     * @param goodsId     奖品定义主键（pw_goods.id）
     * @return 影响行数
     */
    int deleteByBusinessCodeAndId(@Param("businessCode") String businessCode, @Param("goodsId") Long goodsId);

}
