package com.tothefor.blog.service;

import com.tothefor.blog.pojo.bo.SensitiveWordBatchBO;
import com.tothefor.blog.pojo.bo.SensitiveWordQueryBO;
import com.tothefor.blog.pojo.bo.SensitiveWordSaveBO;
import com.tothefor.blog.enums.WordType;
import com.tothefor.blog.pojo.vo.SensitiveWordVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/** 敏感词名单管理服务 */
public interface SensitiveWordService {

    /**
     * 按条件查询名单列表。
     */
    List<SensitiveWordVO> list(SensitiveWordQueryBO query);

    /**
     * 查询指定名单类型下启用中的词。
     */
    List<String> listEnabledWords(WordType wordType);

    /**
     * 新增单个词。
     *
     * @return 新记录ID
     */
    Long create(SensitiveWordSaveBO bo);

    /**
     * 编辑词。
     */
    void update(Long id, SensitiveWordSaveBO bo);

    /**
     * 删除词。
     */
    void delete(Long id);

    /**
     * 启用/停用词。
     */
    void toggleEnabled(Long id, boolean enabled);

    /**
     * 按名单类型批量启用/停用全部词。
     *
     * @return 实际更新的条数
     */
    int setEnabledAll(WordType wordType, boolean enabled);

    /**
     * 批量导入（已存在的词跳过）。
     *
     * @return 实际新增条数
     */
    int batchImport(SensitiveWordBatchBO bo);

    /**
     * 从 txt 文件导入（每行一个词，自动去重并跳过已存在）。
     *
     * @return 实际新增条数
     */
    int importFromTxt(MultipartFile file, WordType wordType, String category, String remark);

    /**
     * 查询已使用的全部分类（去重、去空）。
     */
    List<String> listCategories();

    /**
     * 统计指定类型启用中的词数量。
     */
    long countEnabled(WordType type);

    /**
     * 刷新检测引擎词库（从数据库重载）。
     */
    void reloadEngine();
}
