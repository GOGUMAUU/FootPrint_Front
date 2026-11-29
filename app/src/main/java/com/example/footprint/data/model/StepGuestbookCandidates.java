package com.example.footprint.data.model;

import java.util.List;

// 차수 인증에 사용할 수 있는 내 방명록 목록
public class StepGuestbookCandidates {

    public long stepId;
    public int radiusMeters;
    public List<Candidate> guestbooks;

    public static class Candidate {
        public long guestbookId;
        public String content;
        public String locationName;
        public String visibility;
        public String createdAt;
        public double distanceMeters;
    }
}
