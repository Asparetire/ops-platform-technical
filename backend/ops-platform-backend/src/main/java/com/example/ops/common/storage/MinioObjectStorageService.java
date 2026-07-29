package com.example.ops.common.storage;

import com.example.ops.common.exception.BusinessException;
import com.example.ops.common.result.ResultCode;
import com.example.ops.config.MinioProperties;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioObjectStorageService implements ObjectStorageService {

    private final MinioClient minioClient;
    private final MinioProperties properties;

    @PostConstruct
    public void initializeBucket() {
        try {
            ensureBucket();
        } catch (Exception e) {
            log.warn("MinIO 暂不可用,将在首次文件操作时重试: {}", e.getMessage());
        }
    }

    @Override
    public void put(String objectName, byte[] content, String contentType) {
        try {
            ensureBucket();
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(properties.getBucket())
                    .object(objectName)
                    .stream(new ByteArrayInputStream(content), content.length, -1)
                    .contentType(contentType == null ? "application/octet-stream" : contentType)
                    .build());
        } catch (Exception e) {
            throw new BusinessException(ResultCode.BAD_GATEWAY, "文件存储失败: " + e.getMessage());
        }
    }

    @Override
    public byte[] get(String objectName) {
        try (GetObjectResponse response = minioClient.getObject(GetObjectArgs.builder()
                .bucket(properties.getBucket())
                .object(objectName)
                .build())) {
            return response.readAllBytes();
        } catch (Exception e) {
            throw new BusinessException(ResultCode.BAD_GATEWAY, "文件读取失败: " + e.getMessage());
        }
    }

    @Override
    public void delete(String objectName) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(properties.getBucket())
                    .object(objectName)
                    .build());
        } catch (Exception e) {
            throw new BusinessException(ResultCode.BAD_GATEWAY, "文件删除失败: " + e.getMessage());
        }
    }

    private void ensureBucket() throws Exception {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder()
                .bucket(properties.getBucket()).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder()
                    .bucket(properties.getBucket()).build());
            log.info("已创建 MinIO Bucket: {}", properties.getBucket());
        }
    }
}
