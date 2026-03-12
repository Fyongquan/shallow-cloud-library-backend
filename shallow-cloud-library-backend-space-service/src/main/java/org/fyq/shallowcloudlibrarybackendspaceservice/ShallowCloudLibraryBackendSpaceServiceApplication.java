package org.fyq.shallowcloudlibrarybackendspaceservice;

import com.fyq.shallowcloudlibrarybackend.mapper.SpaceMapper;
import com.fyq.shallowcloudlibrarybackend.mapper.SpaceUserMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@SpringBootApplication(scanBasePackages = {"com.fyq.shallowcloudlibrarybackend", "org.fyq.shallowcloudlibrarybackendspaceservice"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "org.fyq.shallowcloudlibrarybackendserviceclient.service")
@MapperScan(basePackageClasses = {SpaceMapper.class, SpaceUserMapper.class})
@EnableAspectJAutoProxy(exposeProxy = true)
public class ShallowCloudLibraryBackendSpaceServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShallowCloudLibraryBackendSpaceServiceApplication.class, args);
    }
}
