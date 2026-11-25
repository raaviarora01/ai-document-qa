package io.github.raaviarora.documentqa.qa.controller;

import io.github.raaviarora.documentqa.qa.dto.AnswerResponse;
import io.github.raaviarora.documentqa.qa.dto.AskQuestionRequest;
import io.github.raaviarora.documentqa.qa.service.QuestionAnswerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/qa")
public class QuestionAnswerController {

    private final QuestionAnswerService questionAnswerService;

    public QuestionAnswerController(QuestionAnswerService questionAnswerService) {
        this.questionAnswerService = questionAnswerService;
    }

    @PostMapping("/ask")
    public ResponseEntity<AnswerResponse> askQuestion(@Valid @RequestBody AskQuestionRequest askQuestionRequest){
        AnswerResponse response = questionAnswerService.askQuestion(askQuestionRequest);

        return ResponseEntity.ok(response);
    }
}
