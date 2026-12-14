package com.campusflow.service;

import com.campusflow.exception.CampusFlowException;
import com.campusflow.model.Notice;
import com.campusflow.model.enums.UserRole;

import java.util.List;

public interface NoticeService {
    Notice publishNotice(Notice notice) throws CampusFlowException;

    Notice updateNotice(Notice notice) throws CampusFlowException;

    void deleteNotice(int noticeId) throws CampusFlowException;

    List<Notice> getAllNotices() throws CampusFlowException;

    List<Notice> getActiveNoticesForRole(UserRole role) throws CampusFlowException;

    List<Notice> getImportantActiveNoticesForRole(UserRole role) throws CampusFlowException;
}
