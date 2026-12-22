package com.tothefor.core.result;


import java.util.ArrayList;
import java.util.List;

/** 分页工具类 */
public class PageList<T> {

    /**
     * 消息状态码
     */
    private int code;

    /**
     * 消息内容
     */
    private String msg;


    /**
     * 总记录数
     */
    private long totalCount;


    /**
     * 总页数
     */
    private long totalPage;

    /**
     * 当前页数据
     */
    private List<T> list;

    public PageList() {
        this.code = ResultCode.SUCCESS;
        this.totalCount = 0;
        this.totalPage = 0;
        this.list = new ArrayList<>();
    }

    public PageList(long totalCount, long pageSize, List<T> list) {
        this.code = ResultCode.SUCCESS;
        this.totalCount = totalCount;
        this.list = list;
        this.totalPage = totalPage(pageSize);
    }

    public static <T> PageList<T> of(long totalCount, long pageSize, List<T> list) {
        return new PageList<>(totalCount, pageSize, list);
    }

    /**
     * 设置总页数.
     *
     * @param pageSize 每页记录数
     * @return the int
     */
    private long totalPage(long pageSize) {
        if (totalCount < 1) {
            return 0;
        }
        return (totalCount % pageSize == 0) ? totalCount / pageSize : totalCount / pageSize + 1;
    }


    public long getTotalCount() {
        return totalCount;
    }

    public long getTotalPage() {
        return totalPage;
    }

    public List<T> getList() {
        return list;
    }
}
