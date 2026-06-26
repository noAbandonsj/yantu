package com.yantu.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yantu.dao.ResourceFileDao;
import com.yantu.dto.PageResult;
import com.yantu.dto.UploadedFile;
import com.yantu.entity.ResourceFile;
import com.yantu.exception.ForbiddenException;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.impl.LocalResourceFileStorage;
import com.yantu.service.impl.ResourceServiceImpl;
import com.yantu.tx.TransactionExecutor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.Collections;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ResourceServiceTest {

    @TempDir
    private Path tempDir;

    @Test
    void uploadRejectsUnsupportedExtension() {
        FakeResourceStorage storage = new FakeResourceStorage();
        ResourceService service = service(new FakeResourceFileDao(), storage, 10);
        UploadedFile file = new UploadedFile("tool.exe", "application/octet-stream", 3, new byte[]{1, 2, 3});

        assertThrows(ValidationException.class, () -> service.uploadResource(1L, "资料", "", file));

        assertFalse(storage.savedTemporary);
    }

    @Test
    void uploadRejectsOversizedFile() {
        FakeResourceStorage storage = new FakeResourceStorage();
        ResourceService service = service(new FakeResourceFileDao(), storage, 2);
        UploadedFile file = new UploadedFile("notes.pdf", "application/pdf", 3, new byte[]{1, 2, 3});

        assertThrows(ValidationException.class, () -> service.uploadResource(1L, "资料", "", file));

        assertFalse(storage.savedTemporary);
    }

    @Test
    void uploadRejectsUnexpectedMimeType() {
        FakeResourceStorage storage = new FakeResourceStorage();
        ResourceService service = service(new FakeResourceFileDao(), storage, 10);
        UploadedFile file = new UploadedFile("notes.pdf", "text/plain", 3, new byte[]{1, 2, 3});

        assertThrows(ValidationException.class, () -> service.uploadResource(1L, "资料", "", file));

        assertFalse(storage.savedTemporary);
    }

    @Test
    void uploadStoresPendingMetadataAndMovesTempFile() {
        FakeResourceFileDao dao = new FakeResourceFileDao();
        FakeResourceStorage storage = new FakeResourceStorage();
        ResourceService service = service(dao, storage, 10);
        UploadedFile file = new UploadedFile("notes.PDF", "application/pdf", 3, new byte[]{1, 2, 3});

        long id = service.uploadResource(9L, "数学讲义", "强化阶段", file);

        assertEquals(101L, id);
        assertEquals("PENDING", dao.inserted.getStatus());
        assertEquals(9L, dao.inserted.getUploadUserId());
        assertEquals("pdf", dao.inserted.getFileType());
        assertEquals("notes.PDF", dao.inserted.getOriginalName());
        assertTrue(storage.savedTemporary);
        assertTrue(storage.movedFinal);
    }

    @Test
    void uploadDeletesTempAndFinalWhenMoveFails() {
        FakeResourceFileDao dao = new FakeResourceFileDao();
        FakeResourceStorage storage = new FakeResourceStorage();
        storage.failMove = true;
        ResourceService service = service(dao, storage, 10);
        UploadedFile file = new UploadedFile("notes.pdf", "application/pdf", 3, new byte[]{1, 2, 3});

        assertThrows(RuntimeException.class, () -> service.uploadResource(1L, "资料", "", file));

        assertTrue(storage.deletedTemporary);
        assertTrue(storage.deletedFinal);
    }

    @Test
    void uploadDeletesTempWhenInsertFails() {
        FakeResourceFileDao dao = new FakeResourceFileDao();
        dao.failInsert = true;
        FakeResourceStorage storage = new FakeResourceStorage();
        ResourceService service = service(dao, storage, 10);
        UploadedFile file = new UploadedFile("notes.pdf", "application/pdf", 3, new byte[]{1, 2, 3});

        assertThrows(RuntimeException.class, () -> service.uploadResource(1L, "资料", "", file));

        assertTrue(storage.deletedTemporary);
        assertTrue(storage.deletedFinal);
    }

    @Test
    void downloadRejectsPendingResourceForStudentWithoutIncrementingCount() {
        FakeResourceFileDao dao = new FakeResourceFileDao();
        dao.existing = resource(5L, 2L, "PENDING", "resources/2026/06/notes.pdf");
        FakeResourceStorage storage = new FakeResourceStorage();
        ResourceService service = service(dao, storage, 10);

        assertThrows(ForbiddenException.class, () -> service.downloadResource(5L, "STUDENT"));

        assertFalse(dao.incremented);
    }

    @Test
    void downloadAllowsPendingResourceForAdminAndIncrementsCount() {
        FakeResourceFileDao dao = new FakeResourceFileDao();
        dao.existing = resource(5L, 2L, "PENDING", "resources/2026/06/notes.pdf");
        FakeResourceStorage storage = new FakeResourceStorage();
        storage.content = new byte[]{7, 8, 9};
        ResourceService service = service(dao, storage, 10);

        ResourceDownload download = service.downloadResource(5L, "ADMIN");

        assertEquals("notes.pdf", download.getOriginalName());
        assertEquals("application/pdf", download.getContentType());
        assertArrayEquals(new byte[]{7, 8, 9}, download.getContent());
        assertTrue(dao.incremented);
    }

    @Test
    void downloadRejectsPathOutsideUploadRoot() throws Exception {
        FakeResourceFileDao dao = new FakeResourceFileDao();
        dao.existing = resource(5L, 2L, "APPROVED", "../escape.pdf");
        Path root = tempDir.resolve("uploads");
        Files.createDirectories(root);
        ResourceService service = new ResourceServiceImpl(
                dao,
                new LocalResourceFileStorage(root),
                10,
                new ImmediateTransactionExecutor());

        assertThrows(NotFoundException.class, () -> service.downloadResource(5L, "STUDENT"));

        assertFalse(dao.incremented);
    }

    @Test
    void deleteRejectsResourceUploadedByAnotherUser() {
        FakeResourceFileDao dao = new FakeResourceFileDao();
        dao.existing = resource(5L, 2L, "PENDING", "resources/2026/06/notes.pdf");
        ResourceService service = service(dao, new FakeResourceStorage(), 10);

        assertThrows(NotFoundException.class, () -> service.deleteOwnResource(1L, 5L));
    }

    @Test
    void deleteRejectsApprovedOwnedResource() {
        FakeResourceFileDao dao = new FakeResourceFileDao();
        dao.existing = resource(5L, 1L, "APPROVED", "resources/2026/06/notes.pdf");
        FakeResourceStorage storage = new FakeResourceStorage();
        ResourceService service = service(dao, storage, 10);

        assertThrows(ForbiddenException.class, () -> service.deleteOwnResource(1L, 5L));

        assertFalse(storage.deletedByPath);
    }

    @Test
    void deleteRemovesPendingOwnedResourceAndFile() {
        FakeResourceFileDao dao = new FakeResourceFileDao();
        dao.existing = resource(5L, 1L, "PENDING", "resources/2026/06/notes.pdf");
        FakeResourceStorage storage = new FakeResourceStorage();
        ResourceService service = service(dao, storage, 10);

        service.deleteOwnResource(1L, 5L);

        assertTrue(dao.deleted);
        assertTrue(storage.deletedByPath);
    }

    private ResourceService service(FakeResourceFileDao dao, FakeResourceStorage storage, long maxBytes) {
        return new ResourceServiceImpl(dao, storage, maxBytes, new ImmediateTransactionExecutor());
    }

    private ResourceFile resource(Long id, Long uploadUserId, String status, String filePath) {
        ResourceFile resource = new ResourceFile();
        resource.setId(id);
        resource.setTitle("资料");
        resource.setDescription("描述");
        resource.setOriginalName("notes.pdf");
        resource.setStoredName("stored.pdf");
        resource.setFilePath(filePath);
        resource.setFileSize(3L);
        resource.setFileType("pdf");
        resource.setUploadUserId(uploadUserId);
        resource.setStatus(status);
        return resource;
    }

    private static final class ImmediateTransactionExecutor implements TransactionExecutor {
        @Override
        public <T> T execute(com.yantu.tx.TransactionCallback<T> callback) {
            try {
                return callback.execute(null);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    private static final class FakeResourceFileDao implements ResourceFileDao {
        private ResourceFile existing;
        private ResourceFile inserted;
        private boolean failInsert;
        private boolean incremented;
        private boolean deleted;

        @Override
        public PageResult<ResourceFile> findApprovedPage(int page, int size, String keyword, String fileType) {
            return new PageResult<>(Collections.emptyList(), page, size, 0);
        }

        @Override
        public PageResult<ResourceFile> findByUploader(Long uploadUserId, int page, int size, String status) {
            return new PageResult<>(Collections.emptyList(), page, size, 0);
        }

        @Override
        public ResourceFile findById(Long id) {
            return existing != null && existing.getId().equals(id) ? existing : null;
        }

        @Override
        public ResourceFile findByIdAndUploader(Long id, Long uploadUserId) {
            if (existing != null && existing.getId().equals(id) && existing.getUploadUserId().equals(uploadUserId)) {
                return existing;
            }
            return null;
        }

        @Override
        public long insert(Connection conn, ResourceFile resourceFile) {
            if (failInsert) {
                throw new RuntimeException("insert failed");
            }
            inserted = resourceFile;
            return 101L;
        }

        @Override
        public boolean deletePendingOrRejectedByIdAndUploader(Long id, Long uploadUserId) {
            deleted = true;
            return existing != null && existing.getId().equals(id) && existing.getUploadUserId().equals(uploadUserId)
                    && Set.of("PENDING", "REJECTED").contains(existing.getStatus());
        }

        @Override
        public boolean incrementDownloadCount(Long id) {
            incremented = true;
            return existing != null && existing.getId().equals(id);
        }

        @Override
        public PageResult<ResourceFile> findAdminPage(int page, int size, String status) {
            return new PageResult<>(Collections.emptyList(), page, size, 0);
        }

        @Override
        public boolean updateReviewStatus(Long id, String status, String rejectReason,
                                          Long reviewUserId, java.time.LocalDateTime reviewTime) {
            return existing != null && existing.getId().equals(id);
        }
    }

    private static final class FakeResourceStorage implements ResourceFileStorage {
        private boolean savedTemporary;
        private boolean movedFinal;
        private boolean failMove;
        private boolean deletedTemporary;
        private boolean deletedFinal;
        private boolean deletedByPath;
        private byte[] content = new byte[]{1, 2, 3};

        @Override
        public StoredResource saveTemporary(UploadedFile file) {
            savedTemporary = true;
            return new StoredResource("stored.pdf", "resources/2026/06/stored.pdf");
        }

        @Override
        public void moveToFinal(StoredResource storedResource) {
            if (failMove) {
                throw new RuntimeException("move failed");
            }
            movedFinal = true;
        }

        @Override
        public void deleteTemporary(StoredResource storedResource) {
            deletedTemporary = true;
        }

        @Override
        public void deleteFinal(StoredResource storedResource) {
            deletedFinal = true;
        }

        @Override
        public void delete(String relativePath) {
            deletedByPath = true;
        }

        @Override
        public byte[] read(String relativePath) {
            return content;
        }

        @Override
        public String contentType(String fileType) {
            return "application/pdf";
        }
    }
}
