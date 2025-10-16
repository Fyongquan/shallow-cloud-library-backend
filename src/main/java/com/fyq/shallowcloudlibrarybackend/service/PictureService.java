package com.fyq.shallowcloudlibrarybackend.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureUploadRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureVO;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;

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
     * @param picture:图片
     * @author FuYongquan
     * @description 验证图片
     * @date 2025/10/12 23:04
     */
    void validPicture(Picture picture);
}
