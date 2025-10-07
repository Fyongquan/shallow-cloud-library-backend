package com.fyq.shallowcloudlibrarybackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import com.fyq.shallowcloudlibrarybackend.mapper.PictureMapper;
import org.springframework.stereotype.Service;

/**
* @author 付yq
* @description 针对表【picture(图片)】的数据库操作Service实现
* @createDate 2025-10-07 20:45:26
*/
@Service
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
    implements PictureService{

}




