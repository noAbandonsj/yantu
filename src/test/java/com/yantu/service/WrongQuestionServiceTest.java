package com.yantu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yantu.dao.WrongQuestionDao;
import com.yantu.dto.PageResult;
import com.yantu.dto.UploadedFile;
import com.yantu.entity.WrongQuestion;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.impl.WrongQuestionServiceImpl;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class WrongQuestionServiceTest {

    @Test
    void createRejectsEmptyQuestionWithoutImage() {
        WrongQuestionService service = service(new FakeWrongQuestionDao(), new FakeImageStorage(), 10);

        assertThrows(ValidationException.class, () -> service.createQuestion(
                1L, "数学", "", "", "", "MEDIUM", null));
    }

    @Test
    void createRejectsInvalidImageExtension() {
        WrongQuestionService service = service(new FakeWrongQuestionDao(), new FakeImageStorage(), 10);
        UploadedFile image = new UploadedFile("question.gif", "image/gif", 3, new byte[]{1, 2, 3});

        assertThrows(ValidationException.class, () -> service.createQuestion(
                1L, "数学", "", "", "", "MEDIUM", image));
    }

    @Test
    void createRejectsOversizedImage() {
        WrongQuestionService service = service(new FakeWrongQuestionDao(), new FakeImageStorage(), 2);
        UploadedFile image = new UploadedFile("question.png", "image/png", 3, new byte[]{1, 2, 3});

        assertThrows(ValidationException.class, () -> service.createQuestion(
                1L, "数学", "", "", "", "MEDIUM", image));
    }

    @Test
    void createDeletesNewImageWhenLaterValidationFails() {
        FakeImageStorage storage = new FakeImageStorage();
        WrongQuestionService service = service(new FakeWrongQuestionDao(), storage, 10);
        UploadedFile image = new UploadedFile("question.png", "image/png", 3, new byte[]{1, 2, 3});

        assertThrows(ValidationException.class, () -> service.createQuestion(
                1L, "", "", "", "", "MEDIUM", image));

        assertTrue(storage.deletedPaths.contains("wrong-images/new.png"));
    }

    @Test
    void updateRejectsQuestionThatDoesNotBelongToUser() {
        WrongQuestionService service = service(new FakeWrongQuestionDao(), new FakeImageStorage(), 10);

        assertThrows(NotFoundException.class, () -> service.updateQuestion(
                1L, 99L, "数学", "题干", "", "", "MEDIUM", null, false));
    }

    @Test
    void updateDeletesNewImageWhenDaoFails() {
        FakeWrongQuestionDao dao = new FakeWrongQuestionDao();
        dao.existing = question(7L, 1L, "wrong-images/old.png");
        dao.failUpdate = true;
        FakeImageStorage storage = new FakeImageStorage();
        WrongQuestionService service = service(dao, storage, 10);
        UploadedFile image = new UploadedFile("new.png", "image/png", 3, new byte[]{1, 2, 3});

        assertThrows(RuntimeException.class, () -> service.updateQuestion(
                1L, 7L, "数学", "新题干", "", "", "MEDIUM", image, false));

        assertTrue(storage.deletedPaths.contains("wrong-images/new.png"));
    }

    @Test
    void deleteRemovesOwnedImage() {
        FakeWrongQuestionDao dao = new FakeWrongQuestionDao();
        dao.existing = question(7L, 1L, "wrong-images/old.png");
        FakeImageStorage storage = new FakeImageStorage();
        WrongQuestionService service = service(dao, storage, 10);

        service.deleteQuestion(1L, 7L);

        assertTrue(dao.deleted);
        assertTrue(storage.deletedPaths.contains("wrong-images/old.png"));
    }

    private WrongQuestionService service(FakeWrongQuestionDao dao, FakeImageStorage storage, long maxBytes) {
        return new WrongQuestionServiceImpl(dao, storage, maxBytes);
    }

    private WrongQuestion question(Long id, Long userId, String imagePath) {
        WrongQuestion question = new WrongQuestion();
        question.setId(id);
        question.setUserId(userId);
        question.setSubject("数学");
        question.setQuestionText("题干");
        question.setDifficulty("MEDIUM");
        question.setMasteryStatus("UNREVIEWED");
        question.setImagePath(imagePath);
        return question;
    }

    private static final class FakeWrongQuestionDao implements WrongQuestionDao {
        private WrongQuestion existing;
        private boolean failUpdate;
        private boolean deleted;

        @Override
        public PageResult<WrongQuestion> findPage(
                Long userId, int page, int size, String subject, String masteryStatus, String keyword) {
            return new PageResult<>(Collections.emptyList(), page, size, 0);
        }

        @Override
        public WrongQuestion findByIdAndUserId(Long id, Long userId) {
            if (existing != null && existing.getId().equals(id) && existing.getUserId().equals(userId)) {
                return existing;
            }
            return null;
        }

        @Override
        public long insert(WrongQuestion question) {
            return 1L;
        }

        @Override
        public boolean update(WrongQuestion question) {
            if (failUpdate) {
                throw new RuntimeException("database failed");
            }
            existing = question;
            return true;
        }

        @Override
        public boolean deleteByIdAndUserId(Long id, Long userId) {
            deleted = true;
            return true;
        }

        @Override
        public boolean updateMasteryStatus(Long id, Long userId, String masteryStatus) {
            return true;
        }
    }

    private static final class FakeImageStorage implements WrongQuestionImageStorage {
        private final List<String> deletedPaths = new ArrayList<>();

        @Override
        public String save(UploadedFile image) {
            return "wrong-images/new.png";
        }

        @Override
        public void delete(String relativePath) {
            deletedPaths.add(relativePath);
        }

        @Override
        public byte[] read(String relativePath) {
            return new byte[0];
        }

        @Override
        public String contentType(String relativePath) {
            return "image/png";
        }
    }
}
