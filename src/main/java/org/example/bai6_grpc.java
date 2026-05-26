package org.example;

//Nội dung
//Một dịch vụ gRPC TypedJudgeService được triển khai trên server tại <Exam_IP>:2240 để xử lý các bài toán với đối tượng có cấu trúc qua Protocol Buffers.
//
//Yêu cầu: Viết chương trình tại máy trạm (gRPC client, plaintext, không TLS) để giao tiếp với TypedJudgeService và thực hiện các công việc sau.
//
//a. Tạo gRPC client plaintext tới cổng 2240 và gọi TypedJudgeService.RequestTyped với mã sinh viên và alias runtime được giao.
//
//b. Server trả về request_id và dữ liệu báo giá vận chuyển gồm order_id, weight_kg, max_eta_days, quotes.
//
//c. Chỉ xét quote có eta_days <= max_eta_days. Tính total_fee = base_fee + weight_kg * per_kg_fee, làm tròn 2 chữ số thập phân.
//
//d. Chọn quote có total_fee nhỏ nhất; nếu bằng nhau, chọn quote có reliability cao hơn.
//
//e. Gọi TypedJudgeService.SubmitTyped với carrier, total_fee, eta_days.


import GRPC.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.util.Locale;

public class bai6_grpc {

    public static void main(String[] args) throws Exception {
        String examIp = "36.50.135.242";
        int port = 2240;
        String studentCode = "B22DCCN085";
        String qCode = "O7HrY1et";

        // 1. MỞ KÊNH KẾT NỐI
        ManagedChannel channel = ManagedChannelBuilder.forAddress(examIp, port)
                .usePlaintext()
                .build();

        TypedJudgeServiceGrpc.TypedJudgeServiceBlockingStub stub = TypedJudgeServiceGrpc.newBlockingStub(channel);

        // 2. GỌI HÀM REQUEST LẤY ĐỀ
        TypedJudgeRequest req = TypedJudgeRequest.newBuilder()
                .setStudentCode(studentCode)
                .setQuestionAlias(qCode)
                .build();

        TypedJudgeResponse res = stub.requestTyped(req);
        String reqId = res.getRequestId();
        System.out.println("=> Request ID: " + reqId);

        // 3. BÓC TÁCH ONEOF VÀ TÌM QUOTE TỐT NHẤT
        ShippingQuoteData data = res.getShippingQuote();
        double weightKg = data.getWeightKg();
        int maxEtaDays = data.getMaxEtaDays();

        // Khởi tạo các biến lưu trữ Quote tốt nhất
        String bestCarrier = "";
        double bestFee = Double.MAX_VALUE; // Đặt giá trị mặc định là lớn nhất để tìm Min
        int bestEta = 0;
        double bestReliability = -1.0;

        for (CarrierQuote quote : data.getQuotesList()) {
            int currentEta = quote.getEtaDays();

            // Chỉ xét các đơn vị vận chuyển giao hàng kịp hoặc trước hạn max_eta_days
            if (currentEta <= maxEtaDays) {
                // Tính tổng phí
                double rawFee = quote.getBaseFee() + (weightKg * quote.getPerKgFee());

                // BẮT BUỘC làm tròn 2 chữ số thập phân trước khi so sánh
                double currentFee = Double.parseDouble(String.format(Locale.US, "%.2f", rawFee));
                double currentReliability = quote.getReliability();

                // Logic chọn Quote tốt nhất:
                // Trạng thái 1: Nếu phí rẻ hơn hẳn -> Cập nhật luôn
                if (currentFee < bestFee) {
                    bestFee = currentFee;
                    bestCarrier = quote.getCarrier();
                    bestEta = currentEta;
                    bestReliability = currentReliability;
                }
                // Trạng thái 2: Nếu phí bằng nhau -> Thằng nào độ tin cậy (reliability) cao hơn thì lấy
                else if (currentFee == bestFee) {
                    if (currentReliability > bestReliability) {
                        bestFee = currentFee;
                        bestCarrier = quote.getCarrier();
                        bestEta = currentEta;
                        bestReliability = currentReliability;
                    }
                }
            }
        }

        System.out.println("=> Best Carrier: " + bestCarrier);
        System.out.println("=> Total Fee: " + bestFee);
        System.out.println("=> ETA Days: " + bestEta);

        // 4. ĐÓNG GÓI VÀ NỘP BÀI LỒNG NHAU (ONEOF)
        ShippingQuoteAnswer answerBlock = ShippingQuoteAnswer.newBuilder()
                .setCarrier(bestCarrier)
                .setTotalFee(bestFee)
                .setEtaDays(bestEta)
                .build();

        TypedSubmitRequest submitReq = TypedSubmitRequest.newBuilder()
                .setStudentCode(studentCode)
                .setQuestionAlias(qCode)
                .setRequestId(reqId)
                .setShippingQuoteAnswer(answerBlock)
                .build();

        TypedSubmitResponse submitRes = stub.submitTyped(submitReq);
        System.out.println("\n[KẾT QUẢ NỘP BÀI]");
        System.out.println("Status : " + submitRes.getStatus());
        System.out.println("Message: " + submitRes.getMessage());

        // Đóng kênh kết nối
        channel.shutdown();
    }
}