package com.example.ask;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/rag")
public class RagController {

    public record RagRequest(String question) {}

    private final RagService rag;

    public RagController(RagService rag) {
        this.rag = rag;
    }

    @PostMapping("/ask")
    public RagService.RagAnswer ask(@RequestBody RagRequest req) {
        return rag.ask(req.question());
    }
}
