package pl.mobywatel.incidentreporting.classification.infrastructure.ollama;

record OllamaChatResponse(OllamaMessage message) {

    String content() {
        return message == null || message.content() == null ? "" : message.content();
    }
}