package de.schoenrock.vaultkeeper.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LinkRepository extends JpaRepository<LinkEntity, Long> {

    @Query("""
            select distinct l.source.path from LinkEntity l
            where l.targetPath = :path
              and l.source.path <> :path
            order by l.source.path
            """)
    List<String> findBacklinkSources(@Param("path") String path);
}
