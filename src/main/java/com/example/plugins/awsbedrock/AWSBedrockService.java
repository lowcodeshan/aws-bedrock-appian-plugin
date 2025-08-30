package com.example.plugins.awsbedrock;

import com.appiancorp.suiteapi.process.framework.AppianSmartService;
import com.appiancorp.suiteapi.process.framework.Input;
import com.appiancorp.suiteapi.process.framework.Required;

import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelResponse;
import software.amazon.awssdk.core.SdkBytes;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.HashMap;

/**
 * AWS Bedrock Smart Service for Appian
 * Integrates with AWS Bedrock API to provide AI model capabilities
 */
public class AWSBedrockService extends AppianSmartService {
    
    private static final Logger logger = LoggerFactory.getLogger(AWSBedrockService.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    // Input parameters
    private String modelId;
    private String prompt;
    private Double temperature;
    private Integer maxTokens;
    private String region;
    private String accessKeyId;
    private String secretAccessKey;
    
    // Output parameters
    private String response;
    private String errorMessage;
    private Boolean success;
    
    // AWS Client
    private BedrockRuntimeClient bedrockClient;
    
    @Override
    public void run() {
        try {
            logger.info("Starting AWS Bedrock service execution");
            
            // Validate inputs
            validateInputs();
            
            // Initialize AWS client
            initializeBedrockClient();
            
            // Invoke Bedrock model
            invokeBedrockModel();
            
            // Set success output
            this.success = true;
            this.errorMessage = null;
            
            logger.info("AWS Bedrock service execution completed successfully");
            
        } catch (Exception e) {
            logger.error("Error in AWS Bedrock service execution", e);
            this.success = false;
            this.errorMessage = e.getMessage();
            this.response = null;
        }
    }
    
    /**
     * Validate required inputs
     */
    private void validateInputs() throws Exception {
        if (modelId == null || modelId.trim().isEmpty()) {
            throw new Exception("Model ID is required");
        }
        
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new Exception("Prompt is required");
        }
        
        if (region == null || region.trim().isEmpty()) {
            throw new Exception("AWS Region is required");
        }
    }
    
    /**
     * Initialize AWS Bedrock client
     */
    private void initializeBedrockClient() {
        // In production, this should use IAM roles or environment variables
        // For development, using access keys (not recommended for production)
        if (accessKeyId != null && secretAccessKey != null) {
            bedrockClient = BedrockRuntimeClient.builder()
                .region(software.amazon.awssdk.regions.Region.of(region))
                .credentialsProvider(() -> software.amazon.awssdk.auth.credentials.AwsBasicCredentials.create(
                    accessKeyId, secretAccessKey))
                .build();
        } else {
            // Use default credential provider chain
            bedrockClient = BedrockRuntimeClient.builder()
                .region(software.amazon.awssdk.regions.Region.of(region))
                .build();
        }
    }
    
    /**
     * Invoke AWS Bedrock model
     */
    private void invokeBedrockModel() throws Exception {
        // Prepare request body based on model type
        String requestBody = prepareRequestBody();
        
        // Create invoke request
        InvokeModelRequest request = InvokeModelRequest.builder()
            .modelId(modelId)
            .body(SdkBytes.fromUtf8String(requestBody))
            .build();
        
        // Invoke model
        InvokeModelResponse response = bedrockClient.invokeModel(request);
        
        // Parse response
        parseResponse(response);
    }
    
    /**
     * Prepare request body based on model type
     */
    private String prepareRequestBody() throws Exception {
        Map<String, Object> requestMap = new HashMap<>();
        
        if (modelId.startsWith("anthropic.claude") || modelId.startsWith("us.anthropic.claude")) {
            // Claude 3+ format (messages API)
            Map<String, Object> message = new HashMap<>();
            message.put("role", "user");
            message.put("content", prompt);
            
            requestMap.put("anthropic_version", "bedrock-2023-05-31");
            requestMap.put("messages", new Object[]{message});
            requestMap.put("max_tokens", maxTokens != null ? maxTokens : 1000);
            if (temperature != null) {
                requestMap.put("temperature", temperature);
            }
        } else if (modelId.startsWith("meta.llama")) {
            // Llama format
            requestMap.put("prompt", prompt);
            requestMap.put("max_gen_len", maxTokens != null ? maxTokens : 1000);
            if (temperature != null) {
                requestMap.put("temperature", temperature);
            }
        } else if (modelId.startsWith("amazon.titan")) {
            // Titan format
            requestMap.put("inputText", prompt);
            requestMap.put("textGenerationConfig", Map.of(
                "maxTokenCount", maxTokens != null ? maxTokens : 1000,
                "temperature", temperature != null ? temperature : 0.7
            ));
        }
        
        return objectMapper.writeValueAsString(requestMap);
    }
    
    /**
     * Parse Bedrock response
     */
    private void parseResponse(InvokeModelResponse response) throws Exception {
        String responseBody = response.body().asUtf8String();
        JsonNode responseNode = objectMapper.readTree(responseBody);
        
        if (modelId.startsWith("anthropic.claude") || modelId.startsWith("us.anthropic.claude")) {
            // Claude 3+ format (messages API response)
            JsonNode contentArray = responseNode.path("content");
            if (contentArray.isArray() && contentArray.size() > 0) {
                this.response = contentArray.get(0).path("text").asText();
            } else {
                this.response = responseNode.path("completion").asText(); // fallback for older Claude
            }
        } else if (modelId.startsWith("meta.llama")) {
            this.response = responseNode.path("generation").asText();
        } else if (modelId.startsWith("amazon.titan")) {
            this.response = responseNode.path("results").path(0).path("outputText").asText();
        }
    }
    
    // Input setters with annotations
    @Input(required = Required.ALWAYS)
    public void setModelId(String modelId) {
        this.modelId = modelId;
    }
    
    @Input(required = Required.ALWAYS)
    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }
    
    @Input(required = Required.OPTIONAL)
    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }
    
    @Input(required = Required.OPTIONAL)
    public void setMaxTokens(Integer maxTokens) {
        this.maxTokens = maxTokens;
    }
    
    @Input(required = Required.ALWAYS)
    public void setRegion(String region) {
        this.region = region;
    }
    
    @Input(required = Required.OPTIONAL)
    public void setAccessKeyId(String accessKeyId) {
        this.accessKeyId = accessKeyId;
    }
    
    @Input(required = Required.OPTIONAL)
    public void setSecretAccessKey(String secretAccessKey) {
        this.secretAccessKey = secretAccessKey;
    }
    
    // Output getters
    public String getResponse() {
        return response;
    }
    
    public String getErrorMessage() {
        return errorMessage;
    }
    
    public Boolean getSuccess() {
        return success;
    }
}
