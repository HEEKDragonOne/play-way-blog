package com.tothefor.marketing.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.goods.bo.GoodsBO;
import com.tothefor.goods.vo.GoodsVO;
import com.tothefor.marketing.service.MarketingGoodsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台道具管理接口：业务编码统一由服务端填充为默认项目编码，前端无需传入。
 *
 * @author DragonOne
 * @since 1.0.0
 */
@RestController
@RequestMapping("/api/admin/marketing/goods")
@RequiredArgsConstructor
public class MarketingGoodsController {

    private final MarketingGoodsService marketingGoodsService;

    /**
     * 查询道具列表（含已禁用），支持按名称/编码/描述关键字与状态由后端筛选。
     *
     * @param keyword 关键字，可选
     * @param status  状态：1-启用，0-禁用，可选
     * @return 道具列表
     */
    @GetMapping("/list")
    public List<GoodsVO> list(@RequestParam(required = false) String keyword,
                              @RequestParam(required = false) Integer status) {
        return marketingGoodsService.listGoods(keyword, status);
    }

    /**
     * 按主键查询道具。
     *
     * @param id 道具主键
     * @return 道具信息
     */
    @GetMapping("/{id}")
    public GoodsVO get(@PathVariable Long id) {
        return marketingGoodsService.getGoods(id);
    }

    /**
     * 新增道具。
     *
     * @param bo 道具入参
     * @return 创建后的道具
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public GoodsVO create(@RequestBody GoodsBO bo) {
        return marketingGoodsService.createGoods(bo);
    }

    /**
     * 编辑道具。
     *
     * @param id 道具主键
     * @param bo 道具入参
     * @return 更新后的道具
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{id}")
    public GoodsVO update(@PathVariable Long id, @RequestBody GoodsBO bo) {
        return marketingGoodsService.updateGoods(id, bo);
    }

    /**
     * 启用或禁用道具。
     *
     * @param id     道具主键
     * @param status 目标状态：1-启用，0-禁用
     * @return 状态变更后的道具
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{id}/status/{status}")
    public GoodsVO changeStatus(@PathVariable Long id, @PathVariable Integer status) {
        return marketingGoodsService.changeStatus(id, status);
    }

    /**
     * 删除道具。
     *
     * @param id 道具主键
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        marketingGoodsService.deleteGoods(id);
    }
}
