package com.vahan.oneops.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findAllByOrderByCreatedAtDesc();

    boolean existsByDrawingNo(String drawingNo);

    /** Order numbers of one financial year, to find the next one. */
    @org.springframework.data.jpa.repository.Query("select p.orderNumber from Project p where p.orderNumber like :pattern")
    List<String> orderNumbersLike(@org.springframework.data.repository.query.Param("pattern") String pattern);
}
