package com.smartzig.minion.persistence;

import com.smartzig.minion.domain.activity.DsType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Definição de atividade (CRUD). Mapeada para o domínio Activity pela DbActivityDefinitionSource.
 */
@Entity
@Table(name = "activity_definition")
public class ActivityDefinitionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "label", nullable = false, length = 512)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(name = "ds_type", nullable = false, length = 16)
    private DsType dsType = DsType.HOME;

    @Column(name = "cronjob", length = 64)
    private String cronjob = "";

    @Column(name = "expiration_minutes", nullable = false)
    private int expirationMinutes = 60;

    @Column(name = "channel_name", nullable = false, length = 128)
    private String channelName = "";

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "answer_type_id", nullable = false)
    private AnswerTypeEntity answerType;

    @Column(name = "action_id_prefix", nullable = false, unique = true, length = 64)
    private String actionIdPrefix = "";

    @Column(name = "response_yes", length = 256)
    private String responseYes = "";

    @Column(name = "response_no", length = 256)
    private String responseNo = "";

    @Column(name = "response_postpone", length = 256)
    private String responsePostpone = "";

    @Column(name = "ensure_channel", nullable = false)
    private boolean ensureChannel = false;

    @Column(name = "admin_email", length = 256)
    private String adminEmail = "";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    /** Última vez que o cron disparou esta atividade (para não repetir no mesmo minuto). */
    @Column(name = "last_cron_triggered_at")
    private Instant lastCronTriggeredAt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public DsType getDsType() {
        return dsType;
    }

    public void setDsType(DsType dsType) {
        this.dsType = dsType;
    }

    public String getCronjob() {
        return cronjob;
    }

    public void setCronjob(String cronjob) {
        this.cronjob = cronjob != null ? cronjob : "";
    }

    public int getExpirationMinutes() {
        return expirationMinutes;
    }

    public void setExpirationMinutes(int expirationMinutes) {
        this.expirationMinutes = expirationMinutes;
    }

    public String getChannelName() {
        return channelName;
    }

    public void setChannelName(String channelName) {
        this.channelName = channelName != null ? channelName : "";
    }

    public AnswerTypeEntity getAnswerType() {
        return answerType;
    }

    public void setAnswerType(AnswerTypeEntity answerType) {
        this.answerType = answerType;
    }

    public String getActionIdPrefix() {
        return actionIdPrefix;
    }

    public void setActionIdPrefix(String actionIdPrefix) {
        this.actionIdPrefix = actionIdPrefix != null ? actionIdPrefix : "";
    }

    public String getResponseYes() {
        return responseYes;
    }

    public void setResponseYes(String responseYes) {
        this.responseYes = responseYes != null ? responseYes : "";
    }

    public String getResponseNo() {
        return responseNo;
    }

    public void setResponseNo(String responseNo) {
        this.responseNo = responseNo != null ? responseNo : "";
    }

    public String getResponsePostpone() {
        return responsePostpone;
    }

    public void setResponsePostpone(String responsePostpone) {
        this.responsePostpone = responsePostpone != null ? responsePostpone : "";
    }

    public boolean isEnsureChannel() {
        return ensureChannel;
    }

    public void setEnsureChannel(boolean ensureChannel) {
        this.ensureChannel = ensureChannel;
    }

    public String getAdminEmail() {
        return adminEmail;
    }

    public void setAdminEmail(String adminEmail) {
        this.adminEmail = adminEmail != null ? adminEmail : "";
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

    public Instant getLastCronTriggeredAt() {
        return lastCronTriggeredAt;
    }

    public void setLastCronTriggeredAt(Instant lastCronTriggeredAt) {
        this.lastCronTriggeredAt = lastCronTriggeredAt;
    }
}
