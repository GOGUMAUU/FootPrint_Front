package com.example.footprint.data.model;

public class Badge {

    // 배지 고유 ID
    public String id;

    // 배지 이름
    public String name;

    // 배지 이미지 주소
    public String iconUrl;

    // 배지 획득 날짜
    public String earnedAt;

    // 같은 챌린지를 달성한 친구 닉네임
    public java.util.List<String> friendNames = new java.util.ArrayList<>();

}
