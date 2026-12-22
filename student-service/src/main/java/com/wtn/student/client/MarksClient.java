package com.wtn.student.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "marks-service")
public interface MarksClient {

    @GetMapping("/api/marks/summary/overall")
    Map<String, Object> getOverallMarksSummary();

    @GetMapping("/api/marks/student/{studentId}/summary")
    Map<String, Object> getStudentMarksSummary(@PathVariable("studentId") Long studentId);
}
