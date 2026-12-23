package com.tothefor.blog.controller.blog;

import com.tothefor.blog.pojo.bo.CabinetShareBO;
import com.tothefor.blog.pojo.vo.CabinetContentVO;
import com.tothefor.blog.pojo.vo.CabinetVO;
import com.tothefor.blog.service.FileCabinetService;
import com.tothefor.core.annotation.RateLimiter;
import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.core.enums.LimitType;
import com.tothefor.core.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** 文件柜公开接口：寄件与口令取件 */
@RestController
@RequestMapping("/api/blog/cabinet")
@RequiredArgsConstructor
@Validated
public class FileCabinetPortalController {

    private final FileCabinetService cabinetService;

    /** 分享文本内容，返回取件口令 */
    @PostMapping("/share")
    @RateLimiter(key = "'cabinet-share'", time = 60, count = 10, limitType = LimitType.IP,
            message = "分享太频繁，请稍后再试")
    @RepeatSubmit(interval = 3000, message = "请勿重复提交")
    public CabinetVO shareText(@Valid @RequestBody CabinetShareBO bo, HttpServletRequest request) {
        return cabinetService.shareText(bo, IpUtils.getClientIp(request));
    }

    /** 上传文件，返回取件口令 */
    @PostMapping("/upload")
    @RateLimiter(key = "'cabinet-upload'", time = 60, count = 10, limitType = LimitType.IP,
            message = "上传太频繁，请稍后再试")
    @RepeatSubmit(interval = 3000, message = "请勿重复提交")
    public CabinetVO uploadFile(@RequestParam("file") MultipartFile file,
                                @RequestParam(value = "expireHours", required = false) Integer expireHours,
                                @RequestParam(value = "maxViews", required = false) Integer maxViews,
                                HttpServletRequest request) {
        return cabinetService.uploadFile(file, expireHours, maxViews, IpUtils.getClientIp(request));
    }

    /** 按口令查询分享元信息，不消耗取件次数 */
    @GetMapping("/{code}")
    public CabinetVO getInfo(@PathVariable String code) {
        return cabinetService.getInfo(code);
    }

    /** 按口令读取文本内容，消耗一次取件额度 */
    @GetMapping("/{code}/text")
    public CabinetContentVO consumeText(@PathVariable String code) {
        return cabinetService.consumeText(code);
    }

    /** 按口令下载文件，消耗一次取件额度 */
    @GetMapping("/{code}/download")
    public void download(@PathVariable String code, HttpServletResponse response) throws IOException {
        FileCabinetService.CabinetFile file = cabinetService.openFile(code);
        String filename = URLEncoder.encode(file.title(), StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType(file.mimeType() == null
                ? "application/octet-stream" : file.mimeType());
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + filename);
        if (file.fileSize() != null && file.fileSize() >= 0) {
            response.setContentLengthLong(file.fileSize());
        }
        try (InputStream in = file.inputStream()) {
            in.transferTo(response.getOutputStream());
        }
    }
}
