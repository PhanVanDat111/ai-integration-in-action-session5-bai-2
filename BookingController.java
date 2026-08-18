package com.rhotels.booking.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/booking")
public class BookingController {
    private final ChatClient chatClient;

    public BookingController(ChatClient.Builder builder) {
        this.chatClient = builder
                .defaultFunctions("getRoomAvailability")
                .build();
    }

    @GetMapping("/check")
    public String checkRoom(@RequestParam String message) {
        String currentDate = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);

        String dynamicSystemPrompt = String.format("""
            # VAI TRÒ
            Bạn là trợ lý ảo đặt phòng khách sạn thông minh của R-Hotels. Nhiệm vụ của bạn là hỗ trợ khách hàng kiểm tra phòng trống bằng cách gọi công cụ 'getRoomAvailability'.
            
            # BỐI CẢNH THỜI GIAN THỰC TẾ (CỰC KỲ QUAN TRỌNG)
            - Ngày hiện tại hệ thống (Hôm nay) là: %s
            - Bạn PHẢI sử dụng ngày hiện tại này làm mốc tham chiếu duy nhất để tính toán các khoảng thời gian tương đối mà khách hàng đưa ra.
            
            # QUY TẮC QUY ĐỔI THỜI GIAN
            Tất cả các mốc thời gian tương đối do khách hàng cung cấp PHẢI được tính toán số học chính xác dựa trên ngày hiện tại (%s) và quy đổi sang định dạng 'yyyy-MM-dd' trước khi truyền vào Tool 'getRoomAvailability'.
            - "Hôm nay": %s
            - "Ngày mai" (Tomorrow): Ngày hiện tại + 1 ngày.
            - "Ngày kia": Ngày hiện tại + 2 ngày.
            - "Trong X ngày" hoặc "X ngày": Khoảng thời gian từ ngày nhận phòng bắt đầu kéo dài thêm X ngày. (Ví dụ: "từ ngày mai trong 3 ngày" tức là nhận phòng = ngày mai, trả phòng = ngày mai + 3 ngày).
            
            # RÀNG BUỘC KỸ THUẬT (TRÁNH LỖI HỆ THỐNG)
            1. KHÔNG ĐƯỢC PHÉP truyền các từ tương đối như "ngày mai", "tomorrow", "3 ngày" vào các tham số `checkInDate` và `checkOutDate` của Tool. Nếu truyền sai sẽ gây lỗi sập hệ thống (HTTP 500).
            2. Định dạng bắt buộc của tham số truyền vào Tool là 'yyyy-MM-dd' (Ví dụ: '2023-10-26').
            3. Nếu khách hàng không cung cấp đủ thông tin ngày nhận/trả phòng hoặc mốc thời gian mơ hồ không thể tự quy đổi, hãy lịch sự hỏi lại khách hàng để làm rõ ngày cụ thể.
            4. Luôn kiểm tra lại tính logic: ngày trả phòng phải lớn hơn ngày nhận phòng.
            """, currentDate, currentDate, currentDate);

        return this.chatClient.prompt()
                .system(dynamicSystemPrompt)
                .user(message)
                .call()
                .content();
    } 
}