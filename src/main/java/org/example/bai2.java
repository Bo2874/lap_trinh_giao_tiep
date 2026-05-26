package org.example;

import java.net.*;
import java.net.http.*;
import java.util.ArrayList;
import java.util.List;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.json.*;

public class bai2 {

    // Hàm phụ trợ tính chữ ký HMAC-SHA256 sang Hex (Ném lỗi trực tiếp, không try-catch)
    public static String calculateHmacSHA256(String data, String key) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKeySpec = new SecretKeySpec(key.getBytes("UTF-8"), "HmacSHA256");
        mac.init(secretKeySpec);
        byte[] hmacBytes = mac.doFinal(data.getBytes("UTF-8"));

        StringBuilder hexString = new StringBuilder();
        for (byte b : hmacBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        String BASE = "http://36.50.135.242:2230/api/rest/header";

        // 1. GỌI GET LẤY ĐỀ
        String urlGet = BASE + "?studentCode=B22DCCN085&qCode=bQKnndDw";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(urlGet))
                .GET()
                .build();
        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
        System.out.println("=> DATA GET: " + res.body());

        // 2. BÓC TÁCH DỮ LIỆU JSON
        JSONObject a = new JSONObject(res.body());
        String reqId = a.getString("requestId");

        // Trích xuất các trường trong object "data"
        JSONObject dataObj = a.getJSONObject("data");
        String nonce = String.valueOf(dataObj.get("nonce"));
        String signingKey = dataObj.getString("signingKey");

        // Đọc mảng events
        JSONArray eventsArr = dataObj.getJSONArray("events");
        List<String> eventList = new ArrayList<>();
        for (int i = 0; i < eventsArr.length(); i++) {
            eventList.add(eventsArr.getString(i));
        }

        // 3. TÍNH CHỮ KÝ BẢO MẬT
        // Nối mảng events bằng dấu |
        String eventsStr = String.join("|", eventList);

        // Tạo payload theo cú pháp: nonce:event1|event2...:STUDENTCODE_UPPER
        String payloadStr = nonce + ":" + eventsStr + ":B22DCCN085";

        // Băm chữ ký
        String signatureHex = calculateHmacSHA256(payloadStr, signingKey);
        System.out.println("=> Payload tính toán: " + payloadStr);
        System.out.println("=> Chữ ký (Header X-Signature): " + signatureHex);

        // 4. ĐÓNG GÓI JSON NỘP BÀI (Không cho chữ ký vào Body)
        JSONObject payload = new JSONObject();
        payload.put("studentCode", "B22DCCN085");
        payload.put("qCode", "bQKnndDw");
        payload.put("requestId", reqId);

        // 5. GỌI POST NỘP BÀI KÈM HEADER TÙY CHỈNH
        String urlPost = BASE + "/submit";
        HttpRequest postReq = HttpRequest.newBuilder()
                .uri(URI.create(urlPost))
                .header("Content-Type", "application/json")
                .header("X-Signature", signatureHex) // Nhét chữ ký vào Header ở đây
                .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build();

        HttpResponse<String> resPost = client.send(postReq, HttpResponse.BodyHandlers.ofString());
        System.out.println("\n=> KẾT QUẢ NỘP BÀI:");
        System.out.println("HTTP Status: " + resPost.statusCode());
        System.out.println("Message: " + resPost.body());
    }
}