package com.rassini.poliza.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "app")
public class AppPolizaProperties {

    private SecurityProps security = new SecurityProps();
    private WorkflowProps workflow = new WorkflowProps();
    private OpenAiProps openai = new OpenAiProps();
    private StorageProps storage = new StorageProps();

    @Data
    public static class SecurityProps {
        private JwtProps jwt = new JwtProps();

        @Data
        public static class JwtProps {
            private String secret = "CHANGE_ME_DEV_SECRET_CHANGE_ME_DEV_SECRET_123456789";
            private String issuer = "";
            private String audience = "";
            private String defaultRole = "ROLE_SOLICITANTE";
        }
    }

    @Data
    public static class WorkflowProps {
        private String baseUrl = "http://localhost:8085";
        private String applicationCode = "POLIZA_ELECTRONICA";
        private String processDefinitionKey = "EVALUACION_PROVEEDORES";
        private String serviceApiKey = "RASSINI_WORKFLOW_INTERNAL_KEY_2026";
        private int connectTimeoutMs = 5000;
        private int readTimeoutMs = 10000;
    }

    @Data
    public static class OpenAiProps {
        private String apiKey = "";
        private String url = "https://api.openai.com/v1/chat/completions";
        private String model = "gpt-4o-mini";
        private int timeoutMs = 20000;
    }

    @Data
    public static class StorageProps {
        private String documentsPath = "./storage/documentos";
    }
}
