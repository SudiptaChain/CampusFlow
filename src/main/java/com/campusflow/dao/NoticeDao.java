package com.campusflow.dao;

import com.campusflow.exception.DatabaseException;
import com.campusflow.model.Notice;
import com.campusflow.model.enums.NoticeTargetRole;

import java.time.LocalDate;
import java.util.List;

public interface NoticeDao extends CrudDao<Notice, Integer> {
    List<Notice> findActiveForRole(NoticeTargetRole role, LocalDate onDate) throws DatabaseException;
}
