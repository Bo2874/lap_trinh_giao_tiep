package org.example;

import java.net.*;
import java.net.http.*;
import org.json.*;

public class bai3 {
    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        String BASE = "http://36.50.135.242:2230/api/rest/path";
        String urlGet = BASE + "?studentCode=B22DCCN085&qCode=AK7QvI3T";
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(urlGet))
                .GET()
                .build();
        HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());
        System.out.println(res.body());
        JSONObject a = new JSONObject(res.body());
        String reqId = a.getString("requestId");
        JSONArray b = a.getJSONArray("data");
        String customerId = "";
        int page = 0;
        int overdueAmount = 0;
        for(int i = 0; i < b.length(); i++){
            if(b.getJSONObject(i).getString("status").equals("OVERDUE")){
                if(b.getJSONObject(i).getInt("overdueAmount") > overdueAmount){
                    overdueAmount = b.getJSONObject(i).getInt("overdueAmount");
                    customerId = b.getJSONObject(i).getString("customerId")  ;
                    page = b.getJSONObject(i).getInt("page");
                }
            }
        }

        String urlGet1 = BASE + "/" + customerId + "?studentCode=B22DCCN085&qCode=AK7QvI3T&requestId=" + reqId +"&status=OVERDUE&page=" + page;
        HttpRequest req1 = HttpRequest.newBuilder()
                .uri(URI.create(urlGet1))
                .GET()
                .build();
        HttpResponse res1 = client.send(req1, HttpResponse.BodyHandlers.ofString());
        System.out.println(res1.statusCode());

    }
}
