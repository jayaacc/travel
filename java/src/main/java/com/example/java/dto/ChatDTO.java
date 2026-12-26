package com.example.java.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatDTO {

    @NotBlank(message = "消息内容不能为空")
    private String content;
}
