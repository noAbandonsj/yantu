package com.yantu.service;

import com.yantu.dto.UploadedFile;

public interface ResourceFileStorage {
    StoredResource saveTemporary(UploadedFile file);

    void moveToFinal(StoredResource storedResource);

    void deleteTemporary(StoredResource storedResource);

    void deleteFinal(StoredResource storedResource);

    void delete(String relativePath);

    byte[] read(String relativePath);

    String contentType(String fileType);

    final class StoredResource {
        private final String storedName;
        private final String relativePath;
        private final String temporaryPath;

        public StoredResource(String storedName, String relativePath) {
            this(storedName, relativePath, relativePath);
        }

        public StoredResource(String storedName, String relativePath, String temporaryPath) {
            this.storedName = storedName;
            this.relativePath = relativePath;
            this.temporaryPath = temporaryPath;
        }

        public String getStoredName() {
            return storedName;
        }

        public String getRelativePath() {
            return relativePath;
        }

        public String getTemporaryPath() {
            return temporaryPath;
        }
    }
}
