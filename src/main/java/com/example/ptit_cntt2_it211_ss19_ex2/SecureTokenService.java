package com.example.ptit_cntt2_it211_ss19_ex2;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.security.Key;
import java.util.Date;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.TimeUnit;

public class SecureTokenService {

    // 1. KHẮC PHỤC: Chuyển thời gian sống về ngắn hạn (15 phút) thay vì 30 ngày
    private static final long ACCESS_TOKEN_EXPIRATION_MINUTES = 15;

    // 2. KHẮC PHỤC: Không hardcode. Lấy Secret Key từ biến môi trường của hệ thống
    private Key getSigningKey() {
        String envSecretKey = System.getenv("JWT_SECRET_KEY");

        // Cơ chế dự phòng an toàn (Fallback): Nếu không cấu hình biến môi trường,
        // tự động sinh ngẫu nhiên một khóa chuẩn mã hóa 256-bit cực mạnh để hệ thống không bị crash
        // và đảm bảo hacker không thể đoán trước.
        if (envSecretKey == null || envSecretKey.trim().isEmpty()) {
            System.err.println("[CẢNH BÁO]: Chưa cấu hình biến môi trường 'JWT_SECRET_KEY'. Tự động sinh khóa ngẫu nhiên an toàn!");
            return Keys.secretKeyFor(SignatureAlgorithm.HS256);
        }

        // Đảm bảo khóa cấu hình thủ công qua biến môi trường phải đủ độ dài tối thiểu (>= 32 bytes)
        byte[] keyBytes = envSecretKey.getBytes();
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("Độ dài JWT_SECRET_KEY từ biến môi trường phải đạt ít nhất 32 bytes (256-bit).");
        }

        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(String username) {
        Instant now = Instant.now();
        Instant expiry = now.plus(ACCESS_TOKEN_EXPIRATION_MINUTES, ChronoUnit.MINUTES);

        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }


    public String generateShortLivedToken(String username, long durationInSeconds) {
        Instant now = Instant.now();
        Instant expiry = now.plus(durationInSeconds, ChronoUnit.SECONDS);
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser().setSigningKey(getSigningKey()).build().parseClaimsJws(token);
            return true;
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            System.out.println("[LOG BẢO MẬT]: Xác thực thất bại - Token đã hết hạn! Chi tiết: " + e.getMessage());
            return false;
        } catch (io.jsonwebtoken.security.SignatureException e) {
            System.out.println("[CẢNH BÁO NGUY HIỂM]: Phát hiện chữ ký Token không hợp lệ! Có dấu hiệu giả mạo dữ liệu.");
            return false;
        } catch (Exception e) {
            System.out.println("[LOG]: Token validation failed: " + e.getMessage());
            return false;
        }
    }

    // --- MAIN METHOD MÔ PHỎNG & CHỨNG MINH ---
    public static void main(String[] args) throws InterruptedException {
        SecureTokenService service = new SecureTokenService();
        String username = "investor_anhld";

        System.out.println("=== KỊCH BẢN 1: TẠO VÀ KIỂM TRA TOKEN HỢP LỆ ===");
        String validToken = service.generateAccessToken(username);
        System.out.println("-> Token hợp lệ tạo ra thành công.");
        System.out.println("-> Trạng thái kiểm tra hệ thống: " + (service.validateToken(validToken) ? "HỢP LỆ" : "KHÔNG HỢP LỆ"));


        System.out.println("\n=== KỊCH BẢN 2: MÔ PHỎNG KẺ TẤN CÔNG GIẢ MẠO TOKEN ===");
        // Kẻ tấn công tự ý bịa ra một khóa bí mật khác nhằm giả mạo quyền Admin
        String fakeSecretKey = "AttackerSecretKeyThatIsWrongAndDifferent32Bytes";
        Key attackerKey = Keys.hmacShaKeyFor(fakeSecretKey.getBytes());

        String forgedToken = Jwts.builder()
                .setSubject("admin")
                .setIssuedAt(new Date())
                .setExpiration(Date.from(Instant.now().plus(15, ChronoUnit.MINUTES)))
                .signWith(attackerKey, SignatureAlgorithm.HS256)
                .compact();

        System.out.println("-> Token giả mạo quyền Admin do hacker ký: " + forgedToken);
        // Hệ thống kiểm tra token giả mạo này
        boolean isForgedValid = service.validateToken(forgedToken);
        System.out.println("-> Hệ thống chấp nhận Token giả mạo không?: " + (isForgedValid ? "CÓ (LỖI BẢO MẬT!)" : "KHÔNG (ĐÃ CHẶN THÀNH CÔNG)"));


        System.out.println("\n=== KỊCH BẢN 3: CHỨNG MINH ĐỘ GIỚI HẠN THỜI GIAN SỐNG CỦA TOKEN ===");
        // Để không phải treo luồng Thread.sleep() tận 15 phút (900 giây) trong lúc chạy thử test case,
        // chúng ta giả lập tạo một token chỉ có thời hạn ngắn là 3 giây để chứng minh logic hết hạn.
        long testDurationSeconds = 3;
        String shortLivedToken = service.generateShortLivedToken(username, testDurationSeconds);

        System.out.println("-> Đã tạo Token giả lập thời gian sống ngắn (" + testDurationSeconds + " giây).");
        System.out.println("-> Trạng thái ngay khi vừa tạo: " + (service.validateToken(shortLivedToken) ? "HỢP LỆ" : "KHÔNG HỢP LỆ"));

        System.out.println("-> Hệ thống bắt đầu ngủ (Thread.sleep) trong 4 giây để đợi token hết hạn...");
        Thread.sleep(4000);

        System.out.println("-> Kiểm tra lại trạng thái Token sau khi ngủ:");
        boolean isExpiredValid = service.validateToken(shortLivedToken);
        System.out.println("-> Token còn sử dụng được không?: " + (isExpiredValid ? "CÓ" : "KHÔNG (ĐÃ BỊ TỪ CHỐI DO HẾT HẠN)"));
    }
}