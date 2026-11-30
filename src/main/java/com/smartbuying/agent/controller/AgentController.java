package com.smartbuying.agent.controller;

import com.smartbuying.agent.dto.AgentChatRequest;
import com.smartbuying.agent.dto.AgentChatResponse;
import com.smartbuying.agent.dto.PurchaseIntent;
import com.smartbuying.agent.service.AgentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/chat")
    public ResponseEntity<AgentChatResponse> chat(
        @Valid @RequestBody AgentChatRequest request
    ) {
        AgentChatResponse response = agentService.chat(request.message());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/intent")
    public PurchaseIntent extractPurchaseIntent(
        @Valid @RequestBody AgentChatRequest request
    ) {
        return agentService.extractPurchaseIntent(request.message());
    }
}