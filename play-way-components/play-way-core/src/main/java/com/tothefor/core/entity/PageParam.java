package com.tothefor.core.entity;

import lombok.Data;

import java.io.Serializable;

import java.util.Objects;
/** 分页查询参数封装，提供页码、每页大小与排序字段的默认值及安全校验 */
@Data
public class PageParam implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /** 默认当前页码：1 */
    private static final long DEFAULT_PAGE_NUM = 1L;

    /** 默认每页大小：10 */
    private static final long DEFAULT_PAGE_SIZE = 10L;

    /** 最大每页大小：100，超过时按此值截断 */
    private static final long MAX_PAGE_SIZE = 100L;

    /**
     * 当前页码，从 1 开始，小于等于 0 时按默认值 1 处理。
     */
    private Long pageNum;

    /**
     * 每页大小，必须大于 0，超过 100 时按 100 处理。
     */
    private Long pageSize;

    /**
     * 排序字段名，为空表示不排序。
     */
    private String orderBy;

    /**
     * 是否升序：true-升序，false-降序，默认降序。
     */
    private Boolean asc;

    /**
     * 创建默认分页参数：页码 1、每页 10 条、降序。
     */
    public PageParam() {
        this.pageNum = DEFAULT_PAGE_NUM;
        this.pageSize = DEFAULT_PAGE_SIZE;
        this.asc = false;
    }

    /**
     * 使用指定页码和每页大小创建分页参数，排序方式默认降序。
     *
     * @param pageNum  当前页码，从 1 开始
     * @param pageSize 每页大小
     */
    public PageParam(Long pageNum, Long pageSize) {
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.asc = false;
    }

    /**
     * 获取安全的页码，pageNum 为空或小于 1 时返回默认值 1。
     *
     * @return 有效页码，最小为 1
     */
    public long getSafePageNum() {
        if (!Objects.nonNull(pageNum) || pageNum < 1) {
            return DEFAULT_PAGE_NUM;
        }
        return pageNum;
    }

    /**
     * 获取安全的每页大小，为空或小于 1 时取默认值，超过上限时取上限。
     *
     * @return 有效每页大小，范围 [1, 100]
     */
    public long getSafePageSize() {
        if (!Objects.nonNull(pageSize) || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        if (pageSize > MAX_PAGE_SIZE) {
            return MAX_PAGE_SIZE;
        }
        return pageSize;
    }

    /**
     * 计算数据库查询偏移量，等于 (页码 - 1) × 每页大小。
     *
     * @return 查询起始行下标，从 0 开始
     */
    public long getOffset() {
        return (getSafePageNum() - 1) * getSafePageSize();
    }
}
