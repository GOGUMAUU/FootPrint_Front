package com.example.footprint.util;

/**
 * 좌표 → 지역(7개 권역). 경계 폴리곤 대신 주요 도시 기준점 중 가장 가까운 곳의 권역으로 판단한다.
 * (경계 근처는 살짝 틀릴 수 있지만 목록 분류용으로 충분하고, 네트워크·API 키가 필요 없음)
 */
public final class KoreaRegions {
    private KoreaRegions() {}

    public static final String[] NAMES = {"서울", "경기·인천", "강원", "충청", "전라", "경상", "제주"};
    public static final String[] SUBS = {
            "서울특별시", "경기도 · 인천", "강원특별자치도", "대전 · 세종 · 충북 · 충남",
            "광주 · 전북 · 전남", "부산 · 대구 · 울산 · 경북 · 경남", "제주특별자치도"};

    private static final int SEOUL = 0, GYEONGGI = 1, GANGWON = 2, CHUNGCHEONG = 3, JEOLLA = 4, GYEONGSANG = 5, JEJU = 6;

    // {위도, 경도, 권역}
    private static final double[][] ANCHORS = {
            {37.5665, 126.9780, SEOUL}, {37.4979, 127.0276, SEOUL}, {37.6540, 127.0560, SEOUL},
            {37.5510, 126.8490, SEOUL}, {37.5140, 127.1060, SEOUL}, {37.6020, 126.9290, SEOUL},
            {37.4560, 126.7050, GYEONGGI}, {37.2630, 127.0280, GYEONGGI}, {37.4200, 127.1260, GYEONGGI},
            {37.6580, 126.8320, GYEONGGI}, {37.7380, 127.0340, GYEONGGI}, {37.7600, 126.7800, GYEONGGI},
            {37.2410, 127.1770, GYEONGGI}, {36.9920, 127.1120, GYEONGGI}, {37.3220, 126.8310, GYEONGGI},
            {37.2720, 127.4350, GYEONGGI}, {37.8310, 127.5100, GYEONGGI}, {37.4920, 127.4880, GYEONGGI},
            {37.8950, 127.2000, GYEONGGI}, {38.0960, 127.0750, GYEONGGI}, {37.1990, 126.8310, GYEONGGI},
            {37.6150, 126.7160, GYEONGGI}, {37.0080, 127.2800, GYEONGGI}, {37.2980, 127.6370, GYEONGGI},
            {37.6360, 127.2160, GYEONGGI}, {37.7470, 126.4880, GYEONGGI},
            {37.8810, 127.7300, GANGWON}, {37.3420, 127.9200, GANGWON}, {37.7520, 128.8760, GANGWON},
            {38.2070, 128.5910, GANGWON}, {37.5250, 129.1140, GANGWON}, {37.1640, 128.9860, GANGWON},
            {37.4500, 129.1650, GANGWON}, {38.1470, 127.3130, GANGWON}, {37.6970, 127.8890, GANGWON},
            {37.1840, 128.4620, GANGWON}, {37.3810, 128.6610, GANGWON}, {38.1060, 127.7080, GANGWON},
            {38.0690, 128.1700, GANGWON}, {37.3710, 128.3900, GANGWON},
            {36.3510, 127.3850, CHUNGCHEONG}, {36.4800, 127.2890, CHUNGCHEONG}, {36.6420, 127.4890, CHUNGCHEONG},
            {36.9910, 127.9260, CHUNGCHEONG}, {37.1330, 128.1910, CHUNGCHEONG}, {36.8150, 127.1140, CHUNGCHEONG},
            {36.7900, 127.0020, CHUNGCHEONG}, {36.4470, 127.1190, CHUNGCHEONG}, {36.3330, 126.6130, CHUNGCHEONG},
            {36.7850, 126.4500, CHUNGCHEONG}, {36.8900, 126.6280, CHUNGCHEONG}, {36.1870, 127.0990, CHUNGCHEONG},
            {36.9850, 128.3660, CHUNGCHEONG}, {36.3060, 127.5710, CHUNGCHEONG}, {36.1750, 127.7830, CHUNGCHEONG},
            {36.9400, 127.6900, CHUNGCHEONG}, {36.6010, 126.6610, CHUNGCHEONG}, {36.7460, 126.2980, CHUNGCHEONG},
            {36.1090, 127.4880, CHUNGCHEONG}, {36.0800, 126.6910, CHUNGCHEONG},
            {35.1600, 126.8520, JEOLLA}, {35.8240, 127.1480, JEOLLA}, {34.8120, 126.3920, JEOLLA},
            {34.7600, 127.6620, JEOLLA}, {34.9510, 127.4870, JEOLLA}, {35.9680, 126.7370, JEOLLA},
            {35.9480, 126.9580, JEOLLA}, {35.4160, 127.3900, JEOLLA}, {35.5700, 126.8560, JEOLLA},
            {35.0160, 126.7110, JEOLLA}, {34.5730, 126.5990, JEOLLA}, {34.6110, 127.2850, JEOLLA},
            {36.0070, 127.6610, JEOLLA}, {35.8030, 126.8800, JEOLLA}, {34.3110, 126.7550, JEOLLA},
            {34.9400, 127.6960, JEOLLA}, {35.2020, 127.4630, JEOLLA}, {35.3210, 126.9880, JEOLLA},
            {35.7920, 127.4250, JEOLLA}, {35.7320, 126.7330, JEOLLA},
            {35.1800, 129.0760, GYEONGSANG}, {35.1630, 129.1640, GYEONGSANG}, {35.8710, 128.6010, GYEONGSANG},
            {35.5380, 129.3110, GYEONGSANG}, {36.0190, 129.3430, GYEONGSANG}, {35.8560, 129.2250, GYEONGSANG},
            {35.2280, 128.6810, GYEONGSANG}, {35.2280, 128.8890, GYEONGSANG}, {35.1800, 128.1080, GYEONGSANG},
            {36.5680, 128.7300, GYEONGSANG}, {36.1190, 128.3440, GYEONGSANG}, {36.1400, 128.1140, GYEONGSANG},
            {36.4110, 128.1590, GYEONGSANG}, {36.8060, 128.6240, GYEONGSANG}, {36.9930, 129.4000, GYEONGSANG},
            {36.5870, 128.1870, GYEONGSANG}, {35.6870, 127.9100, GYEONGSANG}, {34.8540, 128.4330, GYEONGSANG},
            {34.8800, 128.6210, GYEONGSANG}, {35.0670, 127.7510, GYEONGSANG}, {35.5040, 128.7460, GYEONGSANG},
            {35.9730, 128.9380, GYEONGSANG}, {36.8930, 128.7330, GYEONGSANG}, {35.5200, 127.7250, GYEONGSANG},
            {35.0040, 128.0640, GYEONGSANG}, {34.8380, 127.8930, GYEONGSANG}, {36.4150, 129.3650, GYEONGSANG},
            {36.3530, 128.6970, GYEONGSANG}, {37.4840, 130.9060, GYEONGSANG},
            {33.4990, 126.5310, JEJU}, {33.2540, 126.5600, JEJU}, {33.4590, 126.9310, JEJU}, {33.4110, 126.2690, JEJU},
    };

    /** 권역 번호 (NAMES 인덱스) */
    public static int of(double lat, double lng) {
        double cos = Math.cos(Math.toRadians(lat));
        double best = Double.MAX_VALUE;
        int region = SEOUL;
        for (double[] a : ANCHORS) {
            double dy = lat - a[0], dx = (lng - a[1]) * cos;
            double d = dx * dx + dy * dy;
            if (d < best) { best = d; region = (int) a[2]; }
        }
        return region;
    }
}
