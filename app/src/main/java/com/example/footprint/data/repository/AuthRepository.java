package com.example.footprint.data.repository;

import com.example.footprint.BuildConfig;
import com.example.footprint.api.AuthApi;
import com.example.footprint.data.model.AuthTokens;
import com.example.footprint.security.TokenManager;
import java.util.HashMap;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class AuthRepository {
    private static final Map<String, String> mockAccounts = new HashMap<>();
    private static String mockEmail;
    public static String changeMockPassword(String current, String next) {
        if (mockEmail == null || !current.equals(mockAccounts.get(mockEmail))) return "현재 비밀번호가 일치하지 않습니다.";
        mockAccounts.put(mockEmail, next); return null;
    }
    public static void deleteMockAccount() { mockAccounts.remove(mockEmail); ProfileRepository.delete(mockEmail); MockRelations.delete(mockEmail); mockEmail = null; }
    static { mockAccounts.put("demo@example.com", "footprint-demo-2026"); }
    public interface Result { void complete(String error); }
    private final TokenManager store;
    private final AuthApi api = new Retrofit.Builder().baseUrl(BuildConfig.API_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create()).build().create(AuthApi.class);
    public AuthRepository(TokenManager store) { this.store = store; }
    public Call<?> login(String email, String password, Result result) {
        if (ProfileRepository.mock()) {
            if (!password.equals(mockAccounts.get(email))) result.complete("이메일 또는 비밀번호를 확인해 주세요.");
            else { mockEmail = email; ProfileRepository.select(email); MockRelations.select(email); com.example.footprint.security.Session.mockLogin(); result.complete(null); }
            return null;
        }
        Map<String, String> body = new HashMap<>();
        body.put("email", email); body.put("password", password);
        Call<AuthTokens> call = api.login(body);
        call.enqueue(new Callback<AuthTokens>() {
            @Override public void onResponse(Call<AuthTokens> c, Response<AuthTokens> response) {
                if (!response.isSuccessful()) { result.complete(error(response)); return; }
                if (response.body() == null || !response.body().isValid()) { result.complete("인증 응답 형식을 확인해 주세요."); return; }
                try { store.save(response.body()); result.complete(null); }
                catch (IllegalStateException e) { result.complete("인증 정보를 안전하게 저장하지 못했습니다."); }
            }
            @Override public void onFailure(Call<AuthTokens> c, Throwable t) { if (!c.isCanceled()) result.complete("네트워크 연결을 확인해 주세요."); }
        });
        return call;
    }
    public Call<?> signup(String email, String password, String nickname, java.util.List<com.example.footprint.data.model.Policy.Consent> consents, Result result) {
        if (ProfileRepository.mock()) {
            if (mockAccounts.containsKey(email)) result.complete("이미 가입된 이메일입니다.");
            else { mockAccounts.put(email, password); ProfileRepository.register(email,nickname); result.complete(null); }
            return null;
        }
        Map<String, Object> body = new HashMap<>();
        body.put("email", email); body.put("password", password); body.put("nickname", nickname);
        body.put("consents", consents);
        Call<Void> call = api.signup(body);
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> c, Response<Void> r) {
                result.complete(r.isSuccessful() ? null : error(r));
            }
            @Override public void onFailure(Call<Void> c, Throwable t) { if (!c.isCanceled()) result.complete("네트워크 연결을 확인해 주세요."); }
        });
        return call;
    }
    private static String error(Response<?> response) {
        String fallback = error(response.code());
        if (response.errorBody() == null) return fallback;
        try (okhttp3.ResponseBody body = response.errorBody()) {
            com.google.gson.JsonObject json = new com.google.gson.Gson().fromJson(body.string(), com.google.gson.JsonObject.class);
            String code = json.has("code") && json.get("code").isJsonPrimitive() ? json.get("code").getAsString() : "";
            String message = json.has("message") && json.get("message").isJsonPrimitive() ? json.get("message").getAsString() : fallback;
            if ("EMAIL_ALREADY_EXISTS".equals(code)) message = "이미 가입된 이메일입니다.";
            return message + (code.isEmpty() ? "" : "\n오류 코드: " + code);
        } catch (Exception ignored) { return fallback; }
    }
    private static String error(int status) {
        switch (status) {
            case 400: return "입력값을 확인해 주세요.";
            case 401: return "이메일 또는 비밀번호를 확인해 주세요.";
            case 403: return "접근 권한이 없습니다.";
            case 409: return "이미 가입된 이메일 또는 닉네임입니다.";
            default: return "요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.";
        }
    }
}
