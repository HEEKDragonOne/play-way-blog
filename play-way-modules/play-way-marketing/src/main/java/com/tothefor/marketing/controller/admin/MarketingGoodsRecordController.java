package com.tothefor.marketing.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.goods.bo.GoodsRecordBO;
import com.tothefor.goods.vo.GoodsIssueStatsVO;
import com.tothefor.goods.vo.GoodsRecordVO;
import com.tothefor.marketing.constant.MarketingConstants;
import com.tothefor.marketing.service.MarketingGoodsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台道具获取/消耗记录与发放统计接口：记录查询支持按业务编码隔离，新增记录仅在业务编码为空时回填默认值。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@RestController
@RequestMapping("/api/admin/marketing/records")
@RequiredArgsConstructor
public class MarketingGoodsRecordController {

    private final MarketingGoodsService marketingGoodsService;

    /**
     * 查询各道具的发放（获取）与消耗统计，发放量即 ACQUIRE 数量之和。
     *
     * @return 道具统计列表
     */
    @GetMapping("/stats")
    public List<GoodsIssueStatsVO> stats() {
        return marketingGoodsService.getIssueStats();
    }

    /**
     * 查询道具获取/消耗记录。
     *
     * @param businessCode 业务编码，可选，默认当前项目默认业务编码
     * @param goodsCode    奖品编码，可选
     * @param userId       用户ID，可选
     * @param changeType   变动类型 ACQUIRE/CONSUME，可选
     * @param limit        最大条数，可选
     * @return 记录列表
     */
    @GetMapping("/list")
    public List<GoodsRecordVO> list(@RequestParam(required = false) String businessCode,
                                    @RequestParam(required = false) String goodsCode,
                                    @RequestParam(required = false) String userId,
                                    @RequestParam(required = false) String changeType,
                                    @RequestParam(required = false) Integer limit) {
        return marketingGoodsService.listRecords(
                MarketingConstants.defaultBusinessCodeIfBlank(businessCode), goodsCode, userId, changeType, limit);
    }

    /**
     * 登记一条道具获取/消耗记录，供发奖组件或后台手动登记。
     *
     * @param bo 记录入参
     * @return 创建后的记录
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public GoodsRecordVO create(@RequestBody GoodsRecordBO bo) {
        return marketingGoodsService.createRecord(bo);
    }
}
