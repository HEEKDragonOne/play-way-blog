package com.tothefor.blog.controller.admin;

import com.tothefor.core.annotation.RepeatSubmit;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.blog.pojo.bo.SensitiveWordBatchBO;
import com.tothefor.blog.pojo.bo.SensitiveWordQueryBO;
import com.tothefor.blog.pojo.bo.SensitiveWordSaveBO;
import com.tothefor.sensitive.core.SensitiveWordEngine;
import com.tothefor.blog.enums.WordType;
import com.tothefor.blog.service.SensitiveWordService;
import com.tothefor.blog.pojo.vo.SensitiveWordVO;
import com.tothefor.blog.util.SensitiveWordTxtParser;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 敏感词后台管理接口（需后台登录） */
@RestController
@RequestMapping("/api/admin/sensitive-words")
@RequiredArgsConstructor
public class SensitiveWordController {

    private final SensitiveWordService wordService;
    private final SensitiveWordEngine engine;

    /**
     * 查询名单列表（支持按类型、关键词筛选）。
     */
    @GetMapping("/list")
    public List<SensitiveWordVO> list(SensitiveWordQueryBO query) {
        return wordService.list(query);
    }

    /**
     * 按类型查询全部启用词（供前端下拉/预览）。
     */
    @GetMapping("/words")
    public List<String> words(@RequestParam WordType wordType) {
        return wordService.listEnabledWords(wordType);
    }

    /**
     * 查询已使用的全部分类（供新增/导入时选择或输入新类型）。
     */
    @GetMapping("/categories")
    public List<String> categories() {
        return wordService.listCategories();
    }

    /**
     * 统计黑名单、白名单启用数量。
     */
    @GetMapping("/stats")
    public Map<String, Long> stats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("black", wordService.countEnabled(WordType.BLACK));
        stats.put("white", wordService.countEnabled(WordType.WHITE));
        return stats;
    }

    /**
     * 新增单个词。
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping
    public Long create(@RequestBody SensitiveWordSaveBO bo) {
        return wordService.create(bo);
    }

    /**
     * 编辑词。
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody SensitiveWordSaveBO bo) {
        wordService.update(id, bo);
    }

    /**
     * 删除词。
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        wordService.delete(id);
    }

    /**
     * 启用/停用词。
     */
    @PutMapping("/{id}/enabled")
    public void toggleEnabled(@PathVariable Long id, @RequestParam boolean enabled) {
        wordService.toggleEnabled(id, enabled);
    }

    /**
     * 按名单类型一键启用/停用全部词。
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PutMapping("/enabled/all")
    public Integer setEnabledAll(@RequestParam("wordType") WordType wordType,
                                 @RequestParam("enabled") boolean enabled) {
        return wordService.setEnabledAll(wordType, enabled);
    }

    /**
     * 批量导入。
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/batch")
    public Integer batchImport(@RequestBody SensitiveWordBatchBO bo) {
        return wordService.batchImport(bo);
    }

    /**
     * 从 txt 文件导入（每行一个词，自动去重并跳过已存在）。
     */
    @RepeatSubmit(interval = 3000, message = "请勿重复提交，请稍后再试")
    @PostMapping("/import-txt")
    public Integer importTxt(@RequestParam("file") MultipartFile file,
                             @RequestParam("wordType") WordType wordType,
                             @RequestParam(value = "category", required = false) String category,
                             @RequestParam(value = "remark", required = false) String remark) {
        if (file == null || file.isEmpty()) {
            throw new BizRuntimeException("请选择要导入的 txt 文件");
        }
        if (wordType == null) {
            throw new BizRuntimeException("名单类型不能为空");
        }
        SensitiveWordBatchBO bo = new SensitiveWordBatchBO();
        bo.setWordType(wordType);
        bo.setCategory(category);
        bo.setRemark(remark);
        bo.setWords(readWords(file));
        return wordService.batchImport(bo);
    }

    /**
     * 手动刷新词库（从数据库重载，实时生效）。
     */
    @PostMapping("/reload")
    public void reload() {
        wordService.reloadEngine();
    }

    /**
     * 检测文本：返回是否命中及命中的敏感词，供后台验证词库效果。
     */
    @PostMapping("/check")
    public Map<String, Object> check(@RequestBody String text) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("hit", engine.contains(text));
        result.put("words", engine.findAll(text));
        result.put("replaced", engine.replace(text));
        return result;
    }

    /** 读取 txt 文件并解析词列表。 */
    private List<String> readWords(MultipartFile file) {
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase().endsWith(".txt")) {
            throw new BizRuntimeException("仅支持导入 .txt 文本文件");
        }
        try {
            return new ArrayList<>(SensitiveWordTxtParser.parseWords(
                    SensitiveWordTxtParser.decodeTxt(file.getBytes())));
        } catch (IOException e) {
            throw new BizRuntimeException("读取 txt 文件失败：" + e.getMessage());
        }
    }
}
