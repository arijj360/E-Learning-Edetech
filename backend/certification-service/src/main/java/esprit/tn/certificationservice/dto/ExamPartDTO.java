package esprit.tn.certificationservice.dto;

import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor
public class ExamPartDTO {
    private int partOrder;
    private String taskType;
    private int durationMin;
}
