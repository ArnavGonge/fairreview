package com.fairreview;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiFunction;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fairreview.model.MessageResponse;
import com.fasterxml.jackson.databind.ObjectMapper;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

//<Map<String, Object>, APIGatewayProxyResponseEvent> how to read this ? Map<String, Object>is da input and APIGatewayProxyResponseEvent is the response 
public class App implements RequestHandler<Map<String, Object>, APIGatewayProxyResponseEvent> {

    private final DynamoDbClient dynamoDb;
    private final ObjectMapper objMapper = new ObjectMapper();
    // bi function takes 2 input and returns one response ,It is essentially a way
    // to store a method inside a variable
    private final Map<String, BiFunction<Map<String, Object>, Context, APIGatewayProxyResponseEvent>> routes = new HashMap<>();

    // for aws
    public App() {
        this(createDynamoDbClient());
    }

    private static DynamoDbClient createDynamoDbClient() {
        DynamoDbClientBuilder builder = DynamoDbClient.builder()
                .region(Region.US_EAST_1);
        
        String endpoint = System.getenv("AWS_ENDPOINT_URL");
        if (endpoint != null && !endpoint.isEmpty()) {
            builder.endpointOverride(URI.create(endpoint));
        }
        
        return builder.build();
    }

    private void initializeRoutes() {
        routes.put("GET:/", this::handleHealthCheck);
        routes.put("POST:/reviews", this::handleAddReviews);
    }

    // for junit
    public App(DynamoDbClient dynamoDb) {
        this.dynamoDb = dynamoDb;
        initializeRoutes();
    }

    @Override
    public APIGatewayProxyResponseEvent handleRequest(Map<String, Object> input, Context context) {
        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();

        String path = Objects.toString(input.get("rawPath"), "/");
        String method = getMethod(input);

        if ("OPTIONS".equalsIgnoreCase(method)) {
            return response.withStatusCode(200).withBody("");
        }

        context.getLogger().log("input: " + input);

        String routeKey = method + ":" + path;
        context.getLogger().log("Routing request: " + routeKey);
        return routes.getOrDefault(routeKey, this::handleNotFound).apply(input, context);

    }

    private Map<String, String> getHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        return headers;
    }

    private String getMethod(Map<String, Object> input) {
        String method = Objects.toString(input.get("httpMethod"), "");
        if (method.isEmpty() && input.containsKey("requestContext")) {
            try {
                Map<String, Object> ctx = (Map<String, Object>) input.get("requestContext");
                Map<String, Object> http = (Map<String, Object>) ctx.get("http");
                method = Objects.toString(http.get("method"), "");
            } catch (Exception e) {
                return "";
            }
        }
        return method;
    }

    // Safer version of your extraction
    private String extractBodyFromRequest(Map<String, Object> input) {
        try {
            String bodyString = Objects.toString(input.get("body"), "");
            if (bodyString.isEmpty())
                throw new RuntimeException("Empty body");
            com.fasterxml.jackson.databind.JsonNode node = objMapper.readTree(bodyString);
            // Check if the "body" key actually exists in the JSON
            if (node.has("body")) {
                return node.get("body").asText();
            }
            // Fallback: If no "body" key, maybe the whole thing is the text?
            return bodyString;
        } catch (Exception e) {
            throw new RuntimeException("Invalid JSON or Missing 'body' key");
        }
    }

    private void saveToDynamoDB(String reviewId, String reviewText) {
        Map<String, AttributeValue> itemValues = new HashMap<>();
        itemValues.put("reviewId", AttributeValue.builder().s(reviewId).build());
        itemValues.put("content", AttributeValue.builder().s(reviewText).build());

        PutItemRequest request = PutItemRequest.builder().tableName("FairReview_Reviews_v2").item(itemValues)
                .build();

        dynamoDb.putItem(request);
    }

    private APIGatewayProxyResponseEvent createResponse(int code, String msg) {
        try {
            String json = objMapper.writeValueAsString(new MessageResponse(msg));
            return new APIGatewayProxyResponseEvent().withStatusCode(code).withBody(json).withHeaders(getHeaders());
        } catch (Exception e) {
            return new APIGatewayProxyResponseEvent().withStatusCode(500).withBody("{\"message\":\"Critical Error\"}");
        }
    }

    private APIGatewayProxyResponseEvent handleAddReviews(Map<String, Object> input, Context context) {
        String reviewId = UUID.randomUUID().toString();
        String reviewText = "";

        try {
            reviewText = extractBodyFromRequest(input);
            saveToDynamoDB(reviewId, reviewText);
            context.getLogger().log("Successfully saved Review" + reviewId);
            return createResponse(200, "SAVED REVIEW");

        } catch (Exception e) {
            context.getLogger().log("DB error " + e.getMessage());
            return createResponse(400, e.getMessage());

        }

    }

    private APIGatewayProxyResponseEvent handleHealthCheck(Map<String, Object> input, Context context) {
        return createResponse(200, "FairReview API is Online");
    }

    private APIGatewayProxyResponseEvent handleNotFound(Map<String, Object> input, Context context) {
        return createResponse(404, "Route not found");
    }
}
