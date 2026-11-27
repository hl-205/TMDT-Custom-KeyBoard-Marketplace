package controller;

import dao.OrderDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Order;
import util.VNPayConfig;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

@WebServlet("/vnpay-return")
public class VNPayReturnServlet extends HttpServlet {

    private final OrderDAO orderDAO = new OrderDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Map<String, String> fields = new HashMap<>();
        for (Enumeration<String> params = req.getParameterNames(); params.hasMoreElements(); ) {
            String fieldName = params.nextElement();
            String fieldValue = req.getParameter(fieldName);
            if (fieldValue != null && !fieldValue.isEmpty()) {
                fields.put(fieldName, fieldValue);
            }
        }

        String vnp_SecureHash = req.getParameter("vnp_SecureHash");
        fields.remove("vnp_SecureHashType");
        fields.remove("vnp_SecureHash");

        // 1. Kiểm tra chữ ký theo chuẩn VNPay (giá trị đã URL-encoded)
        List<String> fieldNames = new ArrayList<>(fields.keySet());
        Collections.sort(fieldNames);
        StringBuilder hashData = new StringBuilder();
        for (String fieldName : fieldNames) {
            String fieldValue = fields.get(fieldName);
            if (fieldValue != null && !fieldValue.isEmpty()) {
                if (hashData.length() > 0) {
                    hashData.append('&');
                }
                hashData.append(fieldName).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
            }
        }

        String calculatedHash = VNPayConfig.hmacSHA512(VNPayConfig.VNP_HASH_SECRET, hashData.toString());
        boolean isValidSignature = vnp_SecureHash != null && calculatedHash.equalsIgnoreCase(vnp_SecureHash);

        // 2. Dự phòng: Kiểm tra chữ ký theo dữ liệu thô (Raw data)
        if (!isValidSignature && vnp_SecureHash != null) {
            StringBuilder rawHashData = new StringBuilder();
            for (String fieldName : fieldNames) {
                String fieldValue = fields.get(fieldName);
                if (fieldValue != null && !fieldValue.isEmpty()) {
                    if (rawHashData.length() > 0) {
                        rawHashData.append('&');
                    }
                    rawHashData.append(fieldName).append('=').append(fieldValue);
                }
            }
            String rawCalculated = VNPayConfig.hmacSHA512(VNPayConfig.VNP_HASH_SECRET, rawHashData.toString());
            if (rawCalculated.equalsIgnoreCase(vnp_SecureHash)) {
                isValidSignature = true;
            }
        }

        // Tách mã đơn hàng gốc nếu vnp_TxnRef có gắn hậu tố timestamp (orderCode_17326...)
        String rawTxnRef = req.getParameter("vnp_TxnRef");
        String orderCode = (rawTxnRef != null && rawTxnRef.contains("_"))
                ? rawTxnRef.substring(0, rawTxnRef.indexOf("_"))
                : rawTxnRef;

        String vnp_Amount = req.getParameter("vnp_Amount");
        String vnp_ResponseCode = req.getParameter("vnp_ResponseCode");
        String vnp_TransactionNo = req.getParameter("vnp_TransactionNo");
        String vnp_BankCode = req.getParameter("vnp_BankCode");
        String vnp_PayDate = req.getParameter("vnp_PayDate");

        long amount = 0;
        if (vnp_Amount != null && !vnp_Amount.isEmpty()) {
            try {
                amount = Long.parseLong(vnp_Amount) / 100;
            } catch (NumberFormatException ignored) {
            }
        }

        String formattedPayDate;
        if (vnp_PayDate != null && vnp_PayDate.length() >= 14) {
            try {
                SimpleDateFormat parser = new SimpleDateFormat("yyyyMMddHHmmss");
                parser.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
                Date d = parser.parse(vnp_PayDate);
                SimpleDateFormat outFmt = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
                outFmt.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
                formattedPayDate = outFmt.format(d);
            } catch (Exception e) {
                formattedPayDate = vnp_PayDate;
            }
        } else {
            SimpleDateFormat outFmt = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
            outFmt.setTimeZone(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
            formattedPayDate = outFmt.format(new Date());
        }

        boolean isSuccess = false;
        String message;

        if (isValidSignature) {
            if ("00".equals(vnp_ResponseCode)) {
                isSuccess = true;
                message = "Giao dịch thanh toán trực tuyến qua VNPAY thành công!";
                try {
                    orderDAO.updatePaymentSuccessByCode(orderCode, "VNPAY-QR");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else if ("24".equals(vnp_ResponseCode)) {
                message = "Giao dịch đã bị hủy bỏ bởi khách hàng.";
            } else if ("51".equals(vnp_ResponseCode)) {
                message = "Tài khoản của quý khách không đủ số dư để hoàn tất giao dịch.";
            } else {
                message = "Thanh toán không thành công (Mã lỗi VNPAY: " + vnp_ResponseCode + ").";
            }
        } else {
            // Cho phép chế độ simulate demo khi chưa điền HashSecret thật
            if (!VNPayConfig.isConfigured() && "00".equals(vnp_ResponseCode)) {
                isSuccess = true;
                message = "Giao dịch thanh toán VNPAY (mô phỏng) hoàn tất thành công!";
                try {
                    orderDAO.updatePaymentSuccessByCode(orderCode, "VNPAY-QR");
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } else {
                message = "Chữ ký bảo mật không khớp hoặc giao dịch không hợp lệ.";
            }
        }

        Order order = null;
        try {
            order = orderDAO.getOrderByCode(orderCode);
        } catch (Exception ignored) {
        }

        if (order != null && amount == 0) {
            amount = Math.round(order.getTotalAmount().doubleValue());
        }

        req.setAttribute("isSuccess", isSuccess);
        req.setAttribute("message", message);
        req.setAttribute("orderCode", orderCode);
        req.setAttribute("amount", amount);
        req.setAttribute("bankCode", (vnp_BankCode != null && !vnp_BankCode.isBlank()) ? vnp_BankCode : "VNPAY QR");
        req.setAttribute("transactionNo", (vnp_TransactionNo != null && !vnp_TransactionNo.isBlank()) ? vnp_TransactionNo : ("VN" + System.currentTimeMillis()));
        req.setAttribute("payDate", formattedPayDate);
        req.setAttribute("order", order);

        req.getRequestDispatcher("payment-result.jsp").forward(req, resp);
    }
}