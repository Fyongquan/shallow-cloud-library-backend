package com.fyq.shallowcloudlibrarybackend.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureEditByBatchRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.CreatePictureOutPaintingTaskRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureReviewRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureShareRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureUploadByBatchRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureUploadRequest;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.Text2ImageTaskRequest;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.Text2ImageTaskResponse;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureShareVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureVO;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * @author 付yq
 */
public interface PictureService extends IService<Picture> {

    /**
     * 上传图片
     * @param multipartfile
     * @param pictureUploadRequest
     * @param loginUser
     */
    PictureVO uploadPicture(MultipartFile multipartfile, PictureUploadRequest pictureUploadRequest, User loginUser);

    /**
     * 通过图片地址上传图片
     *
     * @param fileUrl 图片地址
     * @param pictureUploadRequest 上传请求
     * @param loginUser 当前用户
     * @return 图片视图对象
     */
    PictureVO uploadPicture(String fileUrl, PictureUploadRequest pictureUploadRequest, User loginUser);

    /**
     * 批量抓取并上传图片
     *
     * @param pictureUploadByBatchRequest 批量抓取上传请求
     * @param loginUser 当前用户
     * @return 成功上传数量
     */
    Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest, User loginUser);
    
    /**
     * @param pictureQueryRequest: 
     * @return QueryWrapper<Picture>
     * @author FuYongquan
     * @description 将查询请求转为QueryWrapper对象
     * @date 2025/10/12 23:04
     */
    QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest);

    /**
     * @param picture:图片
     * @param request:请求
     * @return PictureVO
     * @author FuYongquan
     * @description 获取单个图片封装类
     * @date 2025/10/12 23:04
     */
    PictureVO getPictureVO(Picture picture, HttpServletRequest request);

    /**
     * @param picturePage:图片分页
     * @param request:请求
     * @return Page<PictureVO>
     * @author FuYongquan
     * @description 获取图片分页封装类
     * @date 2025/10/12 23:04
     */
    Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request);

    /**
     * 按颜色搜索图片
     *
     * @param spaceId 空间 id
     * @param picColor 主色调
     * @param loginUser 当前用户
     * @return 图片列表
     */
    List<PictureVO> searchPictureByColor(Long spaceId, String picColor, User loginUser);

    /**
     * 批量编辑图片
     *
     * @param pictureEditByBatchRequest 批量编辑请求
     * @param loginUser 当前用户
     */
    void editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser);

    /**
     * 创建 AI 扩图任务
     *
     * @param createPictureOutPaintingTaskRequest 创建请求
     * @param loginUser 当前用户
     * @return 扩图任务响应
     */
    CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser);

    Text2ImageTaskResponse createText2ImageTask(Text2ImageTaskRequest text2ImageTaskRequest, User loginUser);

    PictureShareVO createPictureShare(PictureShareRequest pictureShareRequest, User loginUser);

    boolean verifyPictureShareCode(Picture picture, String shareCode);

    /**
     * @param picture:图片
     * @author FuYongquan
     * @description 验证图片
     * @date 2025/10/12 23:04
     */
    void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser);

    void fillReviewParams(Picture picture, User loginUser);

    void validPicture(Picture picture);
}
