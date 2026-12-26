package com.example.java.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TravelRecommendDTO {

    @NotBlank(message = "目的地不能为空")
    private String city;

    @NotNull(message = "预算不能为空")
    private Integer budget;

    @NotNull(message = "天数不能为空")
    private Integer days;
}
