package org.example;

import java.net.*;
import java.net.http.*;
import org.json.*;

public class Main {
    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        String BASE = "http://36.50.135.242:2230/api/rest/method";
        String urlGet = BASE + "?studentCode=B22DCCN085&qCode=dD5DrYx2";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(urlGet))
                .GET()
                .build();
        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
        System.out.println(res.body());
        JSONObject json = new JSONObject(res.body());
        String reqId = json.getString("requestId");
        JSONObject a = json.getJSONObject("data");
        String etag = a.getString("etag");
        String urlPatch = BASE + "/" + reqId;

        JSONObject payload = new JSONObject()
                .put("studentCode", "B22DCCN085")
                .put("qCode", "dD5DrYx2")
                .put("answer", new JSONObject().put("status", "RESOLVED"));

        HttpRequest reqPatch = HttpRequest.newBuilder()
                .uri(URI.create(urlPatch))
                .header("Content-Ttype", "application/json")
                .header("If-Match", etag)
                .method("PATCH" , HttpRequest.BodyPublishers.ofString(payload.toString()))
                .build();

        HttpResponse resPatch = client.send(reqPatch, HttpResponse.BodyHandlers.ofString());
        System.out.println(resPatch.statusCode());
        System.out.println(resPatch.body());

    }
}