package com.yantu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.yantu.dao.StudyPlanDao;
import com.yantu.dto.PageResult;
import com.yantu.entity.StudyPlan;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.impl.StudyPlanServiceImpl;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class StudyPlanServiceTest {

    @Test
    void createRejectsTargetDateBeforeStartDate() {
        StudyPlanService service = new StudyPlanServiceImpl(new FakeStudyPlanDao(), () -> LocalDate.of(2026, 6, 25));

        assertThrows(ValidationException.class, () -> service.createPlan(
                1L, "数学强化", "数学", 120,
                LocalDate.of(2026, 7, 1),
                LocalDate.of(2026, 6, 30),
                ""));
    }

    @Test
    void createRejectsInvalidDailyMinutes() {
        StudyPlanService service = new StudyPlanServiceImpl(new FakeStudyPlanDao(), () -> LocalDate.of(2026, 6, 25));

        assertThrows(ValidationException.class, () -> service.createPlan(
                1L, "数学强化", "数学", 0,
                LocalDate.of(2026, 6, 25),
                LocalDate.of(2026, 7, 25),
                ""));
    }

    @Test
    void editRejectsPlanThatDoesNotBelongToUser() {
        StudyPlanService service = new StudyPlanServiceImpl(new FakeStudyPlanDao(), () -> LocalDate.of(2026, 6, 25));

        assertThrows(NotFoundException.class, () -> service.updatePlan(
                1L, 99L, "数学强化", "数学", 120,
                LocalDate.of(2026, 6, 25),
                LocalDate.of(2026, 7, 25),
                ""));
    }

    @Test
    void deleteRejectsPlanThatDoesNotBelongToUser() {
        StudyPlanService service = new StudyPlanServiceImpl(new FakeStudyPlanDao(), () -> LocalDate.of(2026, 6, 25));

        assertThrows(NotFoundException.class, () -> service.deletePlan(1L, 99L));
    }

    @Test
    void progressIsCappedAt100Percent() {
        FakeStudyPlanDao dao = new FakeStudyPlanDao();
        dao.completedMinutes = 1_000;
        StudyPlanService service = new StudyPlanServiceImpl(dao, () -> LocalDate.of(2026, 6, 3));
        StudyPlan plan = plan(7L, 1L, 100, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 10));

        int progress = service.calculateProgressPercent(1L, plan);

        assertEquals(100, progress);
    }

    @Test
    void progressIsZeroBeforeStartDate() {
        StudyPlanService service = new StudyPlanServiceImpl(new FakeStudyPlanDao(), () -> LocalDate.of(2026, 5, 31));
        StudyPlan plan = plan(7L, 1L, 100, LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 10));

        int progress = service.calculateProgressPercent(1L, plan);

        assertEquals(0, progress);
    }

    private StudyPlan plan(Long id, Long userId, int minutes, LocalDate startDate, LocalDate targetDate) {
        StudyPlan plan = new StudyPlan();
        plan.setId(id);
        plan.setUserId(userId);
        plan.setPlanName("数学强化");
        plan.setSubject("数学");
        plan.setTargetMinutesPerDay(minutes);
        plan.setStartDate(startDate);
        plan.setTargetDate(targetDate);
        plan.setStatus("ACTIVE");
        return plan;
    }

    private static final class FakeStudyPlanDao implements StudyPlanDao {
        private int completedMinutes;

        @Override
        public PageResult<StudyPlan> findPage(Long userId, int page, int size, String status, String subject) {
            return new PageResult<>(Collections.emptyList(), page, size, 0);
        }

        @Override
        public StudyPlan findByIdAndUserId(Long id, Long userId) {
            return null;
        }

        @Override
        public long insert(StudyPlan plan) {
            return 1L;
        }

        @Override
        public boolean update(StudyPlan plan) {
            return false;
        }

        @Override
        public boolean deleteByIdAndUserId(Long id, Long userId) {
            return false;
        }

        @Override
        public boolean updateStatus(Long id, Long userId, String status) {
            return false;
        }

        @Override
        public int sumCompletedMinutes(Long userId, Long planId, LocalDate startDate, LocalDate endDate) {
            return completedMinutes;
        }

        @Override
        public List<StudyPlan> findActivePlansByUserId(Long userId) {
            return Collections.emptyList();
        }
    }
}
