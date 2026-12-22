package com.tothefor.core.util;

import io.github.linpeilie.Converter;
import io.github.linpeilie.mapstruct.SpringContextUtils4Msp;
import org.springframework.context.ApplicationContext;

import java.util.ArrayList;
import java.util.List;

import java.util.Objects;
/** 基于 MapStruct Plus 的对象转换工具，优先使用 Spring 容器中的 Converter */
public final class MapstructUtils {

    /**
     * 非 Spring 环境下使用的本地转换器。
     */
    private static final Converter FALLBACK_CONVERTER = new Converter();

    private MapstructUtils() {
    }

    /**
     * 获取可用的 Converter：优先取 Spring Bean，不可用时回退到本地实例。
     *
     * @return Spring 容器中的 Converter 或本地兜底 Converter
     */
    private static Converter converter() {
        try {
            ApplicationContext context = SpringContextUtils4Msp.getApplicationContext();
            if (Objects.nonNull(context)) {
                Converter bean = SpringContextUtils4Msp.getBean(Converter.class);
                if (Objects.nonNull(bean)) {
                    return bean;
                }
            }
        } catch (Exception ignored) {
            // 非 Spring 环境使用本地 Converter
        }
        return FALLBACK_CONVERTER;
    }

    /**
     * 将源对象转换为目标类型。
     *
     * @param source 源对象
     * @param desc   目标类型
     * @param <T>    源对象类型
     * @param <V>    目标对象类型
     * @return 转换后的对象；source 或 desc 为 null 时返回 null
     */
    public static <T, V> V convert(T source, Class<V> desc) {
        if (!Objects.nonNull(source) || !Objects.nonNull(desc)) {
            return null;
        }
        return converter().convert(source, desc);
    }

    /**
     * 将源对象列表转换为目标类型列表，逐元素转换。
     *
     * @param sourceList 源对象列表
     * @param desc       目标元素类型
     * @param <T>        源对象类型
     * @param <V>        目标对象类型
     * @return 转换后的列表；sourceList 或 desc 为 null 时返回 null
     */
    public static <T, V> List<V> convert(List<T> sourceList, Class<V> desc) {
        if (!Objects.nonNull(sourceList) || !Objects.nonNull(desc)) {
            return null;
        }
        List<V> result = new ArrayList<>(sourceList.size());
        for (T source : sourceList) {
            result.add(convert(source, desc));
        }
        return result;
    }
}
