# Bài làm CinemaBox – Database + Backend

Họ tên: Lê Phú Toàn
Mã sinh viên:
Lớp: CNTT1

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1  - [x] I2  - [x] I3  - [x] Endpoint GET /api/bookings/{id}
- [x] F1  - [x] F2  - [x] F3  - [x] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):

## Pha 2 (được dùng AI)

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Dùng Pessimistic Locking (PESSIMISTIC_WRITE) trên bảng showtimes. Khi đặt vé, service gọi findByIdForUpdate() để lock row suất chiếu tương ứng. Các request đồng thời sẽ phải chờ lock được giải phóng mới đọc được. Cách này đảm bảo chỉ có 1 transaction thao tác trên cùng 1 suất chiếu tại một thời điểm, nên không bao giờ bán vượt. Ngoài ra schema.sql có thêm CHECK (available_seats >= 0) để DB tự chặn luôn. Kiểm chứng bằng test đồng thời (BookingApiTest.dongThoi_khongBanVuotGhe) gửi nhiều request cùng lúc, assert số vé bán không vượt ghế.

### Cách bạn hoàn tác khi thanh toán lỗi

Toàn bộ logic đặt vé nằm trong 1 phương thức @Transactional. Thứ tự xử lý: lock suất chiếu -> kiểm tra ghế -> tính tiền -> gọi PaymentGateway.charge(). Nếu charge() ném PaymentFailedException (RuntimeException), Spring tự rollback toàn bộ transaction. Do gọi payment trước khi cập nhật ghế và tạo booking, nên khi lỗi thì DB không bị thay đổi gì. Test BookingApiTest.thanhToanLoi_hoanTacDuLieu kiểm chứng: sau khi thanh toán lỗi, số ghế giữ nguyên.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

- **BookingApiTest.thanhToanLoi_hoanTacDuLieu**: Đặt vé với số tiền > 1.000.000 đồng (bị từ chối). Kiểm tra API trả 402 PAYMENT_FAILED và số ghế không thay đổi sau khi thanh toán lỗi.
- **BookingApiTest.dongThoi_khongBanVuotGhe**: Gửi nhiều request đồng thời đặt vé vào cùng 1 suất chiếu (số request > số ghế). Kiểm tra không bán vượt, số ghế >= 0, và số ghế khớp với số vé đã bán thành công.

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Hỏi cách xử lý concurrent booking để không bán vượt ghế | AI gợi ý dùng Pessimistic Lock (@Lock PESSIMISTIC_WRITE) trên showtime row, hoặc Optimistic Lock với @Version | Giữ cách Pessimistic Lock vì đơn giản và chắc chắn hơn với H2 in-memory. Kiểm chứng bằng test dongThoi gửi nhiều luồng cùng lúc, kết quả số ghế luôn đúng |
| 2 | Hỏi cách rollback khi PaymentGateway.charge() ném exception | AI gợi ý đặt toàn bộ trong @Transactional, Spring tự rollback khi RuntimeException | Giữ nguyên, vì PaymentFailedException kế thừa RuntimeException nên Spring tự rollback. Đã test thành công |
| 3 | Hỏi format test đồng thời với MockMvc nhiều luồng | AI gợi ý dùng ExecutorService + CountDownLatch để đồng bộ start | Giữ nhưng sửa lại: thêm ready latch để đảm bảo tất cả thread sẵn sàng trước khi bắt đầu |
