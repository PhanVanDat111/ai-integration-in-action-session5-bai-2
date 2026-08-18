# BÁO CÁO BÀI TẬP 2: TỐI ƯU PROMPT - TRÁNH BẪY THỜI GIAN TƯƠNG ĐỐI CHO AI AGENT

- **Họ và tên:** Nguyễn Văn A
- **Mã sinh viên:** nguyen0605_PTIT-HCM-059
- **Môn học:** Kỹ năng ứng dụng AI

---

## PHẦN 1: TỔM TẮT YÊU CẦU & BỐI CẢNH NGHIỆP VỤ

### 1. Bối cảnh nghiệp vụ
Hệ thống R-Hotels triển khai AI Agent làm Trợ lý ảo hỗ trợ đặt phòng. Khách hàng thường sử dụng các cụm từ chỉ thời gian tương đối như *"ngày mai"*, *"trong 3 ngày"*, *"tuần sau"* để truy vấn phòng trống.

### 2. Vấn đề kỹ thuật (Bẫy thời gian tương đối)
- Các LLM (Large Language Model) hoạt động cô lập, không có nhận thức về thời gian thực tế nếu không được khai báo.
- Khi nhận được câu hỏi: *"Tôi muốn tìm một phòng Deluxe từ ngày mai trong 3 ngày"*, AI không biết "ngày mai" là ngày nào. Nó có xu hướng tự "bịa" ra một ngày (hallucination) hoặc truyền nguyên văn chuỗi `"ngày mai"` hay `"tomorrow"` vào Tool `getRoomAvailability`.
- Tầng backend Java nhận chuỗi không hợp lệ này và cố gắng phân tích qua `LocalDate.parse()`, dẫn đến lỗi nghiêm trọng `DateTimeParseException` và làm đổ sập luồng API (phản hồi lỗi HTTP 500).

### 3. Giải pháp tối ưu
- **Tiêm động thời gian máy chủ:** Lấy ngày hiện tại thông qua `LocalDate.now()` của Java backend tại thời điểm gọi API và chèn trực tiếp vào System Prompt.
- **Tối ưu hóa Prompt nâng cao:** Thiết lập quy chế tính toán số học thời gian, định dạng đầu ra cưỡng chế (`yyyy-MM-dd`), và quy định xử lý biên khi dữ liệu thiếu logic.

---

## PHẦN 2: GIẢ LẬP CUỘC TRÒ CHUYỆN THỰC TẾ VỚI AI AGENT

### 1. Kịch bản yêu cầu đặt phòng tương đối
- **Người dùng:** *"Tôi muốn tìm một phòng Deluxe từ ngày mai trong 3 ngày"*
- **Thời điểm hệ thống chạy:** Ngày thực tế là **2023-11-15** (Thứ Tư).

### 2. Prompt gửi đến AI Agent (Đã chèn System Prompt động)
Hệ thống tự động biên dịch cấu trúc Prompt như sau trước khi gửi tới API LLM:
- **System Prompt (Đã tiêm ngày 2023-11-15):**
  *(Xem chi tiết trong file mã nguồn `BookingController.java`)*
- **User Message:** *"Tôi muốn tìm một phòng Deluxe từ ngày mai trong 3 ngày"*

### 3. Phản hồi và Quá trình suy luận của AI (Tóm tắt)
1. **Phân tích thực tế:**
   - Ngày hiện tại hệ thống cung cấp: `2023-11-15`.
   - "Từ ngày mai" -> Ngày nhận phòng (check-in) = `2023-11-15` + 1 ngày = `2023-11-16`.
   - "Trong 3 ngày" -> Thời gian lưu trú là 3 ngày -> Ngày trả phòng (check-out) = `2023-11-16` + 3 ngày = `2023-11-19`.
2. **Kích hoạt Tool:**
   - AI thực hiện gọi hàm `getRoomAvailability(checkInDate="2023-11-16", checkOutDate="2023-11-19")`.
3. **Phản hồi người dùng:**
   - *"Dạ, em đã kiểm tra thông tin phòng cho anh/chị từ ngày 16/11/2023 đến ngày 19/11/2023 (3 đêm). Hiện tại khách sạn R-Hotels còn trống 3 phòng Deluxe King với mức giá ưu đãi là 1,500,000 VND/đêm. Anh/chị có muốn tiến hành đặt phòng luôn không ạ?"*

---

## PHẦN 3: PHÂN TÍCH & LẬP LUẬN KỸ THUẬT

### 1. Tại sao cơ chế tiêm biến động giải quyết triệt để lỗi DateTimeParseException?
- **Khắc phục điểm mù thời gian của LLM:** LLM chỉ có dữ liệu tĩnh tại thời điểm huấn luyện. Việc "tiêm" trực tiếp mốc thời gian máy chủ tại thời điểm request biến LLM từ trạng thái "mất phương hướng thời gian" thành có một "Điểm neo thời gian thực tế" cực kỳ chính xác.
- **Ràng buộc toán học rõ ràng:** Prompt phân tách rõ ràng vai trò và cung cấp công thức số học đơn giản (`Hôm nay + X ngày`). Điều này tận dụng khả năng tính toán suy luận logic của LLM để quy đổi chính xác các mốc tương đối phức tạp như "ngày kia", "cuối tuần này".
- **Chốt chặn định dạng (Format Enforcement):** Prompt thiết lập luật cứng về định dạng dữ liệu đầu ra bắt buộc (`yyyy-MM-dd`). LLM hiểu rằng việc vi phạm định dạng này sẽ vi phạm cấu trúc hệ thống. Do đó, tham số truyền vào hàm Java luôn tuân thủ chuẩn ISO-8601, triệt tiêu hoàn toàn khả năng phát sinh ngoại lệ `DateTimeParseException`.

### 2. Đánh giá tính an toàn và khả năng mở rộng của thiết kế
- **Tính chính xác động:** Khác với việc định cấu hình System Prompt tĩnh một lần lúc khởi chạy ứng dụng (sẽ bị lỗi nếu server chạy qua ngày mới), việc lấy `LocalDate.now()` mỗi khi gọi endpoint đảm bảo thông tin thời gian thực luôn được cập nhật theo múi giờ hệ thống của server.
- **Xử lý ngoại lệ tầng Tool:** Mặc dù AI đã được tối ưu hóa bằng Prompt, mã nguồn Java của Tool vẫn được bọc trong khối `try-catch` để bắt lỗi `DateTimeParseException` và trả về thông tin hướng dẫn sửa lỗi cho AI. Đây là mô hình phòng vệ 2 lớp (Double-layer Defense) cực kỳ an toàn trong thiết kế AI Agent.