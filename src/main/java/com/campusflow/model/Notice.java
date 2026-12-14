package com.campusflow.model;

import com.campusflow.model.enums.NoticeCategory;
import com.campusflow.model.enums.NoticeTargetRole;

import java.time.LocalDate;

/**
 * Represents a campus announcement with visibility dates and categorization.
 */
public class Notice extends BaseEntity {
    private int noticeId;
    private String title;
    private String content;
    private NoticeCategory category;
    private NoticeTargetRole targetRole;
    private LocalDate publishDate;
    private LocalDate expiryDate;
    private boolean important;
    private Integer publishedByUserId;
    private String publishedByName;

    public int getNoticeId() {
        return noticeId;
    }

    public void setNoticeId(int noticeId) {
        this.noticeId = noticeId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public NoticeCategory getCategory() {
        return category;
    }

    public void setCategory(NoticeCategory category) {
        this.category = category;
    }

    public NoticeTargetRole getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(NoticeTargetRole targetRole) {
        this.targetRole = targetRole;
    }

    public LocalDate getPublishDate() {
        return publishDate;
    }

    public void setPublishDate(LocalDate publishDate) {
        this.publishDate = publishDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public boolean isImportant() {
        return important;
    }

    public void setImportant(boolean important) {
        this.important = important;
    }

    public Integer getPublishedByUserId() {
        return publishedByUserId;
    }

    public void setPublishedByUserId(Integer publishedByUserId) {
        this.publishedByUserId = publishedByUserId;
    }

    public String getPublishedByName() {
        return publishedByName;
    }

    public void setPublishedByName(String publishedByName) {
        this.publishedByName = publishedByName;
    }

    public boolean isCurrentlyActive() {
        LocalDate today = LocalDate.now();
        return (publishDate == null || !today.isBefore(publishDate))
                && (expiryDate == null || !today.isAfter(expiryDate));
    }

    @Override
    public String getDisplayTitle() {
        return title;
    }
}
