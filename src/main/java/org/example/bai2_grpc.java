package org.example;


//Một dịch vụ gRPC TypedJudgeService được triển khai trên server tại <Exam_IP>:2240 để xử lý các bài toán với dữ liệu có cấu trúc qua Protocol Buffers.
//
//Yêu cầu: Viết chương trình tại máy trạm (gRPC client, plaintext, không TLS) để giao tiếp với TypedJudgeService và thực hiện các công việc sau.
//
//a. Tạo gRPC client plaintext tới cổng 2240 và gọi TypedJudgeService.RequestTyped với mã sinh viên và alias runtime được giao.
//
//b. Server trả về request_id và batch giao dịch, mỗi giao dịch có transaction_id, amount, currency, country, chargeback_count, new_device.
//
//c. Một giao dịch cần review nếu amount >= 5000, hoặc chargeback_count >= 2, hoặc new_device=true và country khác VN.
//
//d. Gọi TypedJudgeService.SubmitTyped với answer gồm danh sách high_risk_transaction_ids theo thứ tự ban đầu, review_count -- số lượng giao dịch cần review (bằng độ dài high_risk_transaction_ids, và total_high_risk_amount làm tròn 2 chữ số thập phân.
//
//e. Không sắp xếp lại danh sách giao dịch rủi ro cao.

import GRPC.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class bai2_grpc { //de y o day

    public static void main(String[] args) throws Exception {
        String examIp = "36.50.135.242";
        int port = 2240;
        String studentCode = "B22DCCN085";
        String qCode = "yPGj9Reu";

        // 1. MỞ KÊNH KẾT NỐI
        ManagedChannel channel = ManagedChannelBuilder.forAddress(examIp, port)
                .usePlaintext()
                .build();

        TypedJudgeServiceGrpc.TypedJudgeServiceBlockingStub stub = TypedJudgeServiceGrpc.newBlockingStub(channel);

        // 2. GỌI HÀM REQUEST ĐỂ LẤY ĐỀ
        TypedJudgeRequest req = TypedJudgeRequest.newBuilder()
                .setStudentCode(studentCode)
                .setQuestionAlias(qCode)
                .build();

        TypedJudgeResponse res = stub.requestTyped(req);
        String reqId = res.getRequestId();

        System.out.println("=> Request ID: " + reqId);

        // 3. BÓC TÁCH ONEOF VÀ XỬ LÝ LOGIC
        // Lấy hộp TransactionRiskBatchData từ trong oneof data
        TransactionRiskBatchData batchData = res.getTransactionRiskBatch();

        List<String> highRiskIds = new ArrayList<>();
        double totalHighRiskAmount = 0.0;

        // Duyệt qua danh sách các giao dịch
        for (TransactionRecord tx : batchData.getTransactionsList()) {
            double amount = tx.getAmount();
            int chargebackCount = tx.getChargebackCount();
            boolean newDevice = tx.getNewDevice();
            String country = tx.getCountry();

            // Điều kiện rủi ro:
            // - amount >= 5000
            // - hoặc chargeback_count >= 2
            // - hoặc new_device = true VÀ country khác VN (dùng equalsIgnoreCase cho an toàn)
            if (amount >= 5000 || chargebackCount >= 2 || (newDevice && !country.equalsIgnoreCase("VN"))) {
                highRiskIds.add(tx.getTransactionId()); // Lưu giữ nguyên thứ tự ban đầu
                totalHighRiskAmount += amount;
            }
        }

        // review_count chính là độ dài của danh sách giao dịch rủi ro
        int reviewCount = highRiskIds.size();

        // Làm tròn tổng tiền rủi ro 2 chữ số thập phân
        String formattedAmountStr = String.format(Locale.US, "%.2f", totalHighRiskAmount);
        double finalAmount = Double.parseDouble(formattedAmountStr);

        System.out.println("=> Số giao dịch rủi ro: " + reviewCount);
        System.out.println("=> Tổng tiền rủi ro: " + formattedAmountStr);

        // 4. ĐÓNG GÓI VÀ NỘP BÀI LỒNG NHAU (ONEOF)
        // Tạo hộp TransactionRiskAnswer
        TransactionRiskAnswer answerBlock = TransactionRiskAnswer.newBuilder()
                .addAllHighRiskTransactionIds(highRiskIds)  // Nạp nguyên mảng ID vào
                .setReviewCount(reviewCount)
                .setTotalHighRiskAmount(finalAmount)        // Ép số double đã làm tròn
                .build();

        // Nhét hộp Answer vào SubmitRequest
        TypedSubmitRequest submitReq = TypedSubmitRequest.newBuilder()
                .setStudentCode(studentCode)
                .setQuestionAlias(qCode)
                .setRequestId(reqId)
                .setTransactionRiskAnswer(answerBlock)
                .build();

        TypedSubmitResponse submitRes = stub.submitTyped(submitReq);
        System.out.println("\n[KẾT QUẢ NỘP BÀI]");
        System.out.println("Status : " + submitRes.getStatus());
        System.out.println("Message: " + submitRes.getMessage());

        // Đóng kênh kết nối (không có try-catch nên gọi ngay cuối main)
        channel.shutdown();
    }
}