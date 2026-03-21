package com.fairreview.model;

public class MessageResponse {
    public String message;
    public MessageResponse(String message){
        this.message = message;
    }
    public MessageResponse() {}
    
    public String getMessage(){
        return message;
    }
    public void setMessage(String message){
        this.message = message;
    }
}
