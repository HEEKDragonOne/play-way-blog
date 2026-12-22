package com.tothefor.blog.mapper;

import com.tothefor.blog.pojo.entity.SensitiveWord;
import com.tothefor.blog.enums.WordType;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 批量插入 Mapper XML 解析与 SQL 生成测试 */
class SensitiveWordMapperXmlTest {

    private static final String XML = "mapper/SensitiveWordMapper.xml";
    private static final String STMT = "com.tothefor.blog.mapper.SensitiveWordMapper.insertBatch";

    private Configuration loadConfig() throws Exception {
        Configuration config = new Configuration();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(XML)) {
            assertNotNull(in, "找不到 " + XML);
            new XMLMapperBuilder(in, config, XML, config.getSqlFragments()).parse();
        }
        return config;
    }

    private SensitiveWord word(String text, WordType type) {
        SensitiveWord e = new SensitiveWord();
        e.setWord(text);
        e.setWordType(type);
        e.setCategory("广告");
        e.setEnabled(true);
        e.setRemark("测试");
        return e;
    }

    @Test
    @DisplayName("XML 可解析且 insertBatch 语句已注册")
    void statementRegistered() throws Exception {
        Configuration config = loadConfig();
        MappedStatement ms = config.getMappedStatement(STMT);
        assertNotNull(ms, "insertBatch 语句未注册");
    }

    @Test
    @DisplayName("两条词生成单条多值 INSERT，占位符与列数匹配")
    void multiValuesSql() throws Exception {
        Configuration config = loadConfig();
        MappedStatement ms = config.getMappedStatement(STMT);
        Map<String, Object> param = new HashMap<>();
        param.put("list", List.of(word("赌博", WordType.BLACK), word("诈骗", WordType.BLACK)));

        BoundSql boundSql = ms.getBoundSql(param);
        String sql = boundSql.getSql().replaceAll("\\s+", " ").trim();

        assertTrue(sql.startsWith("INSERT INTO pw_sensitive_word"), sql);
        assertTrue(sql.contains("ON CONFLICT (word, word_type) DO NOTHING"), sql);
        // 每条 5 列：word / word_type / category / enabled / remark，两条共 10 个占位符
        assertEquals(10, countPlaceholders(sql), sql);
        assertEquals(10, boundSql.getParameterMappings().size());
    }

    @Test
    @DisplayName("枚举 WordType 按 @EnumValue 映射为字符串值")
    void enumValueMapping() throws Exception {
        Configuration config = loadConfig();
        MappedStatement ms = config.getMappedStatement(STMT);
        Map<String, Object> param = new HashMap<>();
        param.put("list", List.of(word("豁免词", WordType.WHITE)));

        BoundSql boundSql = ms.getBoundSql(param);
        Object value = boundSql.getAdditionalParameter("__frch_e_0.wordType.value");
        // MyBatis 展开 foreach 后，枚举 getValue() 应取到 @EnumValue 字符串
        List<ParameterMapping> mappings = boundSql.getParameterMappings();
        assertEquals(5, mappings.size());
        int checked = 0;
        for (ParameterMapping m : mappings) {
            if (m.getProperty().contains("wordType")) {
                Object v = boundSql.hasAdditionalParameter(m.getProperty())
                        ? boundSql.getAdditionalParameter(m.getProperty()) : null;
                assertNotNull(v, "枚举映射值为空：" + m.getProperty());
                assertEquals("WHITE", String.valueOf(v));
                checked++;
            }
        }
        assertTrue(checked > 0, "未找到 wordType 参数映射");
        // 分类值进入 SQL 参数
        assertTrue(mappings.stream().anyMatch(m -> m.getProperty().contains("category")),
                "未找到 category 参数映射");
    }

    private int countPlaceholders(String sql) {
        int n = 0;
        for (char c : sql.toCharArray()) {
            if (c == '?') n++;
        }
        return n;
    }
}
