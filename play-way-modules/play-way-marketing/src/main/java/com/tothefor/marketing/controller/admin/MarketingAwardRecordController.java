package com.tothefor.marketing.controller.admin;

import com.tothefor.award.bo.AwardRecordQueryBO;
import com.tothefor.award.vo.AwardRecordVO;
import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.core.entity.PageResult;
import com.tothefor.marketing.service.MarketingAwardRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台发奖记录管理接口：查询与操作按默认业务编码隔离。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@RestController
@RequestMapping("/api/admin/marketing/award-records")
@RequiredArgsConstructor
public class MarketingAwardRecordController {

    private final MarketingAwardRecordService marketingAwardRecordService;

    /**
     * 分页查询发奖记录，支持按奖池关键字、来源编码、用户、状态与时间筛选。
     *
     * @param query 查询条件
     * @return 发奖记录分页结果
     */
    @GetMapping("/list")
    public PageResult<AwardRecordVO> list(@ModelAttribute AwardRecordQueryBO query) {
        return marketingAwardRecordService.pageRecords(query);
    }

    /**
     * 按 id 查询发奖记录。
     *
     * @param recordId 发奖记录 id
     * @return 发奖记录
     */
    @GetMapping("/{recordId}")
    public AwardRecordVO get(@PathVariable Long recordId) {
        return marketingAwardRecordService.getRecord(recordId);
    }

    /**
     * 补发发放失败的记录（2 → 3）。
     *
     * @param recordId 发奖记录 id
     * @return 是否补发成功
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/{recordId}/resend")
    public boolean resend(@PathVariable Long recordId) {
        return marketingAwardRecordService.resend(recordId);
    }

}
