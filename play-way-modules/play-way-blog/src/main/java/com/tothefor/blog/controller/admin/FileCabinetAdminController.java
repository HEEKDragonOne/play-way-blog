package com.tothefor.blog.controller.admin;

import com.tothefor.blog.pojo.vo.CabinetDetailVO;
import com.tothefor.blog.pojo.vo.CabinetVO;
import com.tothefor.blog.service.FileCabinetService;
import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.core.entity.PageResult;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** 文件柜后台管理接口 */
@RestController
@RequestMapping("/api/admin/cabinet")
@RequiredArgsConstructor
public class FileCabinetAdminController {

    private final FileCabinetService cabinetService;

    /** 分页查询分享记录 */
    @GetMapping("/list")
    public PageResult<CabinetVO> list(@RequestParam(value = "pageNum", defaultValue = "1") int pageNum,
                                      @RequestParam(value = "pageSize", defaultValue = "20") int pageSize,
                                      @RequestParam(value = "keyword", required = false) String keyword,
                                      @RequestParam(value = "onlyInvalid", required = false) Boolean onlyInvalid) {
        return cabinetService.pageAdmin(pageNum, pageSize, keyword, onlyInvalid);
    }

    /** 查看分享内容（文本全文或文件元信息），不消耗取件次数 */
    @GetMapping("/{id}/content")
    public CabinetDetailVO content(@PathVariable Long id) {
        return cabinetService.getContentForAdmin(id);
    }

    /** 代理下载分享文件，不消耗取件次数 */
    @GetMapping("/{id}/download")
    public void download(@PathVariable Long id, HttpServletResponse response) throws IOException {
        FileCabinetService.CabinetFile file = cabinetService.openFileForAdmin(id);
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

    /** 手动设置分享是否可取（1-可取，0-停用不可取） */
    @PutMapping("/{id}/status/{status}")
    public void setStatus(@PathVariable Long id, @PathVariable Integer status) {
        cabinetService.setStatus(id, status);
    }

    /** 删除一条分享并清理其文件 */
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        cabinetService.delete(id);
    }

    /** 清理全部已过期或已取完的分享 */
    @PostMapping("/clear-invalid")
    @RepeatSubmit(interval = 3000, message = "请勿重复提交")
    public int clearInvalid() {
        return cabinetService.clearInvalid();
    }
}
