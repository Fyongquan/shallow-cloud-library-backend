package org.fyq.shallowcloudlibrarybackendserviceclient.service;

import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpacePermissionCheckRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpacePermissionListRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpaceStatsUpdateRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "shallow-cloud-library-backend-space-service", path = "/api/inner")
public interface SpaceFeignClient {

    @GetMapping("/get/id")
    Space getById(@RequestParam("spaceId") Long spaceId);

    @PostMapping("/auth/has_permission")
    Boolean hasPermission(@RequestBody SpacePermissionCheckRequest request);

    @PostMapping("/auth/get_permission_list")
    List<String> getPermissionList(@RequestBody SpacePermissionListRequest request);

    @PostMapping("/stats/update")
    Boolean updateStats(@RequestBody SpaceStatsUpdateRequest request);

    @GetMapping("/stats/total_count")
    Long getTotalSpaceCount();
}
