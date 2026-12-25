package com.tothefor.marketing.service;

import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.entity.PageResult;

/**
 * 后台发奖记录管理服务：业务编码固定为当前项目，并对按 id 的操作做归属隔离。
 *
 * @author DragonOne
 * @since 1.0.0
 */
public interface MarketingAwardRecordService {

    /**
     * 分页查询发奖记录
     *
     * @param query 查询条件，业务编码由服务端强制填充
     * @return 发奖记录分页结果
     */
    PageResult<AwardRecordVO> pageRecords(AwardRecordQueryBO query);

    /**
     * 按 id 查询发奖记录
     *
     * @param recordId 发奖记录 id
     * @return 发奖记录
     */
    AwardRecordVO getRecord(Long recordId);

    /**
     * 补发发放失败的记录（2 → 3）
     *
     * @param recordId 发奖记录 id
     * @return 是否补发成功
     */
    boolean resend(Long recordId);
}
