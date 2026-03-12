package org.fyq.shallowcloudlibrarybackendpictureservice;

import com.fyq.shallowcloudlibrarybackend.mapper.PictureMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication(scanBasePackages = {"com.fyq.shallowcloudlibrarybackend", "org.fyq.shallowcloudlibrarybackendpictureservice"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "org.fyq.shallowcloudlibrarybackendserviceclient.service")
@MapperScan(basePackageClasses = PictureMapper.class)
@EnableAspectJAutoProxy(exposeProxy = true)
public class ShallowCloudLibraryBackendPictureServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShallowCloudLibraryBackendPictureServiceApplication.class, args);
    }
}
