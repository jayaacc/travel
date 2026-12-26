package com.example.java.controller;

import com.example.java.common.Result;
import com.example.java.dto.TravelRecommendDTO;
import com.example.java.service.DeepSeekService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/travel")
public class TravelController {

    private final DeepSeekService deepSeekService;

    public TravelController(DeepSeekService deepSeekService) {
        this.deepSeekService = deepSeekService;
    }

    @GetMapping(value = "/hello", produces = MediaType.APPLICATION_JSON_VALUE)
    public String hello() {
        return "hello word";
    }

    @PostMapping("/recommend")
    public Result<JsonNode> recommend(@Valid @RequestBody TravelRecommendDTO dto) {
        return Result.success(deepSeekService.recommend(dto));
    }
}
