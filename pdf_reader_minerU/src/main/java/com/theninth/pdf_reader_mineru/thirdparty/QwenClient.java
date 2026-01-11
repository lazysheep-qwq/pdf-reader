package com.theninth.pdf_reader_mineru.thirdparty;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Qwen client implemented using the OpenAI Java SDK (OpenAIOkHttpClient).
 * Works with DashScope / Model Studio when baseUrl is set to
 * https://dashscope.aliyuncs.com/compatible-mode/v1
 */
@Component
public class QwenClient {

    private final OpenAIClient client;
    private final String model;

    public QwenClient(@Value("${thirdparty.qwen.api-key}") String apiKey,
                      @Value("${thirdparty.qwen.api-url}") String baseUrl,
                      @Value("${thirdparty.qwen.model:qwen-plus}") String model) {

        this.client = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl) // e.g. https://dashscope.aliyuncs.com/compatible-mode/v1
                .build();
        this.model = model;
    }

    /**
     * Send markdown (as system message) + user prompt to the model and return assistant text.
     * Synchronous call that returns the first choice's message content.
     */
    public Optional<String> chatWithMarkdown(String markdownContext, String userPrompt) throws Exception {
        // Build params: put markdown in system message and user's question as user message
        ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                .addSystemMessage(markdownContext == null ? "" : markdownContext)
                .addUserMessage(userPrompt == null ? "" : userPrompt)
                .model(model)
                // optionally set temperature / max tokens here if desired:
                // .temperature(0.2)
                // .maxTokens(2048)
                .build();

        ChatCompletion completion = client.chat().completions().create(params);

        if (completion == null) return "".describeConstable();

        // Try to extract choices[0].message.content() in a safe way
        try {
            if (completion.choices() != null && !completion.choices().isEmpty()) {
                var first = completion.choices().get(0);
                if (first.message() != null && first.message().content() != null) {
                    return first.message().content();
                }
            }
        } catch (Exception e) {
            // fallthrough to toString fallback
        }

        // fallback: return toString() of completion
        return completion.toString().describeConstable();
    }
}
