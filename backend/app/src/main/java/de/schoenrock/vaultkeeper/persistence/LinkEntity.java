package de.schoenrock.vaultkeeper.persistence;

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
@Table(name = "note_link")
public class LinkEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_path")
    private NoteEntity source;

    @Column(nullable = false)
    private String target;

    private String heading;

    private String displayText;

    private String field;

    private String targetPath;

    public LinkEntity(String target, String heading, String displayText, String field, String targetPath) {
        this.target = target;
        this.heading = heading;
        this.displayText = displayText;
        this.field = field;
        this.targetPath = targetPath;

    }

    protected LinkEntity() {
    }

    void setSource(NoteEntity source) {
        this.source = source;
    }

    public Long getId() {
        return id;
    }

    public NoteEntity getSource() {
        return source;
    }

    public String getTarget() {
        return target;
    }

    public String getHeading() {
        return heading;
    }

    public String getDisplayText() {
        return displayText;
    }

    public String getField() {
        return field;
    }

    public String getTargetPath() {
        return targetPath;
    }
}
