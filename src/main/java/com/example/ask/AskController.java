package com.example.ask;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AskController {

    public record AskRequest(String question) {}
    public record AskResponse(String answer) {}

    private final ClaudeService claude;

    public AskController(ClaudeService claude) {
        this.claude = claude;
    }

    @PostMapping("/ask")
    public AskResponse ask(@RequestBody AskRequest req) {
        return new AskResponse(claude.ask(req.question()));
    }
}
