package com.example.footprint.data.model;

import java.io.Serializable;

public class MapFilterState implements Serializable {
    private String period;   // null(전체), "7d", "30d"
    private String ageGroup; // null(전체), "10s", "20s", "30s"

    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }

    public String getAgeGroup() { return ageGroup; }
    public void setAgeGroup(String ageGroup) { this.ageGroup = ageGroup; }


    private Long selectedUserId; // null = 전체, non-null = 특정 팔로잉 유저

    public Long getSelectedUserId() { return selectedUserId; }
    public void setSelectedUserId(Long selectedUserId) { this.selectedUserId = selectedUserId; }

    private boolean lettersOnly; // 편지만 보기 (내가 보낸 안 읽힌 편지도 흐리게)

    public boolean isLettersOnly() { return lettersOnly; }
    public void setLettersOnly(boolean lettersOnly) { this.lettersOnly = lettersOnly; }
    /** 서버 쿼리용: 꺼져 있으면 파라미터 자체를 안 보냄 */
    public Boolean lettersParam() { return lettersOnly ? Boolean.TRUE : null; }

    public void reset() {
        this.lettersOnly = false;
        this.period = null;
        this.ageGroup = null;
    }
}
