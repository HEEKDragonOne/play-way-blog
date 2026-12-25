package com.tothefor.marketing.service;

import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.entity.PageResult;

/** 后台发奖记录管理服务 */
public interface MarketingAwardRecordService {

    /**
     * 分页查询发奖记录
     *
     * @param query 查询条件，业务编码由服务端强制填充
     */
    PageResult<AwardRecordVO> pageRecords(AwardRecordQueryBO query);

    /**
     * 按 id 查询发奖记录
     *
     * @param recordId 发奖记录 id
     */
    AwardRecordVO getRecord(Long recordId);

    /**
     * 补发发放失败的记录，返回是否成功
     *
     * @param recordId 发奖记录 id
     */
    boolean resend(Long recordId);
}
