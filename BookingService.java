package com.rhotels.booking.service;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.function.Function;

@Configuration
public class BookingService {

    public record BookingRequest(String checkInDate, String checkOutDate) {}
    public record BookingResponse(String status, String message) {}

    @Bean
    @Description("Kiểm tra phòng Deluxe trống trong khoảng ngày cụ thể. Tham số truyền vào bắt buộc phải là định dạng yyyy-MM-dd")
    public Function<BookingRequest, BookingResponse> getRoomAvailability() {
        return request -> {
            try {
                LocalDate start = LocalDate.parse(request.checkInDate(), DateTimeFormatter.ISO_LOCAL_DATE);
                LocalDate end = LocalDate.parse(request.checkOutDate(), DateTimeFormatter.ISO_LOCAL_DATE);

                if (start.isAfter(end)) {
                    return new BookingResponse("ERROR", "Lỗi: Ngày nhận phòng không thể sau ngày trả phòng.");
                }

                return new BookingResponse("SUCCESS", 
                    String.format("Kết quả kiểm tra phòng Deluxe từ %s đến %s: Còn trống 3 phòng Deluxe King. Giá: 1,500,000 VND/đêm.", 
                    request.checkInDate(), request.checkOutDate()));
            } catch (DateTimeParseException | NullPointerException e) {
                return new BookingResponse("ERROR", 
                    "Lỗi phân tích ngày tháng: Định dạng ngày không hợp lệ. Vui lòng sử dụng định dạng yyyy-MM-dd.");
            }
        };
    }
}