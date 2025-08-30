package com.example.client;

import com.example.plugins.awsbedrock.AWSBedrockService;
import java.util.Scanner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Simple console client for testing AWS Bedrock Plugin
 * Allows direct testing of the plugin without Appian environment
 */
public class SimpleBedrockClient {
    
    private AWSBedrockService bedrockService;
    private ClientConfiguration config;
    private ResponseFormatter formatter;
    
    public static void main(String[] args) {
        SimpleBedrockClient client = new SimpleBedrockClient();
        client.run(args);
    }
    
    public void run(String[] args) {
        try {
            // Initialize components
            config = ClientConfiguration.loadConfiguration(args);
            formatter = new ResponseFormatter(config);
            initializePlugin();
            
            // Display welcome message
            formatter.printWelcome();
            formatter.printConfiguration(config);
            
            // Parse and execute based on arguments
            if (config.isInteractiveMode()) {
                runInteractiveMode();
            } else if (config.hasBatchFile()) {
                processBatchFile(config.getBatchFile());
            } else if (config.hasPrompt()) {
                executeSingleRequest();
            } else {
                formatter.printUsage();
            }
            
        } catch (Exception e) {
            System.err.println("Client Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void initializePlugin() {
        bedrockService = new AWSBedrockService();
        
        // Set AWS configuration
        bedrockService.setRegion(config.getAwsRegion());
        
        // Set credentials if provided
        if (config.hasCredentials()) {
            bedrockService.setAccessKeyId(config.getAccessKeyId());
            bedrockService.setSecretAccessKey(config.getSecretAccessKey());
        }
        
        System.out.println("Plugin initialized successfully.");
    }
    
    private void executeSingleRequest() {
        executeRequest(
            config.getModelId(),
            config.getPrompt(),
            config.getTemperature(),
            config.getMaxTokens()
        );
    }
    
    private void executeRequest(String modelId, String prompt, Double temperature, Integer maxTokens) {
        try {
            formatter.printRequestDetails(modelId, prompt, temperature, maxTokens);
            
            // Set input parameters
            bedrockService.setModelId(modelId);
            bedrockService.setPrompt(prompt);
            if (temperature != null) {
                bedrockService.setTemperature(temperature);
            }
            if (maxTokens != null) {
                bedrockService.setMaxTokens(maxTokens);
            }
            
            // Execute plugin
            System.out.println("Executing request...");
            long startTime = System.currentTimeMillis();
            bedrockService.run();
            long executionTime = System.currentTimeMillis() - startTime;
            
            // Capture results
            String response = bedrockService.getResponse();
            Boolean success = bedrockService.getSuccess();
            String errorMessage = bedrockService.getErrorMessage();
            
            // Display results
            formatter.printResponse(response, success, errorMessage, executionTime);
            
            // Save response if configured and successful
            if (config.shouldSaveResponses() && success != null && success) {
                String filename = formatter.saveResponseToFile(response, modelId, prompt);
                System.out.println("Response saved to: " + filename);
            }
            
        } catch (Exception e) {
            System.err.println("Execution Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void runInteractiveMode() {
        Scanner scanner = new Scanner(System.in);
        
        System.out.println("\n=== Interactive Mode ===");
        System.out.println("Type 'quit' to exit, 'help' for commands");
        
        while (true) {
            System.out.print("\nEnter prompt: ");
            String prompt = scanner.nextLine();
            
            if ("quit".equalsIgnoreCase(prompt.trim())) {
                System.out.println("Goodbye!");
                break;
            }
            
            if ("help".equalsIgnoreCase(prompt.trim())) {
                formatter.printInteractiveHelp();
                continue;
            }
            
            if (prompt.trim().isEmpty()) {
                System.out.println("Please enter a prompt or 'quit' to exit.");
                continue;
            }
            
            // Ask for model (optional)
            System.out.print("Model ID [" + config.getModelId() + "]: ");
            String modelInput = scanner.nextLine();
            String modelId = modelInput.trim().isEmpty() ? config.getModelId() : modelInput;
            
            // Ask for temperature (optional)
            System.out.print("Temperature [" + config.getTemperature() + "]: ");
            String tempInput = scanner.nextLine();
            Double temperature = tempInput.trim().isEmpty() ? config.getTemperature() : 
                Double.parseDouble(tempInput);
            
            executeRequest(modelId, prompt, temperature, config.getMaxTokens());
        }
        
        scanner.close();
    }
    
    private void processBatchFile(String filename) {
        try {
            System.out.println("\n=== Batch Processing Mode ===");
            System.out.println("Reading prompts from: " + filename);
            
            List<String> lines = Files.readAllLines(Paths.get(filename));
            int promptCount = 0;
            
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i).trim();
                
                // Skip empty lines and comments
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                
                promptCount++;
                System.out.println("\n--- Processing prompt " + promptCount + " ---");
                executeRequest(config.getModelId(), line, config.getTemperature(), config.getMaxTokens());
                
                // Add delay between requests to avoid rate limiting
                if (i < lines.size() - 1) {
                    Thread.sleep(1000); // 1 second delay
                }
            }
            
            System.out.println("\nBatch processing completed. Processed " + promptCount + " prompts.");
            
        } catch (IOException e) {
            System.err.println("Error reading batch file: " + e.getMessage());
        } catch (InterruptedException e) {
            System.err.println("Batch processing interrupted: " + e.getMessage());
        }
    }
}
