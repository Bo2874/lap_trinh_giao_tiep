package org.example;


//Nội dung
//Một dịch vụ gRPC TypedJudgeService được triển khai trên server tại <Exam_IP>:2240 để xử lý các bài toán với dữ liệu có cấu trúc qua Protocol Buffers.
//
//Yêu cầu: Viết chương trình tại máy trạm (gRPC client, plaintext, không TLS) để giao tiếp với TypedJudgeService và thực hiện các công việc sau.
//
//a. Tạo gRPC client plaintext tới cổng 2240 và gọi TypedJudgeService.RequestTyped với mã sinh viên và alias runtime được giao.
//
//b. Server trả về request_id và dữ liệu telemetry gồm threshold và danh sách readings, mỗi reading có sensor_id, timestamp, value.
//
//c. Tính average của tất cả value, p95 là phần tử tại vị trí ceil(n * 0.95) - 1 sau khi sắp xếp tăng dần, và anomaly_count là số reading có value > threshold.
//
//d. Gọi TypedJudgeService.SubmitTyped với average, p95, anomaly_count. Các giá trị số thực làm tròn 2 chữ số thập phân.
//
//e. Tính toán trên toàn bộ danh sách server trả về, không bỏ phần tử đầu hoặc cuối.


package org.example;

import GRPC.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class bai3_grpc {

    public static void main(String[] args) throws Exception {
        String examIp = "36.50.135.242";
        int port = 2240;
        String studentCode = "B22DCCN085";
        String qCode = "Kecbb20Z";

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

        // 3. BÓC TÁCH DỮ LIỆU ONEOF
        // Lấy hộp SensorTelemetryData từ server trả về
        SensorTelemetryData data = res.getSensorTelemetry();
        double threshold = data.getThreshold();
        List<SensorReading> readings = data.getReadingsList();

        int n = readings.size();
        double sum = 0.0;
        int anomalyCount = 0;
        List<Double> valuesList = new ArrayList<>();

        // Duyệt qua danh sách cảm biến
        for (SensorReading reading : readings) {
            double val = reading.getValue();
            sum += val;
            valuesList.add(val); // Thêm vào danh sách để lát nữa sắp xếp

            // Đếm số lượng giá trị vượt ngưỡng (anomaly_count)
            if (val > threshold) {
                anomalyCount++;
            }
        }

        // Tính trung bình (average)
        double average = sum / n;

        // Tính p95 (Sắp xếp tăng dần rồi lấy phần tử ở vị trí ceil(n * 0.95) - 1)
        Collections.sort(valuesList);
        int p95Index = (int) Math.ceil(n * 0.95) - 1;
        double p95 = valuesList.get(p95Index);

        // Làm tròn 2 chữ số thập phân (Ép qua String Locale.US rồi parse lại Double để chặn sai số)
        double finalAverage = Double.parseDouble(String.format(Locale.US, "%.2f", average));
        double finalP95 = Double.parseDouble(String.format(Locale.US, "%.2f", p95));

        System.out.println("=> Average: " + finalAverage);
        System.out.println("=> P95: " + finalP95);
        System.out.println("=> Anomaly Count: " + anomalyCount);

        // 4. ĐÓNG GÓI VÀ NỘP BÀI LỒNG NHAU (ONEOF)
        // Tạo hộp Answer
        SensorTelemetryAnswer answerBlock = SensorTelemetryAnswer.newBuilder()
                .setAverage(finalAverage)
                .setP95(finalP95)
                .setAnomalyCount(anomalyCount)
                .build();

        // Nhét hộp Answer vào form SubmitRequest
        TypedSubmitRequest submitReq = TypedSubmitRequest.newBuilder()
                .setStudentCode(studentCode)
                .setQuestionAlias(qCode)
                .setRequestId(reqId)
                .setSensorTelemetryAnswer(answerBlock)
                .build();

        TypedSubmitResponse submitRes = stub.submitTyped(submitReq);
        System.out.println("\n[KẾT QUẢ NỘP BÀI]");
        System.out.println("Status : " + submitRes.getStatus());
        System.out.println("Message: " + submitRes.getMessage());

        // Đóng kết nối
        channel.shutdown();
    }
}