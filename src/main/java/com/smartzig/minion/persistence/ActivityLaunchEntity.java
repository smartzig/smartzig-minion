package com.smartzig.minion.persistence;

import com.smartzig.minion.domain.activity.Answer;
import com.smartzig.minion.domain.activity.LaunchStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Registro de um lançamento de atividade no Slack: quem respondeu (ou se expirou).
 */
@Entity
@Table(name = "activity_launch", indexes = {
        @Index(name = "idx_activity_launch_channel_ts", columnList = "channel_id, message_ts"),
        @Index(name = "idx_activity_launch_status_expires", columnList = "status, expires_at")
})
public class ActivityLaunchEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "activity_id", nullable = false)
    private int activityId;

    @Column(name = "channel_id", nullable = false, length = 32)
    private String channelId;

    @Column(name = "message_ts", nullable = false, length = 32)
    private String messageTs;

    @Column(name = "launched_at", nullable = false)
    private Instant launchedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LaunchStatus status = LaunchStatus.PENDING;

    @Column(name = "respondent_user_id", length = 32)
    private String respondentUserId;

    @Column(name = "respondent_email", length = 256)
    private String respondentEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "answer", length = 20)
    private Answer answer;

    @Column(name = "task_id", length = 128)
    private String taskId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public int getActivityId() {
        return activityId;
    }

    public void setActivityId(int activityId) {
        this.activityId = activityId;
    }

    public String getChannelId() {
        return channelId;
    }

    public void setChannelId(String channelId) {
        this.channelId = channelId;
    }

    public String getMessageTs() {
        return messageTs;
    }

    public void setMessageTs(String messageTs) {
        this.messageTs = messageTs;
    }

    public Instant getLaunchedAt() {
        return launchedAt;
    }

    public void setLaunchedAt(Instant launchedAt) {
        this.launchedAt = launchedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public LaunchStatus getStatus() {
        return status;
    }

    public void setStatus(LaunchStatus status) {
        this.status = status;
    }

    public String getRespondentUserId() {
        return respondentUserId;
    }

    public void setRespondentUserId(String respondentUserId) {
        this.respondentUserId = respondentUserId;
    }

    public String getRespondentEmail() {
        return respondentEmail;
    }

    public void setRespondentEmail(String respondentEmail) {
        this.respondentEmail = respondentEmail;
    }

    public Answer getAnswer() {
        return answer;
    }

    public void setAnswer(Answer answer) {
        this.answer = answer;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }
}
