package com.a2v.common.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class ChecklistUpdateDTO {

    private String status;

    private LocalDate actualDate;

    private String remark;
}
