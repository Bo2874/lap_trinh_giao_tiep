package org.example;


//Nội dung
//Một dịch vụ gRPC JudgeService được triển khai trên server tại <Exam_IP>:2240 để xử lý các bài toán với đối tượng qua Protocol Buffers.
//
//Yêu cầu: Viết chương trình tại máy trạm (gRPC client, plaintext, không TLS) để giao tiếp với JudgeService và thực hiện các công việc sau.
//
//a. Tạo gRPC client plaintext tới cổng 2240 và gọi JudgeService.Request với mã sinh viên và alias runtime được giao.
//
//b. Server trả về request_id và data là chuỗi JSON sản phẩm gồm name, price, taxRate, discount.
//
//        c. Tính finalPrice = price * (1 + taxRate / 100) - discount. Trong bài này discount là số tiền giảm trực tiếp, không phải phần trăm.
//
//d. Gọi JudgeService.Submit với answer là finalPrice dạng chuỗi, làm tròn 2 chữ số thập phân.
//
//e. Sai số chấp nhận tối đa 0.01.

import GRPC.*;
import io.grpc.*;
import org.json.*;

public class bai5_grpc {
    public static void main(String[] args) {
        ManagedChannel channel = ManagedChannelBuilder.forAddress("36.50.135.242", 2240)
                .usePlaintext()
                .build();

        JudgeServiceGrpc.JudgeServiceBlockingStub stub = JudgeServiceGrpc.newBlockingStub(channel);
        JudgeRequest req = JudgeRequest.newBuilder()
                .setStudentCode("B22DCCN085")
                .setQuestionAlias("q2tlEWxN")
                .build();
        JudgeResponse res = stub.request(req);
        String reqId = res.getRequestId();
        String data = res.getData();
        JSONObject a = new JSONObject(data);
        double finalPrice = a.getDouble("price") * (1 + a.getDouble("taxRate")/100.0) - a.getDouble("discount");
        finalPrice = Math.round(finalPrice*100.0)/100.0;
        SubmitRequest submitReq = SubmitRequest.newBuilder()
                .setStudentCode("B22DCCN085")
                .setQuestionAlias("q2tlEWxN")
                .setRequestId(reqId)
                .setAnswer(String.valueOf(finalPrice))
                .build();
        SubmitResponse submitRes = stub.submit(submitReq);
        System.out.println(submitRes.getStatus());
        System.out.println(submitRes.getMessage());
    }
}