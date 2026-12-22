package com.tothefor.blog.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.tothefor.core.BizRuntimeException;
import com.tothefor.blog.pojo.bo.SensitiveWordBatchBO;
import com.tothefor.blog.pojo.bo.SensitiveWordQueryBO;
import com.tothefor.blog.pojo.bo.SensitiveWordSaveBO;
import com.tothefor.sensitive.core.SensitiveWordEngine;
import com.tothefor.blog.pojo.entity.SensitiveWord;
import com.tothefor.blog.enums.WordType;
import com.tothefor.blog.mapper.SensitiveWordMapper;
import com.tothefor.blog.service.SensitiveWordService;
import com.tothefor.blog.pojo.vo.SensitiveWordVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 敏感词名单服务实现 */
@Service
@RequiredArgsConstructor
public class SensitiveWordServiceImpl implements SensitiveWordService {

    /** 批量插入每批条数 */
    private static final int BATCH_SIZE = 1000;

    /** 分类名称最大长度 */
    private static final int CATEGORY_MAX_LEN = 64;

    /** 归一化分类：去空白，超长截断，空值转 null。 */
    private static String normalizeCategory(String category) {
        if (!StringUtils.hasText(category)) {
            return null;
        }
        String c = category.trim();
        return c.length() > CATEGORY_MAX_LEN ? c.substring(0, CATEGORY_MAX_LEN) : c;
    }

    private final SensitiveWordMapper mapper;
    private final SensitiveWordEngine engine;

    @Override
    public List<SensitiveWordVO> list(SensitiveWordQueryBO query) {
        SensitiveWordQueryBO q = query == null ? new SensitiveWordQueryBO() : query;
        // 先归一化，避免 keyword 为 null 时 .trim() 被当作实参求值触发 NPE
        String keyword = StringUtils.hasText(q.getKeyword()) ? q.getKeyword().trim() : null;
        String category = StringUtils.hasText(q.getCategory()) ? q.getCategory().trim() : null;
        boolean uncategorized = Boolean.TRUE.equals(q.getUncategorized());
        List<SensitiveWord> list = mapper.selectList(Wrappers.<SensitiveWord>lambdaQuery()
                .eq(q.getWordType() != null, SensitiveWord::getWordType, q.getWordType())
                .eq(!uncategorized && category != null, SensitiveWord::getCategory, category)
                .and(uncategorized, w -> w.isNull(SensitiveWord::getCategory)
                        .or().eq(SensitiveWord::getCategory, ""))
                .eq(Boolean.TRUE.equals(q.getEnabledOnly()), SensitiveWord::getEnabled, true)
                .like(keyword != null, SensitiveWord::getWord, keyword)
                .select(SensitiveWord::getId, SensitiveWord::getWord, SensitiveWord::getWordType,
                        SensitiveWord::getCategory, SensitiveWord::getEnabled,
                        SensitiveWord::getRemark, SensitiveWord::getCreateTime,
                        SensitiveWord::getUpdateTime)
                .orderByDesc(SensitiveWord::getUpdateTime));
        return list.stream().map(this::toVO).toList();
    }

