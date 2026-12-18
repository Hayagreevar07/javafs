package com.crewova.controller;

import com.crewova.model.ChatMessage;
import com.crewova.model.Project;
import com.crewova.model.UserAccount;
import com.crewova.repository.ChatMessageRepository;
import com.crewova.repository.ProjectRepository;
import com.crewova.repository.UserAccountRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/projects/{projectId}/chat")
@CrossOrigin(origins = "*")
public class ChatController {

    private final ChatMessageRepository chatRepo;
    private final ProjectRepository projectRepo;
    private final UserAccountRepository userRepo;

    public ChatController(ChatMessageRepository chatRepo,
                          ProjectRepository projectRepo,
                          UserAccountRepository userRepo) {
        this.chatRepo = chatRepo;
        this.projectRepo = projectRepo;
        this.userRepo = userRepo;
    }

    @GetMapping
    public List<Map<String, Object>> getMessages(@PathVariable Long projectId) {
        List<ChatMessage> msgs = chatRepo.findByProjectIdOrderBySentAtAsc(projectId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (ChatMessage m : msgs) {
            out.add(toDto(m));
        }
        return out;
    }

    @PostMapping
    public ResponseEntity<?> sendMessage(@PathVariable Long projectId,
                                         @RequestHeader(value = "X-User-Id", required = false) Long headerUserId,
                                         @RequestBody Map<String, Object> body) {
        Long senderId = headerUserId != null
                ? headerUserId
                : (body.get("senderId") != null ? Long.valueOf(body.get("senderId").toString()) : null);
        if (senderId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Sender ID is required"));
        }
        String text = (String) body.getOrDefault("message", "");
        if (text.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Message cannot be empty"));
        }
        Project project = projectRepo.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        UserAccount sender = userRepo.findById(senderId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        ChatMessage msg = new ChatMessage();
        msg.setProject(project);
        msg.setSender(sender);
        msg.setSenderRole(sender.getRole());
        msg.setMessage(text.trim());
        msg = chatRepo.save(msg);
        return ResponseEntity.ok(toDto(msg));
    }

    private Map<String, Object> toDto(ChatMessage m) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", m.getId());
        map.put("projectId", m.getProject().getId());
        map.put("senderId", m.getSender().getId());
        map.put("senderName", m.getSender().getName());
        map.put("senderRole", m.getSenderRole().name());
        map.put("message", m.getMessage());
        map.put("sentAt", m.getSentAt().toString());
        return map;
    }
}
