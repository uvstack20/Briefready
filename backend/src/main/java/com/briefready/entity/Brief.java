package com.briefready.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "briefs")
public class Brief {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "content", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String content;

    @Column(name = "fields_json", nullable = false, columnDefinition = "JSON")
    private String fieldsJson;

    @Column(name = "edited_by_user", nullable = false)
    private boolean editedByUser = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    public void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getFieldsJson() {
        return fieldsJson;
    }

    public void setFieldsJson(String fieldsJson) {
        this.fieldsJson = fieldsJson;
    }

    public boolean isEditedByUser() {
        return editedByUser;
    }

    public void setEditedByUser(boolean editedByUser) {
        this.editedByUser = editedByUser;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