    @Override
    public List<String> listEnabledWords(WordType wordType) {
        if (wordType == null) {
            throw new BizRuntimeException("名单类型不能为空");
        }
        return mapper.selectEnabledWords(wordType);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SensitiveWordSaveBO bo) {
        String word = requireWord(bo);
        WordType type = requireType(bo);
        checkDuplicate(word, type, null);
        SensitiveWord entity = new SensitiveWord();
        entity.setWord(word);
        entity.setWordType(type);
        entity.setCategory(normalizeCategory(bo.getCategory()));
        entity.setEnabled(bo.getEnabled() == null || bo.getEnabled());
        entity.setRemark(bo.getRemark());
        mapper.insert(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, SensitiveWordSaveBO bo) {
        SensitiveWord entity = mapper.selectOne(Wrappers.<SensitiveWord>lambdaQuery()
                .eq(SensitiveWord::getId, id)
                .select(SensitiveWord::getId, SensitiveWord::getWord,
                        SensitiveWord::getWordType, SensitiveWord::getCategory,
                        SensitiveWord::getEnabled, SensitiveWord::getRemark), false);
        if (entity == null) {
            throw new BizRuntimeException("词不存在");
        }
        String word = requireWord(bo);
        WordType type = requireType(bo);
        checkDuplicate(word, type, id);
        entity.setWord(word);
        entity.setWordType(type);
        entity.setCategory(normalizeCategory(bo.getCategory()));
        if (bo.getEnabled() != null) {
            entity.setEnabled(bo.getEnabled());
        }
        entity.setRemark(bo.getRemark());
        mapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        mapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleEnabled(Long id, boolean enabled) {
        // 用实体承载 enabled，保证 update_time 自动填充生效
        SensitiveWord entity = mapper.selectOne(Wrappers.<SensitiveWord>lambdaQuery()
                .eq(SensitiveWord::getId, id)
                .select(SensitiveWord::getId, SensitiveWord::getEnabled), false);
        if (entity != null) {
            entity.setEnabled(enabled);
            mapper.updateById(entity);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int setEnabledAll(WordType wordType, boolean enabled) {
        if (wordType == null) {
            throw new BizRuntimeException("名单类型不能为空");
        }
        SensitiveWord entity = new SensitiveWord();
        entity.setEnabled(enabled);
        return mapper.update(entity, Wrappers.<SensitiveWord>lambdaUpdate()
                .eq(SensitiveWord::getWordType, wordType));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchImport(SensitiveWordBatchBO bo) {
        if (bo == null || bo.getWordType() == null) {
            throw new BizRuntimeException("名单类型不能为空");
        }
        if (bo.getWords() == null || bo.getWords().isEmpty()) {
            return 0;
        }
        Set<String> words = new LinkedHashSet<>();
        for (String w : bo.getWords()) {
            if (StringUtils.hasText(w)) {
                words.add(w.trim());
            }
        }
        return doImport(bo.getWordType(), normalizeCategory(bo.getCategory()), words, bo.getRemark());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importFromTxt(MultipartFile file, WordType wordType, String category, String remark) {
        if (file == null || file.isEmpty()) {
            throw new BizRuntimeException("请选择要导入的 txt 文件");
        }
        if (wordType == null) {
            throw new BizRuntimeException("名单类型不能为空");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase().endsWith(".txt")) {
            throw new BizRuntimeException("仅支持导入 .txt 文本文件");
        }
        Set<String> words = parseWords(readFile(file));
        return doImport(wordType, normalizeCategory(category), words, remark);
    }

    @Override
    public List<String> listCategories() {
        return mapper.selectList(Wrappers.<SensitiveWord>lambdaQuery()
                        .isNotNull(SensitiveWord::getCategory)
                        .select(SensitiveWord::getCategory))
                .stream().map(SensitiveWord::getCategory)
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct().sorted()
                .toList();
    }

    /**
     * 按行解析 txt 内容，去空白、去空行、去重（保持首次出现顺序）。
     */
    private static Set<String> parseWords(String text) {
        Set<String> words = new LinkedHashSet<>();
        if (!StringUtils.hasText(text)) {
            return words;
        }
        for (String line : text.split("\\r?\\n")) {
            String word = line.trim();
            if (StringUtils.hasText(word)) {
                words.add(word);
            }
        }
        return words;
    }

    /**
     * 读取 txt 字节并按 UTF-8 / GBK 解码，兼容带 BOM 的文件。
     */
    private static String decodeTxt(byte[] bytes) {
        int offset = 0;
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF) {
            offset = 3;
        }
        String utf8 = new String(bytes, offset, bytes.length - offset, StandardCharsets.UTF_8);
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            decoder.decode(ByteBuffer.wrap(bytes, offset, bytes.length - offset));
            return utf8;
        } catch (CharacterCodingException e) {
            return new String(bytes, offset, bytes.length - offset, Charset.forName("GBK"));
        }
    }

    private String readFile(MultipartFile file) {
        try {
            return decodeTxt(file.getBytes());
        } catch (IOException e) {
            throw new BizRuntimeException("读取 txt 文件失败：" + e.getMessage());
        }
    }

    /**
     * 去重入库：跳过同类型下已存在的词，分批批量插入并返回实际新增条数。
     */
    private int doImport(WordType wordType, String category, Set<String> words, String remark) {
        if (words.isEmpty()) {
            return 0;
        }
        // 只查本次待导入的词是否已存在，避免把整个词库拉进内存；分批控制 IN 参数数量
        Set<String> existingSet = new LinkedHashSet<>();
        List<String> pendingWords = new ArrayList<>(words);
        for (int i = 0; i < pendingWords.size(); i += BATCH_SIZE) {
            List<String> batch = pendingWords.subList(i, Math.min(i + BATCH_SIZE, pendingWords.size()));
            mapper.selectList(Wrappers.<SensitiveWord>lambdaQuery()
                            .eq(SensitiveWord::getWordType, wordType)
                            .in(SensitiveWord::getWord, batch)
                            .select(SensitiveWord::getWord))
                    .stream().map(SensitiveWord::getWord)
                    .forEach(existingSet::add);
        }

        List<SensitiveWord> pending = new ArrayList<>();
        for (String word : words) {
            if (existingSet.contains(word)) {
                continue;
            }
            SensitiveWord entity = new SensitiveWord();
            entity.setWord(word);
            entity.setWordType(wordType);
            entity.setCategory(category);
            entity.setEnabled(true);
            entity.setRemark(remark);
            pending.add(entity);
        }

        int inserted = 0;
        for (int i = 0; i < pending.size(); i += BATCH_SIZE) {
            inserted += mapper.insertBatch(pending.subList(i, Math.min(i + BATCH_SIZE, pending.size())));
        }
        return inserted;
    }

    @Override
    public long countEnabled(WordType type) {
        Long count = mapper.selectCount(Wrappers.<SensitiveWord>lambdaQuery()
                .eq(SensitiveWord::getWordType, type)
                .eq(SensitiveWord::getEnabled, true));
        return count == null ? 0L : count;
    }

    @Override
    public void reloadEngine() {
        reloadWordsIntoEngine();
    }

    /**
     * 从数据库读取启用的黑/白名单词库，注入到检测引擎。
     * 组件本身不感知数据库，词库来源由业务层在此提供。
     */
    private void reloadWordsIntoEngine() {
        List<String> black = mapper.selectList(Wrappers.<SensitiveWord>lambdaQuery()
                        .eq(SensitiveWord::getWordType, WordType.BLACK)
                        .eq(SensitiveWord::getEnabled, true))
                .stream().map(SensitiveWord::getWord)
                .filter(w -> w != null && !w.isBlank())
                .distinct().toList();
        List<String> white = mapper.selectList(Wrappers.<SensitiveWord>lambdaQuery()
                        .eq(SensitiveWord::getWordType, WordType.WHITE)
                        .eq(SensitiveWord::getEnabled, true))
                .stream().map(SensitiveWord::getWord)
                .filter(w -> w != null && !w.isBlank())
                .distinct().toList();
        engine.reload(black, white);
    }

    /**
     * 校验词内容非空并归一化。
     */
    private String requireWord(SensitiveWordSaveBO bo) {
        if (bo == null || !StringUtils.hasText(bo.getWord())) {
            throw new BizRuntimeException("词内容不能为空");
        }
        return bo.getWord().trim();
    }

    /**
     * 校验名单类型。
     */
    private WordType requireType(SensitiveWordSaveBO bo) {
        if (bo.getWordType() == null) {
            throw new BizRuntimeException("名单类型不能为空");
        }
        return bo.getWordType();
    }

    /**
     * 校验同一类型下词不重复。
     */
    private void checkDuplicate(String word, WordType type, Long excludeId) {
        Long count = mapper.selectCount(Wrappers.<SensitiveWord>lambdaQuery()
                .eq(SensitiveWord::getWord, word)
                .eq(SensitiveWord::getWordType, type)
                .ne(excludeId != null, SensitiveWord::getId, excludeId));
        if (count != null && count > 0) {
            throw new BizRuntimeException("该词已存在于" + (type == WordType.BLACK ? "黑名单" : "白名单") + "中");
        }
    }

    /**
     * 按ID查询，不存在抛业务异常。
     */
    private SensitiveWord getById(Long id) {
        SensitiveWord entity = id == null ? null : mapper.selectById(id);
        if (entity == null) {
            throw new BizRuntimeException("敏感词记录不存在");
        }
        return entity;
    }

    /**
     * 实体转出参。
     */
    private SensitiveWordVO toVO(SensitiveWord entity) {
        SensitiveWordVO vo = new SensitiveWordVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }
}
