package com.example.ops.common.storage;

public interface ObjectStorageService {
    void put(String objectName, byte[] content, String contentType);

    byte[] get(String objectName);

    void delete(String objectName);
}
