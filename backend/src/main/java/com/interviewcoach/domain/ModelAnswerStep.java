package com.interviewcoach.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "model_answer_step")
public class ModelAnswerStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id")
    private Lesson lesson;

    @Column(nullable = false)
    private int ordinal;

    @Column(nullable = false)
    private String title;

    @Column(name = "narration_md", nullable = false)
    private String narrationMd;

    @Column(name = "diagram_mermaid", nullable = false)
    private String diagramMermaid;

    public Long getId() {
        return id;
    }

    public Lesson getLesson() {
        return lesson;
    }

    public void setLesson(Lesson lesson) {
        this.lesson = lesson;
    }

    public int getOrdinal() {
        return ordinal;
    }

    public void setOrdinal(int ordinal) {
        this.ordinal = ordinal;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getNarrationMd() {
        return narrationMd;
    }

    public void setNarrationMd(String narrationMd) {
        this.narrationMd = narrationMd;
    }

    public String getDiagramMermaid() {
        return diagramMermaid;
    }

    public void setDiagramMermaid(String diagramMermaid) {
        this.diagramMermaid = diagramMermaid;
    }
}
