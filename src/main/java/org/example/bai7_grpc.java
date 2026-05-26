package org.example;

//Nội dung
//Một dịch vụ gRPC TypedJudgeService được triển khai trên server tại <Exam_IP>:2240 để xử lý các bài toán với đối tượng có cấu trúc qua Protocol Buffers.
//
//Yêu cầu: Viết chương trình tại máy trạm (gRPC client, plaintext, không TLS) để giao tiếp với TypedJudgeService và thực hiện các công việc sau.
//
//a. Tạo gRPC client plaintext tới cổng 2240 và gọi TypedJudgeService.RequestTyped với mã sinh viên và alias runtime được giao.
//
//b. Server trả về request_id và dữ liệu xét điều kiện đăng ký gồm completed_courses, required_courses, gpa, min_gpa.
//
//c. Tính danh sách missing_courses là các môn bắt buộc chưa hoàn thành, sắp xếp tăng dần theo mã môn.
//
//        d. Tính gpa_gap = max(0, min_gpa - gpa), làm tròn 2 chữ số thập phân. eligible đúng khi không thiếu môn và gpa_gap bằng 0.
//
//e. Gọi TypedJudgeService.SubmitTyped với eligible, missing_courses, gpa_gap.



import GRPC.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class bai7_grpc {

    public static void main(String[] args) throws Exception {
        // 1. CẤU HÌNH THÔNG SỐ
        String examIp = "36.50.135.242";
        int port = 2240;
        String studentCode = "B22DCCN085";
        String qCode = "zNgHDvFL";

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

        // 3. BÓC TÁCH ONEOF VÀ XỬ LÝ LOGIC ĐĂNG KÝ HỌC
        EnrollmentData data = res.getEnrollment();
        List<String> completedCourses = data.getCompletedCoursesList();
        List<String> requiredCourses = data.getRequiredCoursesList();
        double gpa = data.getGpa();
        double minGpa = data.getMinGpa();

        // BƯỚC 3.1: Tìm các môn còn thiếu (Missing Courses)
        List<String> missingCourses = new ArrayList<>();
        for (String reqCourse : requiredCourses) {
            // Nếu môn bắt buộc chưa nằm trong danh sách môn đã học -> bị thiếu
            if (!completedCourses.contains(reqCourse)) {
                missingCourses.add(reqCourse);
            }
        }
        // Đề yêu cầu sắp xếp tăng dần theo mã môn (Alphabetical)
        Collections.sort(missingCourses);

        // BƯỚC 3.2: Tính điểm gpa_gap
        // Công thức: max(0, minGpa - gpa). Nếu gpa dư sức qua môn thì gap = 0
        double rawGap = Math.max(0, minGpa - gpa);
        // Bắt buộc làm tròn 2 chữ số thập phân bằng Locale.US để chống sai số
        double gpaGap = Double.parseDouble(String.format(Locale.US, "%.2f", rawGap));

        // BƯỚC 3.3: Xét điều kiện đủ tiêu chuẩn (Eligible)
        // Eligible chỉ TRUE khi: Không thiếu môn nào VÀ gpa_gap bằng 0
        boolean eligible = missingCourses.isEmpty() && (gpaGap == 0.0);

        System.out.println("=> Missing Courses: " + missingCourses);
        System.out.println("=> GPA Gap: " + gpaGap);
        System.out.println("=> Eligible: " + eligible);

        // 4. ĐÓNG GÓI VÀ NỘP BÀI LỒNG NHAU (ONEOF)
        EnrollmentAnswer answerBlock = EnrollmentAnswer.newBuilder()
                .setEligible(eligible)
                .addAllMissingCourses(missingCourses) // Nhét nguyên danh sách thiếu vào
                .setGpaGap(gpaGap)
                .build();

        TypedSubmitRequest submitReq = TypedSubmitRequest.newBuilder()
                .setStudentCode(studentCode)
                .setQuestionAlias(qCode)
                .setRequestId(reqId)
                .setEnrollmentAnswer(answerBlock)
                .build();

        TypedSubmitResponse submitRes = stub.submitTyped(submitReq);
        System.out.println("\n[KẾT QUẢ NỘP BÀI]");
        System.out.println("Status : " + submitRes.getStatus());
        System.out.println("Message: " + submitRes.getMessage());

        // Đóng kênh (vì không dùng try-catch nên gọi ngay ở cuối)
        channel.shutdown();
    }
}