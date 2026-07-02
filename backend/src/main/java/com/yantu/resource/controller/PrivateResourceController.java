package com.yantu.resource.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.common.api.PageResponse;
import com.yantu.resource.dto.PrivateResourcePublishRequest;
import com.yantu.resource.dto.ResourceUploadRequest;
import com.yantu.resource.service.PrivateResourceService;
import com.yantu.resource.vo.PrivateResourceDownload;
import com.yantu.resource.vo.PrivateResourceResponse;
import com.yantu.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/private-resources")
public class PrivateResourceController {
    private final PrivateResourceService privateResourceService;

    public PrivateResourceController(PrivateResourceService privateResourceService) {
        this.privateResourceService = privateResourceService;
    }

    @GetMapping
    public ApiResponse<PageResponse<PrivateResourceResponse>> list(@AuthenticationPrincipal LoginUser user,
                                                                   @RequestParam(defaultValue = "1") int page,
                                                                   @RequestParam(defaultValue = "10") int size,
                                                                   @RequestParam(required = false) String keyword,
                                                                   @RequestParam(required = false) String category,
                                                                   @RequestParam(required = false) String publishStatus) {
        return ApiResponse.success(privateResourceService.list(user.id(), page, size, keyword, category, publishStatus));
    }

    @PostMapping
    public ApiResponse<PrivateResourceResponse> upload(@AuthenticationPrincipal LoginUser user,
                                                       @Valid @ModelAttribute ResourceUploadRequest request,
                                                       @RequestPart("file") MultipartFile file) {
        return ApiResponse.success(privateResourceService.upload(user.id(), request, file));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        PrivateResourceDownload download = privateResourceService.download(user.id(), id);
        String encodedName = URLEncoder.encode(download.originalName(), StandardCharsets.UTF_8)
                .replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + encodedName + "\"; filename*=UTF-8''" + encodedName)
                .body(new FileSystemResource(download.path()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        privateResourceService.delete(user.id(), id);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/publish-requests")
    public ApiResponse<PrivateResourceResponse> requestPublish(@AuthenticationPrincipal LoginUser user,
                                                               @PathVariable Long id,
                                                               @Valid @RequestBody PrivateResourcePublishRequest request) {
        return ApiResponse.success(privateResourceService.requestPublish(user.id(), id, request));
    }
}
