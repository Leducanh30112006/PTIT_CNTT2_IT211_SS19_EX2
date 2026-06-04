1. Lỗ hổng Hardcode Secret Key (HARDCODED_SECRET_KEY)
   Nguyên nhân: Khóa cấu hình dạng chuỗi tường minh ngay trong mã nguồn ("ThisIsAVerySecretKeyButItsHardcodedAndTooShort"). Chuỗi này có độ dài khá ngắn và tĩnh.

Kịch bản khai thác: * Kẻ tấn công có thể lấy được chuỗi này thông qua việc dịch ngược mã nguồn (Reverse Engineering) file .class/.jar, hoặc từ các lỗ hổng rò rỉ mã nguồn (như lộ file cấu hình trên GitHub, Gitlab công khai).

Do chuỗi ký tự quá ngắn và dễ đoán, kẻ tấn công có thể dùng phương pháp Brute-force hoặc Dictionary Attack để dò ra khóa.

Hậu quả: Một khi có được Secret Key, kẻ tấn công nắm quyền tối cao trong việc sinh mã thông báo. Chúng có thể tự tạo ra các token giả mạo với sub: admin hoặc mạo danh các tài khoản cá mập, tài khoản cấu hình hệ thống. Hệ thống chứng khoán khi kiểm tra bằng parseClaimsJws() sẽ hoàn toàn tin tưởng token này vì chữ ký hoàn toàn khớp, dẫn đến việc hacker thực hiện được các lệnh đặt cọc, rút tiền hoặc thao túng thị trường trái phép.

2. Lỗ hổng thời gian sống quá dài (ACCESS_TOKEN_EXPIRATION_DAYS = 30)
   Nguyên nhân: Đặt thời gian hết hạn lên tới 30 ngày cho một Access Token.

Kịch bản khai thác: Khi người dùng đăng nhập tại quán net, thiết bị công cộng, hoặc bị dính mã độc đánh cắp local storage/cookie, Access Token sẽ bị hacker sở hữu.

Hậu quả: Thông thường, Access Token không thể thu hồi một cách dễ dàng nếu không triển khai cơ chế Blacklist (vì JWT mang tính không trạng thái - Stateless). Do đó, kẻ tấn công có tới 30 ngày toàn quyền truy cập tài khoản nạn nhân mà không cần biết mật khẩu, không cần qua OTP, gây thiệt hại không thể cứu vãn cho một hệ thống tài chính.