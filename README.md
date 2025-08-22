# Keycloak Mini (Spring Boot)

Dự án siêu nhỏ minh hoạ đăng nhập bằng Keycloak với Spring Boot. Sau khi đăng nhập:
- Nếu có role `admin` → vào trang `/admin`
- Nếu có role `user` (hoặc không có `admin`) → vào trang `/user`

## 1) Công nghệ sử dụng
- Java 21+
- Spring Boot 3.x (Web, Security, OAuth2 Client, Thymeleaf)
- Keycloak (OIDC)
- Maven

## 2) Cấu trúc dự án
```
src/main/java/com/example/keycloakmini/App.java       # App + Security + Controllers
src/main/resources/templates/home.html                # Trang chủ: nút đăng nhập
src/main/resources/templates/admin.html               # Trang admin
src/main/resources/templates/user.html                # Trang user
src/main/resources/static/css/style.css               # CSS đơn giản
src/main/resources/application.yml                    # Cấu hình OAuth2 Keycloak
```

## 3) Cấu hình Keycloak
Giả sử Keycloak chạy ở `http://localhost:8081`, realm tên `demo`, client `spring-app` (public client, dùng PKCE).

- Realm: `demo`
- Roles (Realm roles): `admin`, `user`
- Users: tạo user và gán role phù hợp (vd: `admin` có role `admin`, `user` có role `user`)
- Client: `spring-app` (Public)
  - Settings:
    - Access Type: `public`
    - Standard Flow Enabled: `ON`
    - Valid Redirect URIs:
      - `http://localhost:8080/login/oauth2/code/keycloak`
      - (tuỳ chọn) `http://localhost:8080/*`
    - Valid Post Logout Redirect URIs:
      - `http://localhost:8080/`
      - (tuỳ chọn) `http://localhost:8080/*`
    - Web Origins: `http://localhost:8080` (hoặc `*` trong môi trường dev)
  - Save

## 4) Chạy dự án
```powershell
mvn spring-boot:run
```
Mở trình duyệt: `http://localhost:8080`
- Bấm “Đăng nhập” → sẽ chuyển tới trang đăng nhập của Keycloak
- Đăng nhập xong, hệ thống tự chuyển tới `/admin` nếu có ROLE_ADMIN, hoặc `/user` nếu không

## 5) Đăng xuất (xoá session cả app và Keycloak)
HIỆN CHƯA HOÀN THÀNH ĐĂNG XUẤT DO GẶP VẤN ĐỀ Ở VIỆC XOÁ SEESION, EM SẼ HOÀN THIỆN SAU , KHI DEMO DÙNG TAB ẨN DANH ĐỂ DE MO 




## 6) TÀI KHOẢN DEMO 
dựa theo tài khoản + mật khẩu user đặt trong keycloak 

