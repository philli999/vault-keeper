package de.schoenrock.vaultkeeper.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface NoteRepository extends JpaRepository<NoteEntity, String> {

    List<NoteEntity> findByCategoryOrderByTitle(String category);

    @EntityGraph(attributePaths = "links")
    @Query("select n from NoteEntity n order by n.path")
    List<NoteEntity> findAllWithLinks();
}