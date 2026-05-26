package org.example;


//Một dịch vụ gRPC TypedJudgeService được triển khai trên server tại <Exam_IP>:2240 để xử lý các bài toán về chuỗi và ký tự có cấu trúc qua Protocol Buffers.
//
//Yêu cầu: Viết chương trình tại máy trạm (gRPC client, plaintext, không TLS) để giao tiếp với TypedJudgeService và thực hiện các công việc sau.
//
//a. Tạo gRPC client plaintext tới cổng 2240 và gọi TypedJudgeService.RequestTyped với mã sinh viên và alias runtime được giao.
//
//b. Server trả về request_id và text batch ở chế độ ticket_tags, gồm danh sách entries.
//
//c. Đếm số entry chứa từng nhãn account, payment, refund, shipping. So khớp không phân biệt hoa thường.
//
//d. Gọi TypedJudgeService.SubmitTyped với counts là map nhãn sang số lần xuất hiện và values là danh sách các nhãn có xuất hiện, theo thứ tự tăng dần theo tên nhãn.
//
//e. Không thêm nhãn có số lần xuất hiện bằng 0.

package org.example;

import GRPC.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class bai1_grpc { //de y o day

    public static void main(String[] args) throws Exception {
        String examIp = "36.50.135.242";
        int port = 2240;
        String studentCode = "B22DCCN085";
        String qCode = "KOmbdIuf";

        // 1. MỞ KÊNH KẾT NỐI
        ManagedChannel channel = ManagedChannelBuilder.forAddress(examIp, port)
                .usePlaintext()
                .build();

        TypedJudgeServiceGrpc.TypedJudgeServiceBlockingStub stub = TypedJudgeServiceGrpc.newBlockingStub(channel);

        // 2. GỌI HÀM REQUEST
        TypedJudgeRequest req = TypedJudgeRequest.newBuilder()
                .setStudentCode(studentCode)
                .setQuestionAlias(qCode)
                .build();

        TypedJudgeResponse res = stub.requestTyped(req);
        String reqId = res.getRequestId();

        System.out.println("=> Request ID: " + reqId);

        // 3. BÓC TÁCH ONEOF VÀ XỬ LÝ LOGIC
        // Lấy hộp TextBatchData từ trong oneof data
        TextBatchData batchData = res.getTextBatch();

        int countAccount = 0;
        int countPayment = 0;
        int countRefund = 0;
        int countShipping = 0;

        // Duyệt qua danh sách các entries và đếm (Không phân biệt hoa thường)
        for (String entry : batchData.getEntriesList()) {
            String lowerEntry = entry.toLowerCase();
            if (lowerEntry.contains("account")) countAccount++;
            if (lowerEntry.contains("payment")) countPayment++;
            if (lowerEntry.contains("refund")) countRefund++;
            if (lowerEntry.contains("shipping")) countShipping++;
        }

        // Tạo Map chứa các nhãn (Chỉ thêm những nhãn xuất hiện > 0 lần)
        Map<String, Integer> countsMap = new HashMap<>();
        if (countAccount > 0) countsMap.put("account", countAccount);
        if (countPayment > 0) countsMap.put("payment", countPayment);
        if (countRefund > 0) countsMap.put("refund", countRefund);
        if (countShipping > 0) countsMap.put("shipping", countShipping);

        // Lấy danh sách các nhãn đã xuất hiện và sắp xếp tăng dần theo Alphabet A-Z
        List<String> valuesList = new ArrayList<>(countsMap.keySet());
        Collections.sort(valuesList);

        // 4. ĐÓNG GÓI VÀ NỘP BÀI LỒNG NHAU (ONEOF)
        // Tạo hộp TextBatchAnswer
        TextBatchAnswer answerBlock = TextBatchAnswer.newBuilder()
                .putAllCounts(countsMap)      // Đẩy nguyên cái Map vào protobuf
                .addAllValues(valuesList)     // Đẩy nguyên cái List vào protobuf
                .build();

        // Nhét hộp TextBatchAnswer vào SubmitRequest
        TypedSubmitRequest submitReq = TypedSubmitRequest.newBuilder()
                .setStudentCode(studentCode)
                .setQuestionAlias(qCode)
                .setRequestId(reqId)
                .setTextBatchAnswer(answerBlock)
                .build();

        TypedSubmitResponse submitRes = stub.submitTyped(submitReq);
        System.out.println("\n[KẾT QUẢ NỘP BÀI]");
        System.out.println("Status : " + submitRes.getStatus());
        System.out.println("Message: " + submitRes.getMessage());

        // Đóng kênh kết nối (Vì không dùng finally nên đặt ngay cuối main)
        channel.shutdown();
    }
}