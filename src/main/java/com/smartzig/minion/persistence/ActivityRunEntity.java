package com.smartzig.minion.persistence;

import com.smartzig.minion.domain.activity.Answer;
import com.smartzig.minion.domain.activity.RunStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Registro de uma execução (run) de atividade: agendada ou manual, com status e resposta.
 */
@Entity
@Table(name = "activity_run", indexes = {
        @Index(name = "idx_activity_run_status", columnList = "status"),
        @Index(name = "idx_activity_run_activity_triggered", columnList = "activity_id, triggered_at")
})
public class ActivityRunEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "activity_id", nullable = false)
    private ActivityDefinitionEntity activity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "activity_launch_id")
    private ActivityLaunchEntity activityLaunch;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RunStatus status = RunStatus.RUNNING;

    @Enumerated(EnumType.STRING)
    @Column(name = "answer", length = 20)
    private Answer answer;

    @Column(name = "respondent_user_id", length = 32)
    private String respondentUserId;

    @Column(name = "respondent_email", length = 256)
    private String respondentEmail;

    /** Parâmetros para o label quando a run for iniciada (run agendada). Armazenado como string com separador. */
    @Column(name = "scheduled_params", length = 1000)
    private String scheduledParams;

    @Column(name = "triggered_at")
    private Instant triggeredAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ActivityDefinitionEntity getActivity() {
        return activity;
    }

    public void setActivity(ActivityDefinitionEntity activity) {
        this.activity = activity;
    }

    public ActivityLaunchEntity getActivityLaunch() {
        return activityLaunch;
    }

    public void setActivityLaunch(ActivityLaunchEntity activityLaunch) {
        this.activityLaunch = activityLaunch;
    }

    public RunStatus getStatus() {
        return status;
    }

    public void setStatus(RunStatus status) {
        this.status = status;
    }

    public Answer getAnswer() {
        return answer;
    }

    public void setAnswer(Answer answer) {
        this.answer = answer;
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

    public String getScheduledParams() {
        return scheduledParams;
    }

    public void setScheduledParams(String scheduledParams) {
        this.scheduledParams = scheduledParams;
    }

    public Instant getTriggeredAt() {
        return triggeredAt;
    }

    public void setTriggeredAt(Instant triggeredAt) {
        this.triggeredAt = triggeredAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
