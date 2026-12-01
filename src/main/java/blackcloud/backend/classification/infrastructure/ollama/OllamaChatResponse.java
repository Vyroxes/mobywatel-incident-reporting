package blackcloud.backend.classification.infrastructure.ollama;

record OllamaChatResponse(OllamaMessage message) {

    String content() {
        return message == null || message.content() == null ? "" : message.content();
    }
}
