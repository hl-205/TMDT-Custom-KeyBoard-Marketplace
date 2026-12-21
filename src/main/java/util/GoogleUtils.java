package util;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import model.GoogleAccount;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class GoogleUtils {
    public static final String CLIENT_ID = "1064391969364-2pqn2ve13sl2ok9f5o632ikckq2ns4b1.apps.googleusercontent.com";
    public static final String CLIENT_SECRET = AppConfig.get("GOOGLE_CLIENT_SECRET");
    // Phải khớp 100% với Authorized redirect URIs trên Google Cloud Console
    public static final String REDIRECT_URI = "http://localhost:8080/KeebHub/login-google";

    private static final String LINK_GET_TOKEN = "https://oauth2.googleapis.com/token";
    private static final String LINK_GET_USER_INFO = "https://www.googleapis.com/oauth2/v2/userinfo";

    public static String getLoginUrl() {
        return getLoginUrl(null);
    }

    public static String getLoginUrl(String redirect) {
        String encodedRedirect = URLEncoder.encode(REDIRECT_URI, StandardCharsets.UTF_8);
        String url = "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + CLIENT_ID
                + "&redirect_uri=" + encodedRedirect
                + "&response_type=code"
                + "&scope=" + URLEncoder.encode("email profile", StandardCharsets.UTF_8)
                + "&prompt=select_account";

        if (redirect != null && !redirect.isBlank()) {
            url += "&state=" + URLEncoder.encode(redirect.trim(), StandardCharsets.UTF_8);
        }
        return url;
    }

    public static String getToken(String code) throws Exception {
        String body = "code=" + URLEncoder.encode(code, StandardCharsets.UTF_8)
                + "&client_id=" + URLEncoder.encode(CLIENT_ID, StandardCharsets.UTF_8)
                + "&client_secret=" + URLEncoder.encode(CLIENT_SECRET, StandardCharsets.UTF_8)
                + "&redirect_uri=" + URLEncoder.encode(REDIRECT_URI, StandardCharsets.UTF_8)
                + "&grant_type=authorization_code";

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(LINK_GET_TOKEN))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        JsonObject jsonObject = new Gson().fromJson(response.body(), JsonObject.class);

        if (jsonObject == null || !jsonObject.has("access_token")) {
            throw new RuntimeException("Không lấy được access_token từ Google: " + response.body());
        }
        return jsonObject.get("access_token").getAsString();
    }

    public static GoogleAccount getUserInfo(String accessToken) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(LINK_GET_USER_INFO))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new Gson().fromJson(response.body(), GoogleAccount.class);
    }
}