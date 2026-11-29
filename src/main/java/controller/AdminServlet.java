package controller;

import com.google.gson.Gson;
import dao.AdminDAO;
import dao.OrderHistoryDAO;
import model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@WebServlet("/admin")
public class AdminServlet extends HttpServlet {
    private final AdminDAO dao = new AdminDAO();
    private final OrderHistoryDAO historyDAO = new OrderHistoryDAO();
    private final Gson gson = new Gson();

    private static final List<String> ROLES = Arrays.asList("CUSTOMER", "USER", "SELLER", "ADMIN", "MODERATOR");
    private static final List<String> USER_STATUS = Arrays.asList("ACTIVE", "INACTIVE", "BLOCKED");
    private static final List<String> ORDER_STATUS = Arrays.asList("PENDING", "CONFIRMED", "PROCESSING", "SHIPPING", "SHIPPED", "COMPLETED", "CANCELLED");
    private static final List<String> PRODUCT_STATUS = Arrays.asList("ACTIVE", "INACTIVE", "PENDING", "REJECTED", "NEEDS_EDIT");
    private static final List<String> MODERATION_STATUS = Arrays.asList("ACTIVE", "PENDING", "REJECTED", "NEEDS_EDIT");
    private static final Pattern SLUG_PATTERN = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final long MAX_MONEY = 999_999_999_999L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!isAdmin(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Chỉ tài khoản ADMIN mới được truy cập trang này.");
            return;
        }

