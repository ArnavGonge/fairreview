package com.fairreview;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

public class AppTest {

    private App app;
    private DynamoDbClient mockDynamoDb;
    private Context mockContext;
    private LambdaLogger mockLogger;

    @BeforeEach
    public void setUp() {
        // Initialize mocks
        mockDynamoDb = mock(DynamoDbClient.class);
        mockContext = mock(Context.class);
        mockLogger = mock(LambdaLogger.class);
        
        // Mock the context logger to prevent NullPointerExceptions
        when(mockContext.getLogger()).thenReturn(mockLogger);
        
        // Inject the mock DynamoDB into the app using the JUnit constructor
        app = new App(mockDynamoDb);
    }

    @Test
    public void testHandleHealthCheck() {
        // Prepare input for GET /
        Map<String, Object> input = new HashMap<>();
        input.put("rawPath", "/");
        input.put("httpMethod", "GET");

        APIGatewayProxyResponseEvent response = app.handleRequest(input, mockContext);

        assertEquals(200, response.getStatusCode());
        assertTrue(response.getBody().contains("FairReview API is Online"));
    }

    @Test
    public void testHandleAddReviews_Success() {
        // Prepare input for POST /reviews
        Map<String, Object> input = new HashMap<>();
        input.put("rawPath", "/reviews");
        input.put("httpMethod", "POST");
        input.put("body", "{\"body\": \"This is a great test review!\"}");

        APIGatewayProxyResponseEvent response = app.handleRequest(input, mockContext);

        // Verify DynamoDB was called once
        verify(mockDynamoDb, times(1)).putItem(ArgumentMatchers.any(PutItemRequest.class));
        
        assertEquals(200, response.getStatusCode());
        assertTrue(response.getBody().contains("SAVED REVIEW") || response.getBody().contains("Fetching reviews"));
    }

    @Test
    public void testHandleNotFound() {
        // Prepare input for a route that doesn't exist
        Map<String, Object> input = new HashMap<>();
        input.put("rawPath", "/non-existent");
        input.put("httpMethod", "GET");

        APIGatewayProxyResponseEvent response = app.handleRequest(input, mockContext);

        assertEquals(404, response.getStatusCode());
        assertTrue(response.getBody().contains("Route not found"));
    }

    @Test
    public void testHandleOptionsRequest() {
        // Prepare input for OPTIONS
        Map<String, Object> input = new HashMap<>();
        input.put("httpMethod", "OPTIONS");

        APIGatewayProxyResponseEvent response = app.handleRequest(input, mockContext);

        assertEquals(200, response.getStatusCode());
        assertEquals("", response.getBody());
    }
}