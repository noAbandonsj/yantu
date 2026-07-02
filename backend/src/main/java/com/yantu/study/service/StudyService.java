package com.yantu.study.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.plan.entity.StudyPlan;
import com.yantu.plan.mapper.StudyPlanMapper;
import com.yantu.study.dto.CheckinRequest;
import com.yantu.study.dto.ManualRecordRequest;
import com.yantu.study.dto.TimerRecordRequest;
import com.yantu.study.dto.TimerStartRequest;
import com.yantu.study.entity.Checkin;
import com.yantu.study.entity.StudyRecord;
import com.yantu.study.mapper.CheckinMapper;
import com.yantu.study.mapper.StudyRecordMapper;
import com.yantu.study.vo.CheckinResponse;
import com.yantu.study.vo.StudyRecordResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudyService {
    private final StudyRecordMapper recordMapper;
    private final CheckinMapper checkinMapper;
    private final StudyPlanMapper planMapper;

    public StudyService(StudyRecordMapper recordMapper, CheckinMapper checkinMapper, StudyPlanMapper planMapper) {
        this.recordMapper = recordMapper;
        this.checkinMapper = checkinMapper;
        this.planMapper = planMapper;
    }

    public StudyRecordResponse running(Long userId) {
        StudyRecord record = findRunning(userId);
        if (record == null) {
            return null;
        }
        if (record.getStartTime().isBefore(LocalDateTime.now().minusHours(24))) {
            record.setStatus("CANCELLED");
            record.setDurationMinutes(0);
            recordMapper.updateById(record);
            return null;
        }
        return toResponse(record);
    }

    @Transactional
    public StudyRecordResponse startTimer(Long userId, TimerStartRequest request) {
        if (findRunning(userId) != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "已有运行中的番茄钟");
        }
        StudyPlan plan = validateLinkedPlan(userId, request.planId());
        LocalDateTime now = LocalDateTime.now();
        StudyRecord record = new StudyRecord();
        record.setUserId(userId);
        record.setPlanId(request.planId());
        record.setSubject(plan == null ? request.subject() : plan.getSubject());
        record.setRecordType("POMODORO");
        record.setStatus("RUNNING");
        record.setPlannedMinutes(request.plannedMinutes());
        record.setStartTime(now);
        record.setStudyDate(now.toLocalDate());
        record.setPausedSeconds(0);
        recordMapper.insert(record);
        return toResponse(record);
    }

    @Transactional
    public StudyRecordResponse completeTimer(Long userId, TimerRecordRequest request) {
        StudyRecord record = requireRunning(userId, request.recordId());
        if (record.getPausedAt() != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "番茄钟已暂停，请先继续");
        }
        long focusedSeconds = focusedSeconds(record);
        if (focusedSeconds < record.getPlannedMinutes() * 60L - 5) {
            throw new BusinessException(HttpStatus.CONFLICT, "番茄钟尚未完成");
        }
        record.setStatus("COMPLETED");
        record.setEndTime(LocalDateTime.now());
        record.setDurationMinutes(record.getPlannedMinutes());
        record.setPausedAt(null);
        recordMapper.updateById(record);
        return toResponse(record);
    }

    @Transactional
    public StudyRecordResponse cancelTimer(Long userId, TimerRecordRequest request) {
        StudyRecord record = requireRunning(userId, request.recordId());
        record.setStatus("CANCELLED");
        record.setEndTime(LocalDateTime.now());
        record.setDurationMinutes(0);
        record.setPausedAt(null);
        recordMapper.updateById(record);
        return toResponse(record);
    }

    @Transactional
    public StudyRecordResponse pauseTimer(Long userId, TimerRecordRequest request) {
        StudyRecord record = requireRunning(userId, request.recordId());
        if (record.getPausedAt() != null) {
            return toResponse(record);
        }
        LocalDateTime now = LocalDateTime.now();
        recordMapper.update(null, new UpdateWrapper<StudyRecord>()
                .eq("id", record.getId())
                .set("paused_at", now));
        record.setPausedAt(now);
        return toResponse(record);
    }

    @Transactional
    public StudyRecordResponse resumeTimer(Long userId, TimerRecordRequest request) {
        StudyRecord record = requireRunning(userId, request.recordId());
        if (record.getPausedAt() == null) {
            return toResponse(record);
        }
        long additional = Duration.between(record.getPausedAt(), LocalDateTime.now()).toSeconds();
        int newTotal = (record.getPausedSeconds() == null ? 0 : record.getPausedSeconds()) + (int) additional;
        recordMapper.update(null, new UpdateWrapper<StudyRecord>()
                .eq("id", record.getId())
                .set("paused_at", null)
                .set("paused_seconds", newTotal));
        record.setPausedAt(null);
        record.setPausedSeconds(newTotal);
        return toResponse(record);
    }

    @Transactional
    public StudyRecordResponse manual(Long userId, ManualRecordRequest request) {
        if (request.studyDate().isAfter(LocalDate.now())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "学习日期不能晚于今天");
        }
        StudyPlan plan = validateLinkedPlan(userId, request.planId());
        StudyRecord record = new StudyRecord();
        record.setUserId(userId);
        record.setPlanId(request.planId());
        record.setSubject(plan == null ? request.subject() : plan.getSubject());
        record.setRecordType("MANUAL");
        record.setStatus("COMPLETED");
        record.setStartTime(request.studyDate().atStartOfDay());
        record.setEndTime(request.studyDate().atStartOfDay().plusMinutes(request.durationMinutes()));
        record.setDurationMinutes(request.durationMinutes());
        record.setStudyDate(request.studyDate());
        record.setRemark(request.remark());
        recordMapper.insert(record);
        return toResponse(record);
    }

    @Transactional
    public void checkin(Long userId, CheckinRequest request) {
        LocalDate today = LocalDate.now();
        boolean exists = checkinMapper.exists(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getUserId, userId)
                .eq(Checkin::getCheckinDate, today));
        if (exists) {
            throw new BusinessException(HttpStatus.CONFLICT, "今天已经打卡");
        }
        Checkin checkin = new Checkin();
        checkin.setUserId(userId);
        checkin.setCheckinDate(today);
        checkin.setStudyMinutes(0);
        checkin.setRemark(request.remark());
        checkinMapper.insert(checkin);
    }

    @Transactional
    public void updateCheckinRemark(Long userId, Long checkinId, CheckinRequest request) {
        Checkin checkin = new Checkin();
        checkin.setRemark(request.remark());
        int rows = checkinMapper.update(checkin, new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getId, checkinId)
                .eq(Checkin::getUserId, userId));
        if (rows == 0) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "打卡记录不存在");
        }
    }

    /**
     * Recent checkins for the user over the last {@code days} days (today inclusive),
     * newest first. Each row carries the day's total completed study minutes so the
     * frontend can render "今日学习 X 分钟".
     */
    public List<CheckinResponse> recentCheckins(Long userId, int days) {
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays((long) days - 1);
        List<Checkin> rows = checkinMapper.selectList(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getUserId, userId)
                .ge(Checkin::getCheckinDate, start)
                .le(Checkin::getCheckinDate, end)
                .orderByDesc(Checkin::getCheckinDate));
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<LocalDate, Integer> minutesByDate = new HashMap<>();
        for (StudyRecord record : recordMapper.selectList(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getUserId, userId)
                .eq(StudyRecord::getStatus, "COMPLETED")
                .ge(StudyRecord::getStudyDate, start))) {
            int minutes = record.getDurationMinutes() == null ? 0 : record.getDurationMinutes();
            minutesByDate.merge(record.getStudyDate(), minutes, Integer::sum);
        }
        return rows.stream()
                .map(c -> new CheckinResponse(c.getId(), c.getCheckinDate(),
                        minutesByDate.getOrDefault(c.getCheckinDate(), 0), c.getRemark()))
                .toList();
    }

    private StudyRecord findRunning(Long userId) {
        return recordMapper.selectOne(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getUserId, userId)
                .eq(StudyRecord::getStatus, "RUNNING"));
    }

    private StudyPlan validateLinkedPlan(Long userId, Long planId) {
        if (planId == null) {
            return null;
        }
        StudyPlan plan = planMapper.selectOne(new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getId, planId)
                .eq(StudyPlan::getUserId, userId));
        if (plan == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "计划不存在");
        }
        if (!"ACTIVE".equals(plan.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "只能关联进行中的计划");
        }
        return plan;
    }

    private StudyRecord requireRunning(Long userId, Long recordId) {
        StudyRecord record = recordMapper.selectOne(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getId, recordId)
                .eq(StudyRecord::getUserId, userId)
                .eq(StudyRecord::getStatus, "RUNNING"));
        if (record == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "运行记录不存在");
        }
        return record;
    }

    private StudyRecordResponse toResponse(StudyRecord record) {
        return new StudyRecordResponse(record.getId(), record.getPlanId(), record.getSubject(), record.getPlannedMinutes(),
                record.getStartTime(), record.getEndTime(), record.getDurationMinutes(),
                record.getPausedAt(), record.getPausedSeconds(),
                LocalDateTime.now(), record.getStatus());
    }

    private long focusedSeconds(StudyRecord record) {
        long wall = Duration.between(record.getStartTime(), LocalDateTime.now()).toSeconds();
        int paused = record.getPausedSeconds() == null ? 0 : record.getPausedSeconds();
        long current = record.getPausedAt() == null ? 0
                : Duration.between(record.getPausedAt(), LocalDateTime.now()).toSeconds();
        return Math.max(0, wall - paused - current);
    }
}
