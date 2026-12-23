package com.tothefor.blog.mapper;

import com.tothefor.blog.enums.WordType;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 自定义 SQL 全部注册在 Mapper XML 中的测试 */
class MapperXmlRegistrationTest {

    private static final List<String> XMLS = List.of(
            "mapper/BlogArticleMapper.xml",
            "mapper/BlogArticleCategoryMapper.xml",
            "mapper/BlogArticleTagMapper.xml",
            "mapper/BlogPageSocialMapper.xml",
            "mapper/SensitiveWordMapper.xml",
            "mapper/FileCabinetMapper.xml");

    private static final List<String> STATEMENTS = List.of(
            "com.tothefor.blog.mapper.BlogArticleMapper.selectArticlePage",
            "com.tothefor.blog.mapper.BlogArticleCategoryMapper.countGroupByCategory",
            "com.tothefor.blog.mapper.BlogArticleCategoryMapper.countDistinctOfPublished",
            "com.tothefor.blog.mapper.BlogArticleCategoryMapper.insertBatch",
            "com.tothefor.blog.mapper.BlogArticleTagMapper.countGroupByTag",
            "com.tothefor.blog.mapper.BlogArticleTagMapper.countDistinctOfPublished",
            "com.tothefor.blog.mapper.BlogArticleTagMapper.countGroupByTagIds",
            "com.tothefor.blog.mapper.BlogArticleTagMapper.insertBatch",
            "com.tothefor.blog.mapper.BlogPageSocialMapper.insertBatch",
            "com.tothefor.blog.mapper.SensitiveWordMapper.insertBatch",
            "com.tothefor.blog.mapper.SensitiveWordMapper.selectEnabledWords",
            "com.tothefor.blog.mapper.FileCabinetMapper.consumeView",
            "com.tothefor.blog.mapper.FileCabinetMapper.refundView",
            "com.tothefor.blog.mapper.FileCabinetMapper.selectCabinetPage",
            "com.tothefor.blog.mapper.FileCabinetMapper.selectInvalid");

    private Configuration loadConfig() throws Exception {
        Configuration config = new Configuration();
        for (String xml : XMLS) {
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(xml)) {
                assertNotNull(in, "找不到 " + xml);
                new XMLMapperBuilder(in, config, xml, config.getSqlFragments()).parse();
            }
        }
        return config;
    }

    @Test
    @DisplayName("所有自定义 SQL 语句均注册在 Mapper XML")
    void statementsRegistered() throws Exception {
        Configuration config = loadConfig();
        for (String statement : STATEMENTS) {
            MappedStatement ms = config.getMappedStatement(statement);
            assertNotNull(ms, "语句未注册：" + statement);
        }
    }

    @Test
    @DisplayName("文章分页 XML 动态条件完整且列表不取正文")
    void articlePageSql() throws Exception {
        Configuration config = loadConfig();
        MappedStatement ms = config.getMappedStatement(
                "com.tothefor.blog.mapper.BlogArticleMapper.selectArticlePage");
        Map<String, Object> param = new HashMap<>();
        param.put("keyword", "SpringBoot");
        param.put("status", 2);
        param.put("categoryId", 3L);
        param.put("tagId", 4L);
        String sql = ms.getBoundSql(param).getSql().replaceAll("\\s+", " ").trim();
        assertTrue(sql.contains("a.title LIKE"), sql);
        assertTrue(sql.contains("a.status = ?"), sql);
        assertTrue(sql.contains("EXISTS"), sql);
        assertTrue(sql.contains("ORDER BY a.is_top DESC"), sql);
        assertFalse(sql.contains("a.content"), sql);
    }

    @Test
    @DisplayName("启用词查询 XML 按名单类型过滤")
    void enabledWordsSql() throws Exception {
        Configuration config = loadConfig();
        MappedStatement ms = config.getMappedStatement(
                "com.tothefor.blog.mapper.SensitiveWordMapper.selectEnabledWords");
        Map<String, Object> param = new HashMap<>();
        param.put("wordType", WordType.BLACK);
        String sql = ms.getBoundSql(param).getSql().replaceAll("\\s+", " ").trim();
        assertTrue(sql.contains("word_type = ?"), sql);
        assertTrue(sql.contains("enabled = true"), sql);
        assertFalse(sql.contains("SELECT *"), sql);
    }

    @Test
    @DisplayName("文件柜取件额度原子校验且列表不取文本内容")
    void fileCabinetSql() throws Exception {
        Configuration config = loadConfig();
        MappedStatement consume = config.getMappedStatement(
                "com.tothefor.blog.mapper.FileCabinetMapper.consumeView");
        String consumeSql = consume.getBoundSql(java.util.Map.of("code", "ABCDEF"))
                .getSql().replaceAll("\\s+", " ").trim();
        assertTrue(consumeSql.contains("views = views + 1"), consumeSql);
        assertTrue(consumeSql.contains("expire_time > CURRENT_TIMESTAMP"), consumeSql);
        assertTrue(consumeSql.contains("views < max_views"), consumeSql);

        MappedStatement page = config.getMappedStatement(
                "com.tothefor.blog.mapper.FileCabinetMapper.selectCabinetPage");
        Map<String, Object> param = new HashMap<>();
        param.put("keyword", "ABC");
        param.put("onlyInvalid", true);
        String pageSql = page.getBoundSql(param).getSql().replaceAll("\\s+", " ").trim();
        assertTrue(pageSql.contains("code ILIKE"), pageSql);
        assertFalse(pageSql.contains("text_content"), pageSql);
    }

    @Test
    @DisplayName("标签集合聚合 XML 按传入标签展开占位符")
    void tagIdsSql() throws Exception {
        Configuration config = loadConfig();
        MappedStatement ms = config.getMappedStatement(
                "com.tothefor.blog.mapper.BlogArticleTagMapper.countGroupByTagIds");
        Map<String, Object> param = new HashMap<>();
        param.put("tagIds", List.of(1L, 2L, 3L));
        BoundSql boundSql = ms.getBoundSql(param);
        String sql = boundSql.getSql().replaceAll("\\s+", " ").trim();
        assertTrue(sql.contains("tag_id IN ( ? , ? , ? )"), sql);
        assertTrue(sql.contains("GROUP BY tag_id"), sql);
    }
}
