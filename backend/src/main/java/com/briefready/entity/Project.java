package com.briefready.entity;

import com.briefready.enums.ProjectStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_name", nullable = false, length = 200)
    private String projectName;

    @Column(name = "original_request", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String originalRequest;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProjectStatus status = ProjectStatus.DRAFT;

    @Column(name = "analyzer_version", nullable = false, length = 20)
    private String analyzerVersion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User owner;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("sortOrder ASC, id ASC")
    private List<RequirementItem> requirementItems = new ArrayList<>();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("startIndex ASC, id ASC")
    private List<VagueTermFlag> vagueTermFlags = new ArrayList<>();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("version DESC")
    private List<Brief> briefs = new ArrayList<>();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("sortOrder ASC, id ASC")
    private List<Deliverable> deliverables = new ArrayList<>();

    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("priority ASC, sortOrder ASC, id ASC")
    private List<ClientQuestion> clientQuestions = new ArrayList<>();

    @PrePersist
    public void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getOriginalRequest() {
        return originalRequest;
    }

    public void setOriginalRequest(String originalRequest) {
        this.originalRequest = originalRequest;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
    }

    public String getAnalyzerVersion() {
        return analyzerVersion;
    }

    public void setAnalyzerVersion(String analyzerVersion) {
        this.analyzerVersion = analyzerVersion;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<RequirementItem> getRequirementItems() {
        return requirementItems;
    }

    public List<VagueTermFlag> getVagueTermFlags() {
        return vagueTermFlags;
    }

    public List<Brief> getBriefs() {
        return briefs;
    }

    public List<Deliverable> getDeliverables() {
        return deliverables;
    }

    public List<ClientQuestion> getClientQuestions() {
        return clientQuestions;
    }

    public void addRequirementItem(RequirementItem item) {
        item.setProject(this);
        this.requirementItems.add(item);
    }

    public void addVagueTermFlag(VagueTermFlag flag) {
        flag.setProject(this);
        this.vagueTermFlags.add(flag);
    }

    public void addBrief(Brief brief) {
        brief.setProject(this);
        this.briefs.add(brief);
    }

    public void addDeliverable(Deliverable deliverable) {
        deliverable.setProject(this);
        this.deliverables.add(deliverable);
    }

    public void addClientQuestion(ClientQuestion question) {
        question.setProject(this);
        this.clientQuestions.add(question);
    }
}