        try {
            var users = dao.getUsers();
            var orders = dao.getOrders();
            var products = dao.getProducts();
            var shops = dao.getShops();
            var categories = dao.getCategories();
            var stats = dao.getStats();
            var revenueStats = dao.getRevenueStats(null, null);

            req.setAttribute("usersJson", gson.toJson(users));
            req.setAttribute("ordersJson", gson.toJson(orders));
            req.setAttribute("productsJson", gson.toJson(products));
            req.setAttribute("shopsJson", gson.toJson(shops));
            req.setAttribute("shopsFullJson", gson.toJson(dao.getShopsFull()));
            req.setAttribute("servicesJson", gson.toJson(dao.getServices()));
            req.setAttribute("categoriesJson", gson.toJson(categories));
            req.setAttribute("statsJson", gson.toJson(stats));
            req.setAttribute("revenueStatsJson", gson.toJson(revenueStats));
            req.getRequestDispatcher("/admin.jsp").forward(req, resp);
        } catch (SQLException e) {
            getServletContext().log("Lỗi tải dữ liệu admin", e);
            throw new ServletException("Không thể tải dữ liệu quản trị. Hãy kiểm tra kết nối CSDL MySQL.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");

        if (!isAdmin(req)) {
            sendJson(resp, false, "Phiên đăng nhập không có quyền ADMIN hoặc đã hết hạn.", 0, null, null);
            return;
        }

        String action = trim(req.getParameter("action"));
        int id = parseInt(req.getParameter("id"));
        try {
            switch (action) {
                case "saveUser" -> {
                    String firstName = required(req, "first_name", "Họ");
                    String lastName = required(req, "last_name", "Tên");
                    String email = required(req, "email", "Email").toLowerCase();
                    String password = trim(req.getParameter("password"));
                    String role = oneOf(req.getParameter("role"), ROLES, "Vai trò");
                    String status = oneOf(req.getParameter("status"), USER_STATUS, "Trạng thái");

                    if (!EMAIL_PATTERN.matcher(email).matches()) throw new IllegalArgumentException("Email không đúng định dạng.");
                    if (id <= 0 && password.isBlank()) throw new IllegalArgumentException("Vui lòng nhập mật khẩu cho tài khoản mới.");
                    if (!password.isBlank() && password.length() < 6) throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự.");
                    if (password.length() > 255) throw new IllegalArgumentException("Mật khẩu quá dài.");
                    if (id > 0 && id == currentUserId(req) && (!"ADMIN".equals(role) || !"ACTIVE".equals(status))) {
                        throw new IllegalArgumentException("Không thể hạ quyền hoặc khóa tài khoản admin đang đăng nhập.");
                    }

                    int savedId = dao.saveUser(id, firstName, lastName, email, password, role, status);
                    Map<String, Object> extra = new LinkedHashMap<>();
                    extra.put("users", dao.getUsers());
                    extra.put("shopsFull", dao.getShopsFull());
                    sendJson(resp, true, "Đã lưu người dùng thành công.", savedId, dao.getStats(), extra);
                }
                case "deleteUser" -> {
                    if (id <= 0) throw new IllegalArgumentException("Thiếu ID người dùng cần xóa.");
                    if (id == currentUserId(req)) throw new IllegalArgumentException("Bạn không thể xóa tài khoản đang đăng nhập.");
                    dao.deleteUser(id);
                    Map<String, Object> extra = new LinkedHashMap<>();
                    extra.put("shopsFull", dao.getShopsFull());
                    sendJson(resp, true, "Đã xóa người dùng và các dữ liệu liên quan thành công.", id, dao.getStats(), extra);
                }
                case "saveProduct" -> {
                    String name = required(req, "name", "Tên sản phẩm");
                    String sku = required(req, "sku", "SKU");
                    if (name.length() > 255) throw new IllegalArgumentException("Tên sản phẩm tối đa 255 ký tự.");
                    if (sku.length() > 100) throw new IllegalArgumentException("Mã SKU tối đa 100 ký tự.");
                    int shopId = positiveInt(req.getParameter("shop_id"), "Cửa hàng");
                    int categoryId = positiveInt(req.getParameter("category_id"), "Danh mục");
                    // Thêm mới: luôn "chờ duyệt". Chỉ khi sửa mới nhận trạng thái từ form.
                    String status = id > 0 ? oneOf(req.getParameter("status"), PRODUCT_STATUS, "Trạng thái") : "PENDING";
                    long price = nonNegativeLong(req.getParameter("price"), "Giá bán");
                    if (price > MAX_MONEY) throw new IllegalArgumentException("Giá bán vượt giới hạn cho phép.");
                    long stockValue = nonNegativeLong(req.getParameter("stock"), "Tồn kho");
                    if (stockValue > Integer.MAX_VALUE) throw new IllegalArgumentException("Số lượng tồn kho quá lớn.");

                    String brand = trim(req.getParameter("brand"));
                    if (brand.length() > 100) throw new IllegalArgumentException("Thương hiệu tối đa 100 ký tự.");
                    // Tham số "description" vắng mặt (form sửa với mô tả dài) => giữ nguyên mô tả cũ.
                    String description = req.getParameter("description") == null ? null : trim(req.getParameter("description"));
                    if (description != null && description.length() > 5000) throw new IllegalArgumentException("Mô tả tối đa 5000 ký tự.");

                    // Thêm mới: đọc và kiểm tra thông số / tương thích TRƯỚC khi ghi sản phẩm,
                    // để dữ liệu sai định dạng không tạo ra sản phẩm dở dang.
                    // Form gửi "specs"/"compat" (thêm mới và sửa). Vắng mặt => không đụng tới dữ liệu cũ.
                    boolean hasExtras = req.getParameter("specs") != null || req.getParameter("compat") != null;
                    java.util.List<String[]> newSpecs = hasExtras ? parseSpecs(req.getParameter("specs")) : null;
                    java.util.List<String[]> newCompats = hasExtras ? parseCompats(req.getParameter("compat")) : null;

                    int savedId = dao.saveProduct(id, name, sku, shopId, categoryId, price, (int) stockValue, status, brand, description);
                    if (hasExtras) dao.saveProductExtras(savedId, newSpecs, newCompats);
                    // Trả lại danh sách sản phẩm từ CSDL để giao diện đồng bộ đủ các trường
                    // (thương hiệu, mô tả, thông số, tương thích...) thay vì tự dựng bản ghi ở client.
                    Map<String, Object> extra = new LinkedHashMap<>();
                    extra.put("products", dao.getProducts());
                    sendJson(resp, true, id > 0 ? "Đã cập nhật sản phẩm thành công." : "Đã thêm sản phẩm, đang chờ duyệt.", savedId, dao.getStats(), extra);
                }
                case "getProductExtras" -> {
                    if (id <= 0) throw new IllegalArgumentException("Thiếu ID sản phẩm.");
                    Map<String, Object> data = dao.getProductExtras(id);
                    StringBuilder specText = new StringBuilder();
                    for (String[] sp : (java.util.List<String[]>) data.get("specs")) {
                        specText.append(sp[0]).append(": ").append(sp[1]).append('\n');
                    }
                    StringBuilder compatText = new StringBuilder();
                    for (String[] c : (java.util.List<String[]>) data.get("compats")) {
                        compatText.append(c[0]).append(" | ").append(c[1]);
                        if (!"1".equals(c[2])) compatText.append(" | không");
                        compatText.append('\n');
                    }
                    Map<String, Object> extra = new LinkedHashMap<>();
                    extra.put("specs_text", specText.toString().trim());
                    extra.put("compat_text", compatText.toString().trim());
                    sendJson(resp, true, "OK", id, null, extra);
                }
                case "saveProductExtras" -> {
                    if (id <= 0) throw new IllegalArgumentException("Thiếu ID sản phẩm.");
                    java.util.List<String[]> specs = parseSpecs(req.getParameter("specs"));
                    java.util.List<String[]> compats = parseCompats(req.getParameter("compat"));
                    dao.saveProductExtras(id, specs, compats);
                    Map<String, Object> extra = new LinkedHashMap<>();
                    extra.put("products", dao.getProducts());
                    sendJson(resp, true, "Đã lưu " + specs.size() + " thông số và " + compats.size() + " mục tương thích.", id, dao.getStats(), extra);
                }
                case "approveUser" -> {
                    if (id <= 0) throw new IllegalArgumentException("Thiếu ID người dùng.");
                    dao.approveUser(id);
                    sendJson(resp, true, "Đã duyệt và kích hoạt tài khoản.", id, dao.getStats(), shopExtra());
                }
                case "approveShop" -> {
                    if (id <= 0) throw new IllegalArgumentException("Thiếu ID cửa hàng.");
                    dao.setShopVerified(id, true);
                    sendJson(resp, true, "Đã duyệt và kích hoạt cửa hàng.", id, dao.getStats(), shopExtra());
                }
                case "rejectShop" -> {
                    if (id <= 0) throw new IllegalArgumentException("Thiếu ID cửa hàng.");
                    dao.setShopVerified(id, false);
                    dao.setShopOwnerStatus(id, "BLOCKED");
                    sendJson(resp, true, "Đã từ chối hồ sơ và khóa tài khoản chủ shop.", id, dao.getStats(), shopExtra());
                }
                case "lockShop" -> {
                    if (id <= 0) throw new IllegalArgumentException("Thiếu ID cửa hàng.");
                    dao.setShopOwnerStatus(id, "BLOCKED");
                    sendJson(resp, true, "Đã khóa tài khoản chủ shop.", id, dao.getStats(), shopExtra());
                }
                case "unlockShop" -> {
                    if (id <= 0) throw new IllegalArgumentException("Thiếu ID cửa hàng.");
                    dao.setShopOwnerStatus(id, "ACTIVE");
                    sendJson(resp, true, "Đã mở khóa tài khoản chủ shop.", id, dao.getStats(), shopExtra());
                }
                case "moderate" -> {
                    if (id <= 0) throw new IllegalArgumentException("Thiếu ID mục cần kiểm duyệt.");
                    String type = trim(req.getParameter("type")).toUpperCase();
                    String status = oneOf(req.getParameter("status"), MODERATION_STATUS, "Trạng thái kiểm duyệt");
                    if ("SERVICE".equals(type)) dao.setServiceStatus(id, status);
                    else if ("PRODUCT".equals(type)) dao.setProductStatus(id, status);
                    else throw new IllegalArgumentException("Loại mục kiểm duyệt không hợp lệ.");
                    String msg = switch (status) {
                        case "ACTIVE" -> "Đã duyệt đăng bán.";
                        case "REJECTED" -> "Đã từ chối mục này.";
                        case "NEEDS_EDIT" -> "Đã yêu cầu shop chỉnh sửa.";
                        default -> "Đã đưa mục về hàng đợi chờ duyệt.";
                    };
                    sendJson(resp, true, msg, id, dao.getStats(), moderationExtra());
                }
                case "bulkApprove" -> {
                    String type = trim(req.getParameter("type")).toUpperCase();
                    int approved = dao.bulkApprove(type);
                    sendJson(resp, true, approved > 0 ? "Đã duyệt " + approved + " mục đạt đủ tiêu chí." : "Không có mục nào đạt đủ tiêu chí để duyệt.",
                            0, dao.getStats(), moderationExtra());
                }
                case "saveCategory" -> {
                    String name = required(req, "name", "Tên danh mục");
                    String slug = required(req, "slug", "Slug").toLowerCase();
                    String icon = trim(req.getParameter("icon"));
                    if (name.length() > 100) throw new IllegalArgumentException("Tên danh mục tối đa 100 ký tự.");
                    if (icon.length() > 50) throw new IllegalArgumentException("Biểu tượng tối đa 50 ký tự.");
                    if (!SLUG_PATTERN.matcher(slug).matches()) throw new IllegalArgumentException("Slug chỉ gồm chữ thường, số và dấu gạch ngang.");
                    int savedId = dao.saveCategory(id, name, slug, icon);
                    Map<String, Object> extra = new LinkedHashMap<>();
                    extra.put("categories", dao.getCategories());
                    sendJson(resp, true, id > 0 ? "Đã cập nhật danh mục." : "Đã thêm danh mục mới.", savedId, dao.getStats(), extra);
                }
                case "updateOrderStatus" -> {
                    if (id <= 0) throw new IllegalArgumentException("Thiếu ID đơn hàng.");
                    String status = oneOf(req.getParameter("status"), ORDER_STATUS, "Trạng thái");
                    if (!historyDAO.changeStatus(id, currentUserId(req), "ADMIN", status)) {
                        throw new IllegalArgumentException("Không thể chuyển trạng thái này. Hãy tải lại danh sách và kiểm tra trạng thái hiện tại.");
                    }
                    sendJson(resp, true, "Đã cập nhật trạng thái đơn hàng.", id, dao.getStats(), null);
                }
                case "getRevenueStats" -> {
                    String fromDate = trim(req.getParameter("from_date"));
                    String toDate = trim(req.getParameter("to_date"));
                    var revStats = dao.getRevenueStats(fromDate, toDate);

                    // admin.jsp đọc dữ liệu thống kê trong thuộc tính res.revStats.
                    // Bọc kết quả vào đúng key để bộ lọc doanh thu và biểu đồ tròn
                    // dùng cùng một cấu trúc JSON.
                    Map<String, Object> extra = new LinkedHashMap<>();
                    extra.put("revStats", revStats);
                    sendJson(resp, true, "Tải thống kê doanh thu thành công.", 0, null, extra);
                }
                default -> sendJson(resp, false, "Thao tác không hợp lệ.", 0, null, null);
            }
        } catch (IllegalArgumentException e) {
            sendJson(resp, false, e.getMessage(), 0, null, null);
        } catch (SQLException e) {
            sendJson(resp, false, friendlyError(e), 0, null, null);
        } catch (Exception e) {
            getServletContext().log("Admin operation failed", e);
            sendJson(resp, false, "Có lỗi hệ thống khi xử lý yêu cầu. Báo cáo quản trị viên hệ thống.", 0, null, null);
        }
    }

