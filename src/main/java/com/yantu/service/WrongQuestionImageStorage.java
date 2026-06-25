package com.yantu.service;

import com.yantu.dto.UploadedFile;

public interface WrongQuestionImageStorage {
    String save(UploadedFile image);

    void delete(String relativePath);

    byte[] read(String relativePath);

    String contentType(String relativePath);
}
