package com.tothefor.blog.service;

import com.tothefor.blog.pojo.bo.CabinetShareBO;
import com.tothefor.blog.pojo.vo.CabinetContentVO;
import com.tothefor.blog.pojo.vo.CabinetDetailVO;
import com.tothefor.blog.pojo.vo.CabinetVO;
import com.tothefor.core.entity.PageResult;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/** 文件柜分享服务 */
public interface FileCabinetService {

    /** 分享文本内容，返回取件口令与元信息 */
    CabinetVO shareText(CabinetShareBO bo, String ip);

    /** 上传文件，返回取件口令与元信息 */
    CabinetVO uploadFile(MultipartFile file, Integer expireHours, Integer maxViews, String ip);

    /** 按口令查询分享信息，不消耗取件次数 */
    CabinetVO getInfo(String code);

    /** 按口令读取文本内容，消耗一次取件额度 */
    CabinetContentVO consumeText(String code);

    /** 按口令打开待下载文件流，消耗一次取件额度；调用方负责关闭流 */
    CabinetFile openFile(String code);

    /** 文件流传输失败时返还一次取件额度 */
    void refundView(String code);

    /** 管理端分页查询 */
    PageResult<CabinetVO> pageAdmin(int pageNum, int pageSize, String keyword, Boolean onlyInvalid);

    /** 管理端查看分享内容，不消耗取件次数 */
    CabinetDetailVO getContentForAdmin(Long id);

    /** 管理端打开待下载文件流，不消耗取件次数；调用方负责关闭流 */
    CabinetFile openFileForAdmin(Long id);

    /** 管理端手动设置分享是否可取（1-可取，0-停用不可取） */
    void setStatus(Long id, Integer status);

    /** 删除一条分享并清理对象存储文件 */
    void delete(Long id);

    /** 清理全部已过期或已取完的分享，返回清理条数 */
    int clearInvalid();

    /** 文件取件结果 */
    record CabinetFile(String title, String mimeType, Long fileSize, InputStream inputStream) {
    }
}
