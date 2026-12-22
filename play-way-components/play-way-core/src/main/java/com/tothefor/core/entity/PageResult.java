package com.tothefor.core.entity;

import lombok.Data;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/** 分页查询结果封装，承载当前页数据及总页数等分页元信息 */
@Data
public class PageResult<T> implements Serializable {

    /** 序列化版本号 */
    private static final long serialVersionUID = 1L;

    /**
     * 当前页数据列表，空结果时为空集合而非 null。
     */
    private List<T> records;

    /**
     * 符合条件的总记录数。
     */
    private Long total;

    /**
     * 当前页码，从 1 开始。
     */
    private Long pageNum;

    /**
     * 每页大小。
     */
    private Long pageSize;

    /**
     * 总页数，按 (total + pageSize - 1) / pageSize 向上取整；pageSize 为 0 时为 0。
     */
    private Long totalPages;

    /**
     * 创建一个空的分页结果。
     */
    public PageResult() {
    }

    /**
     * 根据查询结果创建分页对象，并自动计算总页数。
     *
     * @param records  当前页数据列表
     * @param total    总记录数
     * @param pageNum  当前页码
     * @param pageSize 每页大小，为 0 时总页数记为 0
     */
    public PageResult(List<T> records, Long total, Long pageNum, Long pageSize) {
        this.records = records;
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.totalPages = pageSize == 0 ? 0 : (total + pageSize - 1) / pageSize;
    }

    /**
     * 工厂方法：根据查询结果创建分页对象。
     *
     * @param records  当前页数据列表
     * @param total    总记录数
     * @param pageNum  当前页码
     * @param pageSize 每页大小
     * @param <T>      数据元素类型
     * @return 携带分页元信息的结果对象
     */
    public static <T> PageResult<T> of(List<T> records, Long total, Long pageNum, Long pageSize) {
        return new PageResult<>(records, total, pageNum, pageSize);
    }

    /**
     * 工厂方法：创建无数据的分页结果，总记录数与总页数均为 0。
     *
     * @param pageNum  当前页码
     * @param pageSize 每页大小
     * @param <T>      数据元素类型
     * @return 空分页结果
     */
    public static <T> PageResult<T> empty(Long pageNum, Long pageSize) {
        return new PageResult<>(Collections.emptyList(), 0L, pageNum, pageSize);
    }
}
