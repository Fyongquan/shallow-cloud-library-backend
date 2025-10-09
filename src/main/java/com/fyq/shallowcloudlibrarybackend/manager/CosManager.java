package com.fyq.shallowcloudlibrarybackend.manager;

import com.fyq.shallowcloudlibrarybackend.config.CosClientConfig;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.model.PutObjectResult;
import org.springframework.stereotype.Component;

import java.io.File;

/**
 * CosManager
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Component
public class CosManager {

    private CosClientConfig cosClientConfig;

    private COSClient cosClient;

    public CosManager(CosClientConfig cosClientConfig, COSClient cosClient) {
        this.cosClientConfig = cosClientConfig;
        this.cosClient = cosClient;
    }

    /**
     * 上传文件
     *
     * @param key  唯一键
     * @param file 文件
     */
    public PutObjectResult putObject(String key, File file) {
        PutObjectRequest putObjectRequest = new PutObjectRequest(cosClientConfig.getBucket(), key, file);

        return cosClient.putObject(putObjectRequest);
    }


}