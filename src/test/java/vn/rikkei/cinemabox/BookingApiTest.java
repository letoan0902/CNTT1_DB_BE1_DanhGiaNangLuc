package vn.rikkei.cinemabox;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.rikkei.cinemabox.showtime.ShowtimeRepository;

@SpringBootTest
@AutoConfigureMockMvc
class BookingApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ShowtimeRepository showtimeRepository;

    @Test
    void thanhToanLoi_hoanTacDuLieu() throws Exception {
        int seatsBefore = showtimeRepository.findById(14L).orElseThrow().getAvailableSeats();

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\": 2, \"showtimeId\": 14, \"quantity\": 5}"))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"));

        int seatsAfter = showtimeRepository.findById(14L).orElseThrow().getAvailableSeats();
        assertEquals(seatsBefore, seatsAfter, "Số ghế phải giữ nguyên khi thanh toán lỗi");
    }

    @Test
    void dongThoi_khongBanVuotGhe() throws Exception {
        int seats = showtimeRepository.findById(7L).orElseThrow().getAvailableSeats();
        int threads = seats + 5;

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                go.await();
                MvcResult result = mvc.perform(post("/api/bookings")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"customerId\": 5, \"showtimeId\": 7, \"quantity\": 1}"))
                        .andReturn();
                return result.getResponse().getStatus();
            }));
        }

        ready.await();
        go.countDown();

        int successCount = 0;
        for (Future<Integer> f : futures) {
            if (f.get() == 201) successCount++;
        }

        assertTrue(successCount <= seats, "Không được bán vượt số ghế");

        int seatsAfter = showtimeRepository.findById(7L).orElseThrow().getAvailableSeats();
        assertTrue(seatsAfter >= 0, "Số ghế không được âm");
        assertEquals(seats - successCount, seatsAfter, "Số ghế phải khớp số vé đã bán");

        executor.shutdown();
    }
}
