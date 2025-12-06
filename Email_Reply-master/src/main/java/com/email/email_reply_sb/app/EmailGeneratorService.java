package com.email.email_reply_sb.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

@Service
public class EmailGeneratorService {

    private final WebClient webClient;


@Value("${gemini.api.url}")
private String geminiApiUrl;

@Value("${gemini.api.key}")
private String geminiApiKey;

    public EmailGeneratorService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    public String   generateEmailReply(EmailRequest emailRequest) {
        // Build the prompt
        String prompt = buildPrompt(emailRequest);
        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))

        )
        );

        // Craft a request
        // Do request and get response
      String response=webClient.post().uri(geminiApiUrl)
              .header("Content-Type","application/json")
              .header("X-goog-api-key",geminiApiKey)
              .bodyValue(requestBody)
              .retrieve()
              .bodyToMono(String.class)
              .block();


        //Extract Response and Return

        return extractResponseContent(response);
    }

    private String extractResponseContent(String response) {
        try{
            ObjectMapper mapper =new ObjectMapper();
            JsonNode rootNode=mapper.readTree(response);
            String rawText= rootNode.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();
            String[] parts = rawText.split("\\*\\*Option");
            if (parts.length > 1) {
                return "**Option" + parts[1].trim();  // keep the "Option 1" text
            }
            return rawText.trim(); // fallback

        } catch (Exception e) {
            return "Error processing request:" + e.getMessage();
//            throw new RuntimeException(e);
        }
    }

    private String buildPrompt(EmailRequest emailRequest) {

     StringBuilder prompt =new StringBuilder();
     prompt.append("Generate a professional email reply for the following email content");

     if(emailRequest.getTone()!=null && !emailRequest.getTone().isEmpty()){
          prompt.append("Use a ").append(emailRequest.getTone()).append("tone.");
     }
     prompt.append("\nOriginal email:\n").append(emailRequest.getEmailContent());
     return prompt.toString();
    }
}
