package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.blog.pojo.bo.SettingItemBO;
import com.tothefor.blog.service.BlogSettingService;
import com.tothefor.blog.pojo.vo.SettingVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 站点配置后台管理接口 */
@RestController
@RequestMapping("/api/admin/settings")
@RequiredArgsConstructor
public class BlogSettingController {

    private final BlogSettingService settingService;

    /**
     * 查询全部配置。
     *
     * @return 配置出参列表
     */
    @GetMapping("/list")
    public List<SettingVO> list() {
        return settingService.listSettings();
    }

    /**
     * 批量保存配置。
     *
     * @param items 配置项列表
     * @return 空结果
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping
    public void save(@RequestBody List<SettingItemBO> items) {
        settingService.saveItems(items);
    }
}
