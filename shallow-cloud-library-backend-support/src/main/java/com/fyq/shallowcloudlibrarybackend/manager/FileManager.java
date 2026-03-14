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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * FileManager
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Component
@Slf4j
public class FileManager {

    @Value("${spring.servlet.multipart.max-file-size:10MB}")
    private String maxPictureFileSize;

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
            List<String> representativeColors = getRepresentativeColors(file, 5);
            uploadPictureResult.setPicColor(representativeColors.isEmpty() ? null : representativeColors.get(0));
            uploadPictureResult.setPicColorPalette(representativeColors);
            uploadPictureResult.setUrl(cosClientConfig.getHost() + "/" + uploadPath);
            return uploadPictureResult;
        } catch (IOException e) {
            log.error("图片上传到对象存储失败", e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        } finally {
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
        long maxFileSize = DataSize.parse(maxPictureFileSize).toBytes();
        ThrowUtils.throwIf(fileSize > maxFileSize, ErrorCode.PARAMS_ERROR,
                "上传文件大小不能超过" + maxPictureFileSize);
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

    private List<String> getRepresentativeColors(File file, int maxColorCount) {
        try {
            BufferedImage image = ImageIO.read(file);
            if (image == null) {
                return List.of();
            }
            Map<Integer, Long> colorCountMap = new HashMap<>();
            int stepX = Math.max(1, image.getWidth() / 100);
            int stepY = Math.max(1, image.getHeight() / 100);
            for (int x = 0; x < image.getWidth(); x += stepX) {
                for (int y = 0; y < image.getHeight(); y += stepY) {
                    Color color = new Color(image.getRGB(x, y), true);
                    if (color.getAlpha() < 32) {
                        continue;
                    }
                    int quantizedRgb = quantizeColor(color);
                    colorCountMap.merge(quantizedRgb, 1L, Long::sum);
                }
            }
            if (colorCountMap.isEmpty()) {
                return List.of();
            }
            List<Color> selectedColors = new ArrayList<>();
            return colorCountMap.entrySet().stream()
                    .sorted((entry1, entry2) -> Long.compare(entry2.getValue(), entry1.getValue()))
                    .map(entry -> new Color(entry.getKey()))
                    .filter(color -> isDistinctColor(color, selectedColors, 0.90))
                    .limit(maxColorCount)
                    .map(this::toHexColor)
                    .collect(Collectors.toList());
        } catch (IOException e) {
            log.warn("提取图片主色失败, file={}", file.getAbsolutePath(), e);
            return List.of();
        }
    }

    private int quantizeColor(Color color) {
        int red = quantizeChannel(color.getRed());
        int green = quantizeChannel(color.getGreen());
        int blue = quantizeChannel(color.getBlue());
        return new Color(red, green, blue).getRGB();
    }

    private int quantizeChannel(int channelValue) {
        int bucketSize = 32;
        int bucketStart = (channelValue / bucketSize) * bucketSize;
        return Math.min(255, bucketStart + bucketSize / 2);
    }

    private boolean isDistinctColor(Color candidateColor, List<Color> selectedColors, double similarityThreshold) {
        for (Color selectedColor : selectedColors) {
            if (calculateColorSimilarity(candidateColor, selectedColor) >= similarityThreshold) {
                return false;
            }
        }
        selectedColors.add(candidateColor);
        return true;
    }

    private double calculateColorSimilarity(Color color1, Color color2) {
        int redDiff = color1.getRed() - color2.getRed();
        int greenDiff = color1.getGreen() - color2.getGreen();
        int blueDiff = color1.getBlue() - color2.getBlue();
        double distance = Math.sqrt(redDiff * redDiff + greenDiff * greenDiff + blueDiff * blueDiff);
        return 1 - distance / Math.sqrt(3 * Math.pow(255, 2));
    }

    private String toHexColor(Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }
}