    private Map<String, Object> shopExtra() throws SQLException {
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("shopsFull", dao.getShopsFull());
        extra.put("users", dao.getUsers());
        return extra;
    }

    private Map<String, Object> moderationExtra() throws SQLException {
        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("products", dao.getProducts());
        extra.put("services", dao.getServices());
        return extra;
    }

    private String friendlyError(SQLException e) {
        String message = e.getMessage() == null ? "Lỗi cơ sở dữ liệu." : e.getMessage();
        String lower = message.toLowerCase();
        if (lower.contains("duplicate entry")) return "Dữ liệu bị trùng: Email, mã đơn hàng hoặc mã SKU đã tồn tại.";
        if (lower.contains("foreign key constraint") || lower.contains("foreign key fails")) return "Không thể xóa/cập nhật vì bản ghi đang được dữ liệu khác liên kết sử dụng.";
        if (lower.contains("communications link failure") || lower.contains("connection refused")) return "Không kết nối được MySQL. Hãy kiểm tra dịch vụ MySQL.";
        return message;
    }

    private void sendJson(HttpServletResponse resp, boolean success, String message, int id,
                          Map<String, Object> stats, Map<String, Object> extra) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", success);
        body.put("message", message);
        body.put("id", id);
        if (stats != null) body.put("stats", stats);
        if (extra != null) body.putAll(extra);
        resp.getWriter().write(gson.toJson(body));
    }

    private static String required(HttpServletRequest req, String param, String label) {
        String value = trim(req.getParameter(param));
        if (value.isEmpty()) throw new IllegalArgumentException(label + " không được để trống.");
        return value;
    }

    private static String oneOf(String value, List<String> allowed, String label) {
        String normalized = trim(value).toUpperCase();
        if (!allowed.contains(normalized)) throw new IllegalArgumentException(label + " không hợp lệ.");
        return normalized;
    }

    private static long nonNegativeLong(String value, String label) {
        try {
            long number = Long.parseLong(trim(value));
            if (number < 0) throw new IllegalArgumentException(label + " không được âm.");
            return number;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " phải là số nguyên.");
        }
    }

    private static int positiveInt(String value, String label) {
        int number = parseInt(value);
        if (number <= 0) throw new IllegalArgumentException(label + " phải lớn hơn 0.");
        return number;
    }

    /** Mỗi dòng: "Tên thông số: Giá trị". */
    private static java.util.List<String[]> parseSpecs(String text) {
        java.util.List<String[]> out = new java.util.ArrayList<>();
        String[] lines = trim(text).split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            int idx = line.indexOf(':');
            if (idx <= 0) throw new IllegalArgumentException("Thông số dòng " + (i + 1) + " phải có dạng \"Tên: Giá trị\".");
            String name = line.substring(0, idx).trim();
            String value = line.substring(idx + 1).trim();
            if (name.isEmpty()) throw new IllegalArgumentException("Thông số dòng " + (i + 1) + " phải có dạng \"Tên: Giá trị\".");
            if (value.isEmpty()) continue; // dòng mẫu chưa điền giá trị: bỏ qua
            if (name.length() > 100) throw new IllegalArgumentException("Tên thông số dòng " + (i + 1) + " tối đa 100 ký tự.");
            if (value.length() > 255) throw new IllegalArgumentException("Giá trị thông số dòng " + (i + 1) + " tối đa 255 ký tự.");
            out.add(new String[]{name, value});
        }
        if (out.size() > 50) throw new IllegalArgumentException("Tối đa 50 dòng thông số.");
        return out;
    }

    /** Mỗi dòng: "Tiêu đề | Mô tả" hoặc "Tiêu đề | Mô tả | không" (không tương thích). */
    private static java.util.List<String[]> parseCompats(String text) {
        java.util.List<String[]> out = new java.util.ArrayList<>();
        String[] lines = trim(text).split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split("\\|", 3);
            if (parts.length >= 2 && !parts[0].trim().isEmpty() && parts[1].trim().isEmpty()) continue; // dòng mẫu chưa điền mô tả: bỏ qua
            if (parts.length < 2 || parts[0].trim().isEmpty()) {
                throw new IllegalArgumentException("Tương thích dòng " + (i + 1) + " phải có dạng \"Tiêu đề | Mô tả\".");
            }
            String title = parts[0].trim();
            String desc = parts[1].trim();
            if (title.length() > 150) throw new IllegalArgumentException("Tiêu đề tương thích dòng " + (i + 1) + " tối đa 150 ký tự.");
            if (desc.length() > 255) throw new IllegalArgumentException("Mô tả tương thích dòng " + (i + 1) + " tối đa 255 ký tự.");
            String flag = parts.length == 3 ? parts[2].trim().toLowerCase() : "";
            boolean compatible = !(flag.equals("không") || flag.equals("khong") || flag.equals("no") || flag.equals("0") || flag.equals("x"));
            out.add(new String[]{title, desc, compatible ? "1" : "0"});
        }
        if (out.size() > 50) throw new IllegalArgumentException("Tối đa 50 dòng tương thích.");
        return out;
    }

    private static String trim(String value) { return value == null ? "" : value.trim(); }

    private static int parseInt(String value) {
        try { return value == null || value.isBlank() ? 0 : Integer.parseInt(value.trim()); }
        catch (NumberFormatException e) { return 0; }
    }

    private int currentUserId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("user") instanceof User user) return user.getId();
        return -1;
    }

    private boolean isAdmin(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null || !(session.getAttribute("user") instanceof User user)) return false;
        return "ADMIN".equalsIgnoreCase(user.getRole());
    }
}