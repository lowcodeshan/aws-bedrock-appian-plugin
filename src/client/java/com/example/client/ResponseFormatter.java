package com.example.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Handles formatting and display of responses for the Simple Bedrock Client
 */
public class ResponseFormatter {
    
    private ClientConfiguration config;
    private static final String SEPARATOR = "=====================================";
    private static final String SUB_SEPARATOR = "-------------------------------------";
    
    public ResponseFormatter(ClientConfiguration config) {
        this.config = config;
    }
    
    public void printWelcome() {
        System.out.println(SEPARATOR);
        System.out.println("AWS Bedrock Plugin Test Client");
        System.out.println(SEPARATOR);
    }
    
    public void printConfiguration(ClientConfiguration config) {
        System.out.println("\nConfiguration:");
        System.out.println("  Model: " + config.getModelId());
        System.out.println("  Region: " + config.getAwsRegion());
        System.out.println("  Temperature: " + config.getTemperature());
        System.out.println("  Max Tokens: " + config.getMaxTokens());
        System.out.println("  Save Responses: " + config.shouldSaveResponses());
        if (config.hasCredentials()) {
            System.out.println("  AWS Credentials: Provided via parameters");
        } else {
            System.out.println("  AWS Credentials: Using default credential chain");
        }
    }
    
    public void printRequestDetails(String modelId, String prompt, Double temperature, Integer maxTokens) {
        System.out.println("\nRequest Details:");
        System.out.println("  Model: " + modelId);
        System.out.println("  Temperature: " + temperature);
        System.out.println("  Max Tokens: " + maxTokens);
        System.out.println("  Prompt: \"" + truncatePrompt(prompt, 100) + "\"");
    }
    
    public void printResponse(String response, Boolean success, String errorMessage, long executionTime) {
        System.out.println("\n" + SUB_SEPARATOR);
        
        if (success != null && success) {
            System.out.println("Response (Success: true, Time: " + formatTime(executionTime) + "):");
            System.out.println(SUB_SEPARATOR);
            System.out.println(response);
            System.out.println(SUB_SEPARATOR);
            
            // Print statistics
            System.out.println("\nStatistics:");
            System.out.println("  Execution Time: " + formatTime(executionTime));
            System.out.println("  Response Length: " + (response != null ? response.length() : 0) + " characters");
            System.out.println("  Status: SUCCESS");
            
        } else {
            System.out.println("Response (Success: false, Time: " + formatTime(executionTime) + "):");
            System.out.println(SUB_SEPARATOR);
            System.out.println("ERROR: " + (errorMessage != null ? errorMessage : "Unknown error occurred"));
            System.out.println(SUB_SEPARATOR);
            
            System.out.println("\nStatistics:");
            System.out.println("  Execution Time: " + formatTime(executionTime));
            System.out.println("  Status: FAILED");
        }
        
        System.out.println(SEPARATOR);
    }
    
    public String saveResponseToFile(String response, String modelId, String prompt) {
        try {
            // Create output directory if it doesn't exist
            Path outputDir = Paths.get(config.getOutputDirectory());
            if (!Files.exists(outputDir)) {
                Files.createDirectories(outputDir);
            }
            
            // Generate filename with timestamp
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String filename = "response_" + timestamp + ".txt";
            Path filePath = outputDir.resolve(filename);
            
            // Create file content
            StringBuilder content = new StringBuilder();
            content.append("AWS Bedrock Response\n");
            content.append("Generated: ").append(LocalDateTime.now()).append("\n");
            content.append("Model: ").append(modelId).append("\n");
            content.append("Prompt: ").append(prompt).append("\n");
            content.append("\n").append(SUB_SEPARATOR).append("\n");
            content.append("Response:\n");
            content.append(response);
            content.append("\n").append(SUB_SEPARATOR).append("\n");
            
            // Write to file
            Files.write(filePath, content.toString().getBytes());
            
            return filePath.toString();
            
        } catch (IOException e) {
            System.err.println("Error saving response to file: " + e.getMessage());
            return null;
        }
    }
    
    public void printInteractiveHelp() {
        System.out.println("\nInteractive Mode Commands:");
        System.out.println("  - Type any text to send as a prompt to the AI model");
        System.out.println("  - You'll be asked for model ID and temperature (press Enter for defaults)");
        System.out.println("  - Type 'quit' to exit");
        System.out.println("  - Type 'help' to see this message again");
        System.out.println("\nAvailable Models:");
        System.out.println("  - anthropic.claude-3-sonnet-20240229-v1:0 (Claude 3 Sonnet)");
        System.out.println("  - anthropic.claude-3-haiku-20240307-v1:0 (Claude 3 Haiku)");
        System.out.println("  - meta.llama-3-8b-instruct-v1:0 (Llama 3 8B)");
        System.out.println("  - meta.llama-3-70b-instruct-v1:0 (Llama 3 70B)");
        System.out.println("  - amazon.titan-text-express-v1 (Titan Text Express)");
        System.out.println("  - Or use shortcuts: claude, llama, titan");
    }
    
    public void printUsage() {
        System.out.println("\nNo prompt provided. Use one of the following options:");
        System.out.println("  --prompt \"Your prompt here\"    - Execute single prompt");
        System.out.println("  --interactive                  - Enter interactive mode");
        System.out.println("  --batch-file prompts.txt       - Process multiple prompts from file");
        System.out.println("  --help                         - Show detailed help");
        System.out.println("\nExample:");
        System.out.println("  java SimpleBedrockClient --prompt \"Hello, how are you?\"");
    }
    
    private String truncatePrompt(String prompt, int maxLength) {
        if (prompt == null) return "null";
        if (prompt.length() <= maxLength) return prompt;
        return prompt.substring(0, maxLength) + "...";
    }
    
    private String formatTime(long milliseconds) {
        if (milliseconds < 1000) {
            return milliseconds + "ms";
        } else {
            double seconds = milliseconds / 1000.0;
            return String.format("%.2fs", seconds);
        }
    }
}
