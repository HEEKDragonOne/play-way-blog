package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.blog.pojo.bo.PetConfigBO;
import com.tothefor.blog.service.PetConfigService;
import com.tothefor.blog.pojo.vo.PetConfigVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 看门狗配置后台管理接口 */
@RestController
@RequestMapping("/api/admin/pet-config")
@RequiredArgsConstructor
public class PetConfigController {

    private final PetConfigService petConfigService;

    /**
     * 查询看门狗配置。
     *
     * @return 配置出参
     */
    @GetMapping
    public PetConfigVO get() {
        return petConfigService.getAdminConfig();
    }

    /**
     * 保存看门狗配置。
     *
     * @param bo 配置入参
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping
    public void save(@RequestBody PetConfigBO bo) {
        petConfigService.saveConfig(bo);
    }

    /**
     * 恢复系统默认配置。
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/reset")
    public void reset() {
        petConfigService.reset();
    }
}
