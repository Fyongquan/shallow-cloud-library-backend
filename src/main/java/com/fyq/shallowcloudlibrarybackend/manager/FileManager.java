package com.fyq.shallowcloudlibrarybackend.manager;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.config.CosClientConfig;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.file.UploadPictureResult;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * FileManager
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Component
@Slf4j
public class FileManager {

    private CosClientConfig cosClientConfig;
    private CosManager cosManager;

    public FileManager(CosClientConfig cosClientConfig, CosManager cosManager) {
        this.cosClientConfig = cosClientConfig;
        this.cosManager = cosManager;
    }

    /**
     * @param multipartfile:
     * @param uploadPathPrefix:
     * @return UploadPictureResult
     * @author FuYongquan
     * @description 上传图片
     * @date 2025/10/12 22:54
     */
    public UploadPictureResult uploadPicture(MultipartFile multipartfile, String uploadPathPrefix){
        // 校验图片
        validPicture(multipartfile);
        // 图片上传地址
        String uuid = RandomUtil.randomString(16);
        String originFilename = multipartfile.getOriginalFilename();
        String uploadFilename = String.format("%s_%s.%s", DateUtil.formatDate(new Date()), uuid, FileUtil.getSuffix(originFilename));
        String uploadPath = String.format("%s/%s", uploadPathPrefix, uploadFilename);
        File file = null;
        try {
            // 创建临时文件
            file = File.createTempFile(uploadFilename, null);
            multipartfile.transferTo(file);
            // 上传图片
            PutObjectResult putObjectResult = cosManager.putPictureObject(uploadPath, file);
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            // 封装返回结果
            UploadPictureResult uploadPictureResult = new UploadPictureResult();
            int picWidth = imageInfo.getWidth();
            int picHeight = imageInfo.getHeight();
            double picScale = NumberUtil.round(picWidth * 1.0 / picHeight, 2).doubleValue();
            uploadPictureResult.setPicName(FileUtil.mainName(originFilename));
            uploadPictureResult.setPicWidth(picWidth);
            uploadPictureResult.setPicHeight(picHeight);
            uploadPictureResult.setPicScale(picScale);
            uploadPictureResult.setPicFormat(imageInfo.getFormat());
            uploadPictureResult.setPicSize(FileUtil.size(file));
            uploadPictureResult.setPicColor(getAverageColor(file));
            uploadPictureResult.setUrl(cosClientConfig.getHost() + "/" +uploadPath);
            return uploadPictureResult;
        } catch (IOException e) {
            log.error("图片上传到对象存储失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        }finally {
            // 删除临时文件
            this.deleteTempFile(file);
        }
    }

    /**
     * 校验图片
     *
     * @param multipartfile 文件
     */
    public void validPicture(MultipartFile multipartfile){
        ThrowUtils.throwIf(multipartfile == null, ErrorCode.PARAMS_ERROR, "上传文件不能为空");
        // 1、校验文件大小
        long fileSize = multipartfile.getSize();
        final long ONE_M = 1024 * 1024;
        ThrowUtils.throwIf(fileSize > 2 * ONE_M, ErrorCode.PARAMS_ERROR, "上传文件大小不能超过2M");
        // 2、校验文件后缀
        String fileSuffix = FileUtil.getSuffix(multipartfile.getOriginalFilename());
        // 允许上传的文件后缀
        final List<String> fileSuffixList = Arrays.asList("png", "jpg", "jpeg", "webp");
        ThrowUtils.throwIf(!fileSuffixList.contains(fileSuffix), ErrorCode.PARAMS_ERROR, "文件类型错误");
    }

    /**
     * 删除临时文件
     *
     * @param file 文件
     */
    public void deleteTempFile(File file){
        if(file == null){
            return;
        }
        // 删除临时文件
        boolean delete = file.delete();
        if(!delete){
            log.error("删除临时文件失败, 文件地址:" + file.getAbsolutePath());
        }
    }

    private String getAverageColor(File file) {
        try {
            BufferedImage image = ImageIO.read(file);
            if (image == null) {
                return null;
            }
            long red = 0L;
            long green = 0L;
            long blue = 0L;
            long count = 0L;
            int stepX = Math.max(1, image.getWidth() / 100);
            int stepY = Math.max(1, image.getHeight() / 100);
            for (int x = 0; x < image.getWidth(); x += stepX) {
                for (int y = 0; y < image.getHeight(); y += stepY) {
                    int rgb = image.getRGB(x, y);
                    red += (rgb >> 16) & 0xFF;
                    green += (rgb >> 8) & 0xFF;
                    blue += rgb & 0xFF;
                    count++;
                }
            }
            if (count == 0) {
                return null;
            }
            return String.format("#%02X%02X%02X", red / count, green / count, blue / count);
        } catch (IOException e) {
            log.warn("提取图片主色失败, file={}", file.getAbsolutePath(), e);
            return null;
        }
    }
}
