package de.schoenrock.vaultkeeper.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NoteRepository extends JpaRepository<NoteEntity, String> {

    @EntityGraph(attributePaths = "links")
    List<NoteEntity> findByCategoryOrderByTitle(String category);

    @EntityGraph(attributePaths = "links")
    @Query("select n from NoteEntity n order by n.path")
    List<NoteEntity> findAllWithLinks();

    @Query(value = """
            select * from note
            where frontmatter ->> :key = :value
            """, nativeQuery = true)
    List<NoteEntity> findByFrontmatterField(@Param("key") String key,
                                            @Param("value") String value);

    @EntityGraph(attributePaths = "tags")
    @Query("""
        select distinct n from NoteEntity n left join n.tags t
        where (:category is null or n.category = :category)
          and (:tag is null or t = :tag)
        order by n.title
        """)
    List<NoteEntity> findFiltered(@Param("category") String category,
                                  @Param("tag") String tag);

    interface SearchHitView {
        String getPath();
        String getTitle();
        String getCategory();
        String getSnippet();
    }

    @Query(value = """
        select path, title, category,
               ts_headline('german', body, query,
                           'StartSel=«, StopSel=», MaxWords=20, MinWords=8') as snippet
        from note, websearch_to_tsquery('german', :q) as query
        where search @@ query
        order by ts_rank(search, query) desc, title
        limit 20
        """, nativeQuery = true)
    List<SearchHitView> search(@Param("q") String q);
}