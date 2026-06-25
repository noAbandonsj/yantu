package com.yantu.dao;

import com.yantu.dto.PageResult;
import com.yantu.entity.WrongQuestion;

public interface WrongQuestionDao {
    PageResult<WrongQuestion> findPage(
            Long userId, int page, int size, String subject, String masteryStatus, String keyword);

    WrongQuestion findByIdAndUserId(Long id, Long userId);

    long insert(WrongQuestion question);

    boolean update(WrongQuestion question);

    boolean deleteByIdAndUserId(Long id, Long userId);

    boolean updateMasteryStatus(Long id, Long userId, String masteryStatus);
}
