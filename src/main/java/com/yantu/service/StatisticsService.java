package com.yantu.service;

import java.util.List;

public interface StatisticsService {
    Overview getOverview(Long userId);

    List<DailyMinutes> getDailyMinutes(Long userId, int days);

    List<SubjectMinutes> getSubjectMinutes(Long userId, String range);

    List<CheckinDay> getCheckins(Long userId, int days);

    List<PlanProgress> getPlanProgress(Long userId);

    final class Overview {
        private final int todayMinutes;
        private final int weekMinutes;
        private final int monthMinutes;
        private final int continuousCheckinDays;

        public Overview(int todayMinutes, int weekMinutes, int monthMinutes, int continuousCheckinDays) {
            this.todayMinutes = todayMinutes;
            this.weekMinutes = weekMinutes;
            this.monthMinutes = monthMinutes;
            this.continuousCheckinDays = continuousCheckinDays;
        }

        public int getTodayMinutes() {
            return todayMinutes;
        }

        public int getWeekMinutes() {
            return weekMinutes;
        }

        public int getMonthMinutes() {
            return monthMinutes;
        }

        public int getContinuousCheckinDays() {
            return continuousCheckinDays;
        }
    }

    final class DailyMinutes {
        private final String date;
        private final int minutes;

        public DailyMinutes(String date, int minutes) {
            this.date = date;
            this.minutes = minutes;
        }

        public String getDate() {
            return date;
        }

        public int getMinutes() {
            return minutes;
        }
    }

    final class SubjectMinutes {
        private final String subject;
        private final int minutes;

        public SubjectMinutes(String subject, int minutes) {
            this.subject = subject;
            this.minutes = minutes;
        }

        public String getSubject() {
            return subject;
        }

        public int getMinutes() {
            return minutes;
        }
    }

    final class CheckinDay {
        private final String date;
        private final boolean checked;

        public CheckinDay(String date, boolean checked) {
            this.date = date;
            this.checked = checked;
        }

        public String getDate() {
            return date;
        }

        public boolean isChecked() {
            return checked;
        }
    }

    final class PlanProgress {
        private final Long planId;
        private final String planName;
        private final String subject;
        private final String status;
        private final String startDate;
        private final String targetDate;
        private final int targetMinutesPerDay;
        private final int targetMinutes;
        private final int actualMinutes;
        private final int progressPercent;

        public PlanProgress(
                Long planId,
                String planName,
                String subject,
                String status,
                String startDate,
                String targetDate,
                int targetMinutesPerDay,
                int targetMinutes,
                int actualMinutes,
                int progressPercent) {
            this.planId = planId;
            this.planName = planName;
            this.subject = subject;
            this.status = status;
            this.startDate = startDate;
            this.targetDate = targetDate;
            this.targetMinutesPerDay = targetMinutesPerDay;
            this.targetMinutes = targetMinutes;
            this.actualMinutes = actualMinutes;
            this.progressPercent = progressPercent;
        }

        public Long getPlanId() {
            return planId;
        }

        public String getPlanName() {
            return planName;
        }

        public String getSubject() {
            return subject;
        }

        public String getStatus() {
            return status;
        }

        public String getStartDate() {
            return startDate;
        }

        public String getTargetDate() {
            return targetDate;
        }

        public int getTargetMinutesPerDay() {
            return targetMinutesPerDay;
        }

        public int getTargetMinutes() {
            return targetMinutes;
        }

        public int getActualMinutes() {
            return actualMinutes;
        }

        public int getProgressPercent() {
            return progressPercent;
        }
    }
}
