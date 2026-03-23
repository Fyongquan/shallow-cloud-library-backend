package org.fyq.shallowcloudlibrarybackenduserservice;

import com.fyq.shallowcloudlibrarybackend.mapper.UserMapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {"com.fyq.shallowcloudlibrarybackend", "org.fyq.shallowcloudlibrarybackenduserservice"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "org.fyq.shallowcloudlibrarybackendserviceclient.service")
@MapperScan(basePackageClasses = UserMapper.class)
@EnableAspectJAutoProxy(exposeProxy = true)
@EnableScheduling
public class ShallowCloudLibraryBackendUserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShallowCloudLibraryBackendUserServiceApplication.class, args);
    }
}
