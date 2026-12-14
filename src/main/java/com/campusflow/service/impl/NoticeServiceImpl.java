package com.campusflow.service.impl;

import com.campusflow.dao.NoticeDao;
import com.campusflow.exception.CampusFlowException;
import com.campusflow.exception.ResourceNotFoundException;
import com.campusflow.exception.ValidationException;
import com.campusflow.model.Notice;
import com.campusflow.model.enums.NoticeTargetRole;
import com.campusflow.model.enums.UserRole;
import com.campusflow.service.NoticeService;
import com.campusflow.util.ValidationUtil;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class NoticeServiceImpl implements NoticeService {
    private final NoticeDao noticeDao;

    public NoticeServiceImpl(NoticeDao noticeDao) {
        this.noticeDao = noticeDao;
    }

    @Override
    public Notice publishNotice(Notice notice) throws CampusFlowException {
        validateNotice(notice);
        return noticeDao.save(notice);
    }

    @Override
    public Notice updateNotice(Notice notice) throws CampusFlowException {
        validateNotice(notice);
        noticeDao.findById(notice.getNoticeId())
                .orElseThrow(() -> new ResourceNotFoundException("Notice not found."));
        noticeDao.update(notice);
        return notice;
    }

    @Override
    public void deleteNotice(int noticeId) throws CampusFlowException {
        noticeDao.findById(noticeId)
                .orElseThrow(() -> new ResourceNotFoundException("Notice not found."));
        noticeDao.deleteById(noticeId);
    }

    @Override
    public List<Notice> getAllNotices() throws CampusFlowException {
        return noticeDao.findAll();
    }

    @Override
    public List<Notice> getActiveNoticesForRole(UserRole role) throws CampusFlowException {
        NoticeTargetRole targetRole = switch (role) {
            case ADMIN -> NoticeTargetRole.ADMIN;
            case FACULTY -> NoticeTargetRole.FACULTY;
            case STUDENT -> NoticeTargetRole.STUDENT;
        };
        if (role == UserRole.ADMIN) {
            return noticeDao.findAll();
        }
        return noticeDao.findActiveForRole(targetRole, LocalDate.now());
    }

    @Override
    public List<Notice> getImportantActiveNoticesForRole(UserRole role) throws CampusFlowException {
        List<Notice> active = (role == UserRole.ADMIN)
                ? noticeDao.findAll()
                : getActiveNoticesForRole(role);
        List<Notice> important = new ArrayList<>();
        for (Notice n : active) {
            if (n.isImportant() && n.isCurrentlyActive()) {
                important.add(n);
            }
        }
        return important;
    }

    private void validateNotice(Notice n) throws CampusFlowException {
        if (n == null) {
            throw new ValidationException("Notice details cannot be null.");
        }
        n.setTitle(ValidationUtil.requireNonEmpty(n.getTitle(), "Notice title"));
        n.setContent(ValidationUtil.requireNonEmpty(n.getContent(), "Notice content"));
        if (n.getCategory() == null) {
            throw new ValidationException("Notice category is required.");
        }
        if (n.getTargetRole() == null) {
            n.setTargetRole(NoticeTargetRole.ALL);
        }
        ValidationUtil.validateDateRange(n.getPublishDate(), n.getExpiryDate(), "Notice");
    }
}
