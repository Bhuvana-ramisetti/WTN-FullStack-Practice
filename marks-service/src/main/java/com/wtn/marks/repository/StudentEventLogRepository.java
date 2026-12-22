package com.wtn.marks.repository;

import com.wtn.marks.entity.StudentEventLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudentEventLogRepository extends JpaRepository<StudentEventLog, Long> {
    List<StudentEventLog> findTop20ByOrderByReceivedAtDesc();
}
