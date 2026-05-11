package ai_example.controller;


import java.time.Duration;

import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Controller
@RequestMapping("/ai")
public class AIController {

    private final OllamaChatModel client;

    public AIController(OllamaChatModel client){
        this.client = client;
    }

    @GetMapping("/chat")
    public String chatPage() {
        return "ai-chat";
    }

    @GetMapping(value = "/prompt", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter promptResponse(@RequestParam("prompt") String prompt) {
        // Set timeout to 60 seconds for long-running AI responses
        SseEmitter emitter = new SseEmitter(Duration.ofSeconds(60).toMillis());
        
        // Stream AI response asynchronously without blocking
        client.stream(prompt)
            .doOnNext(chunk -> {
                try {
                    emitter.send(chunk, MediaType.TEXT_PLAIN);
                } catch (Exception e) {
                    emitter.completeWithError(e);
                }
            })
            .doOnError(emitter::completeWithError)
            .doOnComplete(emitter::complete)
            .subscribe();
        
        return emitter;
    }
    
    @GetMapping("/prompt-sync")
    public String promptResponseSync(@RequestParam("prompt") String prompt, Model model){
        // Fallback synchronous endpoint for non-streaming clients
        String response = client.call(prompt);
        
        model.addAttribute("prompt", prompt);
        model.addAttribute("response", response);
        
        return "ai-chat";
    }
}

