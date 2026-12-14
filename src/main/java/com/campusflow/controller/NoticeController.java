package com.campusflow.controller;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Notice;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.NoticeService;
import com.campusflow.util.SessionManager;

import java.util.List;

public class NoticeController {
    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    public Notice publishNotice(Notice notice) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        if (SessionManager.getCurrentUser() != null) {
            notice.setPublishedByUserId(SessionManager.getCurrentUser().getUserId());
        }
        return noticeService.publishNotice(notice);
    }

    public Notice updateNotice(Notice notice) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        return noticeService.updateNotice(notice);
    }

    public void deleteNotice(int noticeId) throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN);
        noticeService.deleteNotice(noticeId);
    }

    public List<Notice> getNoticesForCurrentUser() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        return noticeService.getActiveNoticesForRole(SessionManager.getCurrentUser().getRole());
    }

    public List<Notice> getImportantNoticesForCurrentUser() throws CampusFlowException {
        SessionManager.requireRole(UserRole.ADMIN, UserRole.FACULTY, UserRole.STUDENT);
        return noticeService.getImportantActiveNoticesForRole(SessionManager.getCurrentUser().getRole());
    }
}
