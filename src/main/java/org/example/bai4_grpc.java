package org.example;

//Nội dung
//Một dịch vụ gRPC TypedJudgeService được triển khai trên server tại <Exam_IP>:2240 để xử lý các bài toán về chuỗi và ký tự có cấu trúc qua Protocol Buffers.
//
//Yêu cầu: Viết chương trình tại máy trạm (gRPC client, plaintext, không TLS) để giao tiếp với TypedJudgeService và thực hiện các công việc sau.
//
//a. Tạo gRPC client plaintext tới cổng 2240 và gọi TypedJudgeService.RequestTyped với mã sinh viên và alias runtime được giao.
//
//b. Server trả về request_id và text batch ở chế độ severity_counts, gồm danh sách dòng log trong entries.
//
//c. Đếm số dòng theo severity đầu dòng, ví dụ INFO, WARN, ERROR.
//
//d. Tìm mã lỗi đầu tiên xuất hiện trong danh sách theo mẫu code=....
//
//e. Gọi TypedJudgeService.SubmitTyped với counts là số dòng theo severity và values chỉ chứa mã lỗi đầu tiên.

import GRPC.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class bai4_grpc {

    public static void main(String[] args) throws Exception {
        // 1. CẤU HÌNH THÔNG SỐ
        String examIp = "36.50.135.242";
        int port = 2240;
        String studentCode = "B22DCCN085";
        String qCode = "dtciCAPT";

        // 2. MỞ KÊNH VÀ XIN ĐỀ BÀI
        ManagedChannel channel = ManagedChannelBuilder.forAddress(examIp, port)
                .usePlaintext()
                .build();

        TypedJudgeServiceGrpc.TypedJudgeServiceBlockingStub stub = TypedJudgeServiceGrpc.newBlockingStub(channel);

        TypedJudgeRequest req = TypedJudgeRequest.newBuilder()
                .setStudentCode(studentCode)
                .setQuestionAlias(qCode)
                .build();

        TypedJudgeResponse res = stub.requestTyped(req);
        String reqId = res.getRequestId();
        System.out.println("=> Request ID: " + reqId);

        // 3. BÓC TÁCH ONEOF VÀ XỬ LÝ LOGIC LOGS
        TextBatchData batchData = res.getTextBatch();

        Map<String, Integer> countsMap = new HashMap<>();
        String firstCode = null;

        // Dùng Regex để tìm chuỗi "code=..." (Bắt tất cả ký tự liền kề sau dấu = cho đến khi gặp khoảng trắng)
        Pattern codePattern = Pattern.compile("code=(\\S+)");

        // Duyệt từng dòng log
        for (String entry : batchData.getEntriesList()) {
            entry = entry.trim();
            if (entry.isEmpty()) continue; // Bỏ qua dòng trống nếu có

            // BƯỚC 3.1: Đếm Severity
            // Cắt chuỗi theo khoảng trắng và lấy phần tử đầu tiên (chính là INFO, ERROR, WARN...)
            String severity = entry.split("\\s+")[0];

            // Tăng biến đếm trong Map. Nếu chưa có thì khởi tạo là 0 rồi cộng 1.
            countsMap.put(severity, countsMap.getOrDefault(severity, 0) + 1);

            // BƯỚC 3.2: Tìm mã lỗi đầu tiên
            // Chỉ tìm kiếm nếu chưa tìm thấy mã lỗi nào (firstCode == null)
            if (firstCode == null) {
                Matcher m = codePattern.matcher(entry);
                if (m.find()) {
                    // group(1) chính là phần giá trị nằm trong cặp ngoặc tròn (\\S+) của Regex
                    firstCode = m.group(1);
                }
            }
        }

        // Tạo mảng values chỉ chứa duy nhất mã lỗi đầu tiên (nếu có)
        List<String> valuesList = new ArrayList<>();
        if (firstCode != null) {
            valuesList.add(firstCode);
        }

        System.out.println("=> Counts Map: " + countsMap);
        System.out.println("=> First Code: " + valuesList);

        // 4. ĐÓNG GÓI VÀ NỘP BÀI LỒNG NHAU (ONEOF)
        TextBatchAnswer answerBlock = TextBatchAnswer.newBuilder()
                .putAllCounts(countsMap)
                .addAllValues(valuesList)
                .build();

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

        // Đóng kênh kết nối
        channel.shutdown();
    }
}