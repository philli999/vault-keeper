package de.schoenrock.vaultkeeper.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Entity
@Table(name = "note")
public class NoteEntity {

    @Id
    private String path;

    @Column(nullable = false)
    private String title;

    private String category;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, Object> frontmatter;

    @Column(nullable = false)
    private String body;

    @ElementCollection
    @CollectionTable(name = "note_tag", joinColumns = @JoinColumn(name = "note_path"))
    @Column(name = "tag")
    private Set<String> tags = new LinkedHashSet<>();

    @OneToMany(mappedBy = "source", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LinkEntity> links = new ArrayList<>();

    public NoteEntity(String path, String title, String category,
                      Map<String, Object> frontmatter, String body, Set<String> tags) {
        this.path = path;
        this.title = title;
        this.category = category;
        this.frontmatter = frontmatter;
        this.body = body;
        this.tags = new LinkedHashSet<>(tags);
    }

    protected NoteEntity() {

    }

    public void addLink(LinkEntity link) {
        links.add(link);
        link.setSource(this);
    }

    public String getPath() {
        return path;
    }

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public Map<String, Object> getFrontmatter() {
        return frontmatter;
    }

    public String getBody() {
        return body;
    }

    public Set<String> getTags() {
        return tags;
    }

    public List<LinkEntity> getLinks() {
        return links;
    }
}
