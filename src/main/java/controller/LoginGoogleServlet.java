package controller;

import dao.UserDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.GoogleAccount;
import model.User;
import util.GoogleUtils;

import java.io.IOException;

@WebServlet("/login-google")
public class LoginGoogleServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String code = request.getParameter("code");
        String state = request.getParameter("state");

        // Người dùng bấm Hủy trên màn hình chọn tài khoản Google hoặc thiếu mã code
        if (code == null || code.isBlank()) {
            if (state != null && !state.isBlank()) {
                request.setAttribute("redirect", state);
            }
            request.setAttribute("error", "Đăng nhập Google đã bị hủy hoặc không hợp lệ.");
            request.getRequestDispatcher("login.jsp").forward(request, response);
            return;
        }

        try {
            String accessToken = GoogleUtils.getToken(code);
            GoogleAccount ggAcc = GoogleUtils.getUserInfo(accessToken);

            if (ggAcc == null || ggAcc.getEmail() == null || ggAcc.getEmail().isBlank()) {
                request.setAttribute("error", "Không lấy được thông tin email từ tài khoản Google.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }

            // Lấy họ và tên để khớp với hàm loginOrRegisterGoogleUser trong UserDAO
            String firstName = ggAcc.getGiven_name();
            String lastName = ggAcc.getFamily_name();
            if ((firstName == null || firstName.isBlank()) && ggAcc.getName() != null && !ggAcc.getName().isBlank()) {
                String fullName = ggAcc.getName().trim();
                int lastSpace = fullName.lastIndexOf(' ');
                if (lastSpace > 0) {
                    lastName = fullName.substring(0, lastSpace).trim();
                    firstName = fullName.substring(lastSpace + 1).trim();
                } else {
                    firstName = fullName;
                    lastName = "";
                }
            }

            UserDAO userDAO = new UserDAO();
            User user = userDAO.loginOrRegisterGoogleUser(ggAcc.getEmail(), firstName, lastName);

            if (user == null) {
                request.setAttribute("error", "Không thể khởi tạo tài khoản từ Google. Vui lòng thử lại.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }

            if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
                request.setAttribute("error", "Tài khoản của bạn hiện đang bị khóa hoặc chưa kích hoạt.");
                request.getRequestDispatcher("login.jsp").forward(request, response);
                return;
            }

            // Lưu thông tin user vào session
            HttpSession session = request.getSession();
            session.setAttribute("user", user);
            session.setAttribute("currentUser", user);

            // Nếu trước đó user đang ở trang yêu cầu đăng nhập (ví dụ checkout), quay lại đúng trang đó
            if (state != null && !state.isBlank()
                    && !state.startsWith("http://")
                    && !state.startsWith("https://")
                    && !state.startsWith("//")
                    && !state.contains("\r")
                    && !state.contains("\n")) {
                String target = state.startsWith(request.getContextPath())
                        ? state
                        : request.getContextPath() + (state.startsWith("/") ? state : "/" + state);
                response.sendRedirect(target);
                return;
            }

            // Điều hướng mặc định theo vai trò
            String role = user.getRole();
            if ("ADMIN".equalsIgnoreCase(role)) {
                response.sendRedirect(request.getContextPath() + "/admin");
            } else if ("SELLER".equalsIgnoreCase(role)) {
                response.sendRedirect(request.getContextPath() + "/seller");
            } else {
                response.sendRedirect(request.getContextPath() + "/index.jsp");
            }

        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("error", "Lỗi xác thực Google: " + e.getMessage());
            request.getRequestDispatcher("login.jsp").forward(request, response);
        }
    }
}