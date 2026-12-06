package com.example.footprint.api;

import com.example.footprint.data.model.ApiResponse;
import com.example.footprint.data.model.Challenge;
import com.example.footprint.data.model.ChallengeListResponse;
import com.example.footprint.data.model.CreateChallengeRequest;
import com.example.footprint.data.model.ChallengeDetail;
import com.example.footprint.data.model.StepGuestbookCandidates;
import com.example.footprint.data.model.StepVerifyResult;
import com.example.footprint.data.model.CreateChallengeResponse;
import com.example.footprint.data.model.BadgeListResponse;
import com.example.footprint.data.model.DuoStatus;
import com.example.footprint.data.model.DuoInviteListResponse;
import com.example.footprint.data.model.DuoCelebration;
import com.example.footprint.data.model.Guestbook;
import com.example.footprint.data.model.GuestbookDetail;
import com.example.footprint.data.model.NearbyGuestbookResponse;
import com.example.footprint.data.model.UserSummary;
import com.example.footprint.data.model.PageResponse;

import java.util.List;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface ApiService {
    @DELETE("api/guestbooks/{guestbookId}")
    Call<Void> deleteGuestbook(@Path("guestbookId") long guestbookId);

    @PUT("api/guestbooks/{guestbookId}")
    Call<GuestbookDetail> updateGuestbook(
            @Path("guestbookId") long guestbookId,
            @Body Map<String, Object> body);

    @GET("api/guestbooks/{guestbookId}")
    Call<GuestbookDetail> getGuestbookDetail(
            @Path("guestbookId") long guestbookId,
            @Query("lat") Double lat,
            @Query("lng") Double lng);

    @GET("api/maps/guestbooks/nearby")
    Call<ApiResponse<NearbyGuestbookResponse>> getNearbyGuestbooks(
            @Query("latitude") double latitude,
            @Query("longitude") double longitude,
            @Query("zoomLevel") int zoomLevel,
            @Query("pick") String pick,       // 묶음 대표 기준: recommended | popular | latest
            @Query("period") String period,   // null | 7d | 30d
            @Query("letters") Boolean letters); // true = 편지만 (null 이면 안 보냄)

    @POST("api/maps/guestbooks/{guestbookId}/check-distance")
    Call<Void> checkDistance(@Path("guestbookId") String guestbookId,
                        @Body Map<String, Double> location);

    @GET("api/maps/guestbooks/bound")
    Call<List<Guestbook>> getGuestbooksInBounds(
            @Query("scope") String scope,
            @Query("targetUserId") Long targetUserId,
            @Query("zoom") double zoom,
            @Query("southLat") double southLat,
            @Query("westLng") double westLng,
            @Query("northLat") double northLat,
            @Query("eastLng") double eastLng,
            @Query("period") String period,
            @Query("ageGroup") String ageGroup,
            @Query("pick") String pick,       // 묶음 대표 기준: recommended | popular | latest
            @Query("letters") Boolean letters); // true = 편지만 (null 이면 안 보냄)

    /** 게시판: 클러스터에 묶인 방명록 목록. ids = clusterIds 콤마 구분 */
    @GET("api/maps/guestbooks/cluster")
    Call<List<Guestbook>> getClusterGuestbooks(
            @Query("ids") String ids,
            @Query("latitude") Double latitude,
            @Query("longitude") Double longitude,
            @Query("sort") String sort);

    // ---------- 💌 그 자리에서 열리는 편지 ----------
    @GET("api/letters/inbox")
    Call<List<com.example.footprint.data.model.LetterSummary>> getLetterInbox(
            @Query("lat") Double lat, @Query("lng") Double lng);

    @GET("api/letters/sent")
    Call<List<com.example.footprint.data.model.LetterSummary>> getLetterSent();

    @GET("api/letters/unread-count")
    Call<com.example.footprint.data.model.LetterSummary.UnreadCount> getLetterUnreadCount();

    /** 👣 게시판 상단 발자국 수. ids = clusterIds 콤마 구분 */
    @GET("api/maps/guestbooks/cluster/footprints")
    Call<com.example.footprint.data.model.Footprints> getClusterFootprints(@Query("ids") String ids);

    @GET("api/maps/search")
    Call<ApiResponse<List>> searchPlaces(
            @Query("keyword") String keyword);

    @GET("api/guestbooks/{guestbookId}")
    Call<Guestbook> getGuestbook(@Path("guestbookId") String guestbookId);

    @POST("api/guestbooks")
    Call<Guestbook> createGuestbook(@Body Map<String, Object> body);


    @GET("api/places/reverse")
    Call<Map<String, String>> reverseGeocode(@Query("lat") double lat, @Query("lng") double lng);

    @Multipart
    @POST("api/guestbook-photos")
    Call<Map<String, String>> uploadPhoto(@Part MultipartBody.Part file,
                      @Part("purpose") RequestBody purpose);

    @Multipart
    @POST("api/guestbook-photos")
    Call<Map<String, String>> uploadChallengePhoto(
            @Part MultipartBody.Part file
    );

    @POST("api/guestbooks/{guestbookId}/likes")
    Call<Void> like(@Path("guestbookId") String guestbookId);

    @DELETE("api/guestbooks/{guestbookId}/likes")
    Call<Void> unlike(@Path("guestbookId") String guestbookId);

    @POST("api/guestbooks/{guestbookId}/views")
    Call<Void> saveView(@Path("guestbookId") String guestbookId);

    @POST("api/guestbooks/{guestbookId}/reports")
    Call<Void> report(@Path("guestbookId") String guestbookId, @Body Map<String, String> body);

    @GET("api/users/search")
    Call<com.example.footprint.data.model.UserPage> searchUsers(@Query("q") String query,
            @Query("type") String type, @Query("page") int page, @Query("size") int size);

    @POST("api/follows/{userId}")
    Call<Void> requestFollow(@Path("userId") String userId);

    @POST("api/follow-requests/{followId}/accept")
    Call<Void> acceptFollow(@Path("followId") String followId);

    @POST("api/follow-requests/{followId}/reject")
    Call<Void> rejectFollow(@Path("followId") String followId);

    @GET("api/challenges")
    Call<ChallengeListResponse> getChallenges();

    // 필터링된 챌린지 목록 조회
    @GET("api/challenges")
    Call<ChallengeListResponse> getChallenges(
            @Query("category") String category,
            @Query("region") String region,
            @Query("questType") String questType,
            @Query("isCompleted") Boolean isCompleted,
            @Query("keyword") String keyword
    );

    @POST("api/challenges/{challengeId}/verify-location")
    Call<Map<String, Object>> verifyChallengeLocation(
            @Path("challengeId") String challengeId,
            @Body Map<String, Double> location
    );

    @POST("api/challenges/{challengeId}/submissions")
    Call<Void> submitChallenge(@Path("challengeId") String challengeId,
                               @Body Map<String, Object> body);

    // 챌린지 생성
    @POST("api/challenges")
    Call<CreateChallengeResponse> createChallenge(
            @Body CreateChallengeRequest request
    );

    // 챌린지 삭제 (만든 사람만)
    @DELETE("api/challenges/{challengeId}")
    Call<Void> deleteChallenge(@Path("challengeId") long challengeId);

    // 챌린지 상세 (차수 및 내 인증 현황)
    @GET("api/challenges/{challengeId}")
    Call<ChallengeDetail> getChallengeDetail(
            @Path("challengeId") long challengeId
    );

    // 차수 인증에 사용할 수 있는 내 방명록
    @GET("api/challenges/{challengeId}/steps/{stepId}/guestbooks")
    Call<StepGuestbookCandidates> getStepGuestbooks(
            @Path("challengeId") long challengeId,
            @Path("stepId") long stepId
    );

    // 방명록으로 차수 인증
    @POST("api/challenges/{challengeId}/steps/{stepId}/verify")
    Call<StepVerifyResult> verifyChallengeStep(
            @Path("challengeId") long challengeId,
            @Path("stepId") long stepId,
            @Body Map<String, Long> body
    );


    // 현재 사용자가 획득한 배지 목록 조회
    @GET("api/badges/my")
    Call<BadgeListResponse> getMyBadges();

    // 특정 사용자(친구)가 획득한 배지 목록 조회
    @GET("api/badges/user/{userId}")
    Call<BadgeListResponse> getUserBadges(@Path("userId") long userId);

    // 챌린지 상세 화면용 듀오 진행 상태
    @GET("api/challenges/{challengeId}/duo/status")
    Call<DuoStatus> getDuoStatus(@Path("challengeId") long challengeId);

    // 맞팔로우한 친구에게 듀오 초대 보내기
    @POST("api/challenges/{challengeId}/duo/invite")
    Call<Void> inviteDuo(@Path("challengeId") long challengeId,
                         @Body Map<String, Long> body);

    // 내가 받은 듀오 초대 목록
    @GET("api/challenges/duo/invites")
    Call<DuoInviteListResponse> getDuoInvites();

    // 초대 수락
    @POST("api/challenges/duo/invites/{inviteId}/accept")
    Call<Void> acceptDuoInvite(@Path("inviteId") long inviteId);

    // 초대 거절
    @POST("api/challenges/duo/invites/{inviteId}/decline")
    Call<Void> declineDuoInvite(@Path("inviteId") long inviteId);

    // 내가 보낸 초대 취소
    @DELETE("api/challenges/duo/invites/{inviteId}")
    Call<Void> cancelDuoInvite(@Path("inviteId") long inviteId);

    @GET("api/challenges/duo/celebrations")
    Call<DuoCelebration> getDuoCelebration();

    @POST("api/challenges/duo/celebrations/{inviteId}/ack")
    Call<Void> ackDuoCelebration(@Path("inviteId") long inviteId);

    // 내가 획득한 배지 삭제
    @DELETE("api/badges/my/{questId}")
    Call<Void> deleteMyBadge(@Path("questId") long questId);

    @GET("api/guestbooks/me")
    Call<PageResponse<Guestbook>> getMyGuestbooks(
            @Query("period") String period,
            @Query("sort") String sort,
            @Query("page") int page,
            @Query("size") int size
    );

    @GET("api/guestbooks/users/{userId}")
    Call<PageResponse<Guestbook>> getUserGuestbooks(
            @Path("userId") long userId,
            @Query("period") String period,
            @Query("sort") String sort,
            @Query("page") int page,
            @Query("size") int size
    );

    @GET("api/users/me")
    Call<UserSummary> getMyProfile();
    @GET("api/users/{userId}/followers")
    Call<PageResponse<UserSummary>> getUserFollowers(@Path("userId") long userId, @Query("size") int size);
    @GET("api/users/{userId}/following")
    Call<PageResponse<UserSummary>> getUserFollowing(@Path("userId") long userId);

    @GET("api/users/{userId}/following")
    Call<PageResponse<UserSummary>> getUserFollowing(@Path("userId") long userId,
                                                     @Query("page") int page, @Query("size") int size);
}
