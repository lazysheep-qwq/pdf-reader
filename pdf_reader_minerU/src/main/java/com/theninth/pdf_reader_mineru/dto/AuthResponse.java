package com.theninth.pdf_reader_mineru.dto;

public class AuthResponse {
    private String token;
    private Integer uid;
    private String username;
    public AuthResponse(String token, Integer uid, String username){
        this.token = token; this.uid = uid; this.username = username;
    }
    // getters
    public String getToken(){return token;}
    public Integer getUid(){return uid;}
    public String getUsername(){return username;}
}
