<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="dao.ProductDAO" %>
<%@ page import="dao.ProductDAO.CategoryStat" %>
<%@ page import="dao.ShopDAO" %>
<%@ page import="dao.CustomOrderDAO" %>
<%@ page import="model.Product" %>
<%@ page import="model.Shop" %>
<%@ page import="java.util.List" %>
<%
    ProductDAO homeProductDAO = new ProductDAO();
    ShopDAO homeShopDAO = new ShopDAO();
    CustomOrderDAO homeOrderDAO = new CustomOrderDAO();

    List<CategoryStat> categories = homeProductDAO.getAllCategoriesWithCount();
    int totalProductsCount = homeProductDAO.getTotalActiveProductsCount();
    List<Shop> allShops = homeShopDAO.getAllShops();
    List<Shop> workshopShops = homeShopDAO.searchShops(null, "workshop", null, "rating");
    int totalOrdersCount = homeOrderDAO.countOrdersByStatus("ALL", false);

    List<Product> bestSellingList = homeProductDAO.filterProducts(
            null, null, null, null, null, null, null, null, null, false, false, null, "best_selling"
    );
    List<Product> topProducts = bestSellingList.size() > 12 ? bestSellingList.subList(0, 12) : bestSellingList;
    List<Shop> featuredWorkshops = workshopShops.size() > 8 ? workshopShops.subList(0, 8) : workshopShops;

    String[] circleColors = {"blue", "orange", "yellow", "green", "purple", "gray"};
%>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>KeebHub - Sàn thương mại điện tử bàn phím cơ custom</title>
    <link rel="stylesheet" href="assets/css/style.css">
</head>
<body>

<jsp:include page="includes/header.jsp" />

<main class="container home-page">
    <div class="hero-top-grid">
        <aside class="sidebar-categories">
            <ul class="sidebar-list">
                <% for (int i = 0; i < categories.size(); i++) {
                    CategoryStat cs = categories.get(i);
                %>
                <li class="<%= i == 0 ? "active" : "" %>">
                    <a href="category?cat=<%= cs.getId() %>">
                        <span class="icon"><%= cs.getIcon() %></span>
                        <%= cs.getName() %>
                        <span class="count"><%= cs.getProductCount() %></span>
                    </a>
                </li>
                <% } %>
                <li>
                    <a href="shops">
                        <span class="icon">🏪</span> Hệ thống Gian hàng
                        <span class="count"><%= allShops.size() %></span>
                    </a>
                </li>
                <li>
                    <a href="shops?type=workshop">
                        <span class="icon">🛠️</span> Xưởng nhận Build
                        <span class="count"><%= workshopShops.size() %></span>
                    </a>
                </li>
                <li class="highlight">
                    <a href="custom-builder">
                        <span class="icon">⚙️</span> Custom Builder
                        <span class="count">5 bước</span>
                    </a>
                </li>
            </ul>
        </aside>

        <div class="main-banner">
            <div class="banner-text">
                <p class="subtitle">Sàn bàn phím custom số 1 Việt Nam</p>
                <h2>Tự build bàn phím<br>đúng gu của bạn</h2>
                <p class="desc">Chọn kit, switch, keycap và gói gia công trong một luồng duy nhất. Hệ thống tự kiểm tra tương thích trước khi bạn đặt hàng.</p>
                <div class="banner-buttons">
                    <a href="custom-builder" class="btn btn-orange">⚙️ Bắt đầu build ngay</a>
                    <a href="product-detail?id=1" class="btn btn-white">Xem build mẫu</a>
                </div>
                <div class="banner-stats">
                    <div class="stat-item"><strong><%= totalProductsCount %></strong><span>Sản phẩm trong DB</span></div>
                    <div class="stat-item"><strong><%= allShops.size() %></strong><span>Gian hàng & Xưởng</span></div>
                    <div class="stat-item"><strong><%= totalOrdersCount %></strong><span>Đơn trên hệ thống</span></div>
                </div>
            </div>
            <div class="banner-keeb-graphic">
                <div class="keeb-mockup">
                    <div class="keeb-row">
                        <span class="k-key accent"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key accent"></span>
                    </div>
                    <div class="keeb-row">
                        <span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key accent"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span>
                    </div>
                    <div class="keeb-row">
                        <span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key accent"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span>
                    </div>
                    <div class="keeb-row">
                        <span class="k-key"></span><span class="k-key"></span><span class="k-key space accent"></span><span class="k-key"></span><span class="k-key"></span><span class="k-key"></span>
                    </div>
                </div>
            </div>
        </div>

        <div class="side-banners">
            <div class="small-banner group-buy-banner">
                <h4>Keycap Cao Cấp<br>GMK Olivia++</h4>
                <p>Hàng chính hãng Đức tại Keycap Đông Nam</p>
                <a href="product-detail?id=3" class="link-arrow">Xem chi tiết →</a>
            </div>
            <div class="small-banner service-banner">
                <h4>Gói Full Lube + Tune<br>chỉ 750.000đ</h4>
                <p>Xưởng SwitchHouse thẩm định, BH 6 tháng</p>
                <a href="product-detail?id=94" class="link-arrow green">Đặt dịch vụ →</a>
            </div>
        </div>
    </div>

    <div class="trust-bar">
        <div class="trust-item">
            <div class="trust-icon orange-bg">🚚</div>
            <div>
                <strong>Miễn phí vận chuyển</strong>
                <p>Đơn từ 500.000đ</p>
            </div>
        </div>
        <div class="trust-item">
            <div class="trust-icon red-bg">🛡️</div>
            <div>
                <strong>Bảo hành 12 tháng</strong>
                <p>Đổi mới trong 7 ngày</p>
            </div>
        </div>
        <div class="trust-item">
            <div class="trust-icon yellow-bg">🔒</div>
            <div>
                <strong>Thanh toán an toàn</strong>
                <p>Sàn giữ tiền tới khi nhận hàng</p>
            </div>
        </div>
        <div class="trust-item">
            <div class="trust-icon blue-bg">🛠️</div>
            <div>
                <strong>Xưởng gia công thẩm định</strong>
                <p><%= workshopShops.size() %> xưởng chuyên nghiệp</p>
            </div>
        </div>
    </div>

    <section class="home-section">
        <div class="section-head">
            <h3>Danh mục nổi bật</h3>
            <a href="category" class="view-all-link">Xem tất cả (<%= totalProductsCount %> sản phẩm) →</a>
        </div>
        <div class="featured-cat-grid">
            <% for (int i = 0; i < categories.size(); i++) {
                CategoryStat cs = categories.get(i);
                String colorCls = circleColors[i % circleColors.length];
            %>
            <a href="category?cat=<%= cs.getId() %>" class="cat-box">
                <div class="cat-icon-circle <%= colorCls %>"><%= cs.getIcon() %></div>
                <strong><%= cs.getName() %></strong>
                <span><%= cs.getProductCount() %> sản phẩm</span>
            </a>
            <% } %>
        </div>
    </section>

    <section class="builder-promo-box">
        <div class="builder-promo-left">
            <span class="tag-exclusive">Tính năng độc quyền</span>
            <h3>Custom Builder — ráp phím<br>không sợ lệch linh kiện</h3>
            <p>Mỗi lựa chọn được đối chiếu tức thì với cơ sở dữ liệu tương thích: chân switch, kiểu mount stabilizer, profile keycap, độ dày plate. Sai một chi tiết là hệ thống báo ngay, kèm gợi ý thay thế.</p>
            <div class="builder-steps-pills">
                <span>1 · <strong>Kit</strong></span>
                <span>2 · <strong>Switch</strong></span>
                <span>3 · <strong>Keycap</strong></span>
                <span>4 · <strong>Gia công</strong></span>
                <span>5 · <strong>Xem lại</strong></span>
            </div>
            <div class="builder-promo-actions">
                <a href="custom-builder" class="btn btn-blue">Mở Custom Builder</a>
                <a href="category?custom=1" class="btn btn-outline-gray">Xem linh kiện hỗ trợ Custom</a>
            </div>
        </div>
        <div class="builder-promo-right">
            <div class="mini-build-card">
                <div class="mini-build-head">
                    <strong>Cấu hình mẫu #1</strong>
                    <span class="compat-ok">✓ Tương thích</span>
                </div>
                <ul class="mini-build-list">
                    <li><span>Kit · Tofu60 2.0</span><strong>2.690.000đ</strong></li>
                    <li><span>Switch · Oil King ×70</span><strong>890.000đ</strong></li>
                    <li><span>Keycap · GMK Olivia</span><strong>4.150.000đ</strong></li>
                    <li><span>Stab · Durock V2</span><strong>420.000đ</strong></li>
                    <li><span>Gia công · Full lube</span><strong>750.000đ</strong></li>
                </ul>
                <div class="mini-build-total">
                    <span>Tổng cộng</span>
                    <strong class="total-orange">8.900.000đ</strong>
                </div>
                <div class="mini-build-hold">
                    🔒 Đã giữ chỗ tồn kho · còn <strong id="homeHoldTimer">14:22</strong>
                </div>
            </div>
        </div>
    </section>

    <div class="flash-sale-banner">
        <div>
            <span class="fs-subtitle">FLASH SALE ĐANG DIỄN RA</span>
            <h3>Ưu đãi giảm giá linh kiện Switch, Keycap & Kit nhôm CNC</h3>
        </div>
        <div class="fs-right">
            <span class="fs-label">Kết thúc sau</span>
            <div class="fs-timer">
                <span id="fsHours">04</span> <span id="fsMinutes">12</span> <span id="fsSeconds">38</span>
            </div>
            <a href="category?sort=popular" class="btn btn-white-orange">Xem deal ngay</a>
        </div>
    </div>

    <section class="home-section">
        <div class="section-head">
            <h3>Sản phẩm bán chạy nhất</h3>
            <a href="category?sort=best_selling" class="view-all-link">Xem tất cả <%= totalProductsCount %> sản phẩm →</a>
        </div>
        <div class="product-grid-6">
            <% for (Product p : topProducts) { %>
            <a href="product-detail?id=<%= p.getId() %>" class="p-card">
                <% if (p.getBadge() != null && !p.getBadge().isEmpty()) { %>
                <span class="p-badge <%= p.getBadge().contains("%") ? "discount" : "new" %>"><%= p.getBadge() %></span>
                <% } %>
                <span class="p-wish">♡</span>
                <div class="p-thumb">
                    <% if (p.getCategoryId() == 1) { %>
                    <div class="illus-kit"></div>
                    <% } else if (p.getCategoryId() == 2) { %>
                    <div class="illus-switch yellow"></div>
                    <% } else if (p.getCategoryId() == 3) { %>
                    <div class="illus-keycap"></div>
                    <% } else { %>
                    <div class="illus-switch purple"></div>
                    <% } %>
                </div>
                <div class="p-Shop"><span class="dot-green"></span> <%= p.getShopName() %></div>
                <h4 class="p-name"><%= p.getName() %></h4>
                <div class="p-price">
                    <%= p.getFormattedPrice() %>
                    <% if (p.getOldPrice() > 0) { %>
                    <del><%= p.getFormattedOldPrice() %></del>
                    <% } %>
                </div>
                <div class="p-meta">
                    <span class="stars">★★★★★ <%= p.getRatingAvg() %></span>
                    <span>Đã bán <%= p.getFormattedSoldCount() %></span>
                </div>
            </a>
            <% } %>
        </div>
    </section>

    <section class="home-section">
        <div class="section-head">
            <h3>Xưởng gia công & Gian hàng tiêu biểu</h3>
            <a href="shops" class="view-all-link">Xem toàn bộ <%= allShops.size() %> gian hàng →</a>
        </div>
        <div class="shop-cards-grid">
            <% for (Shop s : featuredWorkshops) { %>
            <a href="shop?id=<%= s.getId() %>" class="shop-mini-card">
                <div class="shop-avatar" style="background:<%= s.getAvatarColor() %>;"><%= s.getAvatarText() %></div>
                <div class="shop-mini-info">
                    <strong><%= s.getShopName() %></strong>
                    <p>★ <%= s.getRatingAvg() %> · <%= s.getFormattedFollowers() %> theo dõi · <%= s.getProductCount() %> SP</p>
                    <div class="shop-badges">
                        <% if (s.isVerified()) { %>
                        <span class="s-badge verified">Đã xác minh</span>
                        <% } %>
                        <% if (s.isWorkshop()) { %>
                        <span class="s-badge workshop">Xưởng gia công</span>
                        <% } %>
                    </div>
                </div>
            </a>
            <% } %>
        </div>
    </section>

    <!-- Nút nổi gọi Chatbot AI -->
    <button id="aiChatToggleBtn" onclick="toggleAiChat()" style="position:fixed;bottom:30px;right:30px;background:linear-gradient(135deg, #1E40AF 0%, #3B82F6 100%);color:#fff;border:none;padding:14px;border-radius:50%;box-shadow:0 10px 25px rgba(37,99,235,0.4);cursor:pointer;z-index:9999;width:60px;height:60px;display:flex;align-items:center;justify-content:center;font-size:24px;transition:transform 0.2s;">
        ✨
    </button>

    <!-- Khung Chatbot -->
    <div id="aiChatWindow" style="display:none;position:fixed;bottom:100px;right:30px;width:380px;height:550px;background:#fff;border-radius:16px;box-shadow:0 15px 40px rgba(0,0,0,0.15);z-index:9999;flex-direction:column;overflow:hidden;border:1px solid #E2E8F0;">
        <div style="background:linear-gradient(135deg, #1E40AF 0%, #3B82F6 100%);color:#fff;padding:16px;display:flex;justify-content:space-between;align-items:center;">
            <div style="display:flex;align-items:center;gap:10px;">
                <div style="width:36px;height:36px;background:#fff;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:18px;">🤖</div>
                <div>
                    <strong style="display:block;font-size:15px;line-height:1.2;">KeebHub AI</strong>
                    <span style="font-size:11px;opacity:0.8;">Trợ lý tư vấn phím cơ trực tuyến</span>
                </div>
            </div>
            <button onclick="toggleAiChat()" style="background:none;border:none;color:#fff;font-size:20px;cursor:pointer;">✕</button>
        </div>

        <div id="aiChatMessages" style="flex:1;padding:16px;overflow-y:auto;background:#F8FAFC;display:flex;flex-direction:column;gap:12px;font-size:14px;">
            <div style="display:flex;gap:8px;">
                <div style="width:28px;height:28px;background:#DBEAFE;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:14px;flex-shrink:0;">🤖</div>
                <div style="background:#fff;padding:12px;border-radius:0 12px 12px 12px;border:1px solid #E2E8F0;color:#1E293B;max-width:85%;line-height:1.5;">
                    Chào bạn! Mình là AI của KeebHub. Bạn cần giải thích thuật ngữ (Linear, Tactile, Gasket...) hay cần tư vấn cấu hình bàn phím với ngân sách bao nhiêu?
                </div>
            </div>
        </div>

        <form id="aiChatForm" style="display:flex;padding:12px;background:#fff;border-top:1px solid #E2E8F0;gap:8px;">
            <input type="text" id="aiChatInput" placeholder="Nhập câu hỏi của bạn..." autocomplete="off" required
                   style="flex:1;padding:10px 14px;border:1px solid #CBD5E1;border-radius:20px;outline:none;font-family:inherit;">
            <button type="submit" id="aiChatSendBtn" style="background:#3B82F6;color:#fff;border:none;width:40px;height:40px;border-radius:50%;display:flex;align-items:center;justify-content:center;cursor:pointer;">
                ➤
            </button>
        </form>
    </div>
</main>

<jsp:include page="includes/footer.jsp" />

<script>
    // Đồng hồ đếm ngược Flash Sale và Giữ chỗ
    document.addEventListener("DOMContentLoaded", function() {
        let fsTotalSec = 4 * 3600 + 12 * 60 + 38;
        const hEl = document.getElementById("fsHours");
        const mEl = document.getElementById("fsMinutes");
        const sEl = document.getElementById("fsSeconds");
        let holdTotalSec = 14 * 60 + 22;
        const holdEl = document.getElementById("homeHoldTimer");

        setInterval(function() {
            if (fsTotalSec > 0) {
                fsTotalSec--;
                if (hEl) hEl.textContent = String(Math.floor(fsTotalSec / 3600)).padStart(2, '0');
                if (mEl) mEl.textContent = String(Math.floor((fsTotalSec % 3600) / 60)).padStart(2, '0');
                if (sEl) sEl.textContent = String(fsTotalSec % 60).padStart(2, '0');
            }
            if (holdTotalSec > 0) {
                holdTotalSec--;
                if (holdEl) holdEl.textContent = String(Math.floor(holdTotalSec / 60)).padStart(2, '0') + ":" + String(holdTotalSec % 60).padStart(2, '0');
            }
        }, 1000);
    });

    // --- LOGIC CHATBOT AI ---
    function toggleAiChat() {
        const win = document.getElementById('aiChatWindow');
        win.style.display = (win.style.display === 'none' || win.style.display === '') ? 'flex' : 'none';
    }

    function appendMessage(text, isUser, isHtml = false) {
        const msgContainer = document.getElementById('aiChatMessages');
        const wrapper = document.createElement('div');
        wrapper.style.display = 'flex';
        wrapper.style.gap = '8px';
        wrapper.style.alignItems = 'flex-start';

        let contentHtml = '';
        if (isUser) {
            wrapper.style.flexDirection = 'row-reverse';
            // Dùng cộng chuỗi thuần túy để tránh lỗi JSP EL
            contentHtml = '<div style="background:#3B82F6;color:#fff;padding:10px 14px;border-radius:12px 0 12px 12px;max-width:85%;line-height:1.5;word-wrap:break-word;">' + text + '</div>';
        } else {
            const safeText = isHtml ? text : text.split('\n').join('<br>');
            const avatar = '<div style="width:28px;height:28px;background:#DBEAFE;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:14px;flex-shrink:0;">🤖</div>';
            const bubble = '<div style="background:#fff;padding:10px 14px;border-radius:0 12px 12px 12px;border:1px solid #E2E8F0;color:#1E293B;max-width:85%;line-height:1.5;word-wrap:break-word;">' + safeText + '</div>';
            contentHtml = avatar + bubble;
        }

        wrapper.innerHTML = contentHtml;
        msgContainer.appendChild(wrapper);
        msgContainer.scrollTop = msgContainer.scrollHeight;
    }

    document.getElementById('aiChatForm').addEventListener('submit', function(e) {
        e.preventDefault();
        const input = document.getElementById('aiChatInput');
        const sendBtn = document.getElementById('aiChatSendBtn');
        const msg = input.value.trim();
        if (!msg) return;

        appendMessage(msg, true);
        input.value = '';
        input.disabled = true;
        sendBtn.disabled = true;

        const loadingId = 'loading-' + Date.now();
        const msgContainer = document.getElementById('aiChatMessages');
        const loadHtml = '<div id="' + loadingId + '" style="display:flex;gap:8px;"><div style="width:28px;height:28px;background:#DBEAFE;border-radius:50%;display:flex;align-items:center;justify-content:center;font-size:14px;flex-shrink:0;">🤖</div><div style="background:#fff;padding:10px 14px;border-radius:0 12px 12px 12px;border:1px solid #E2E8F0;color:#64748B;">Đang suy nghĩ...</div></div>';
        msgContainer.insertAdjacentHTML('beforeend', loadHtml);
        msgContainer.scrollTop = msgContainer.scrollHeight;

        const data = new URLSearchParams();
        data.append('message', msg);

        fetch('<%=request.getContextPath()%>/api/chat', {
            method: 'POST',
            headers: {'Content-Type': 'application/x-www-form-urlencoded'},
            body: data
        })
            .then(res => res.json())
            .then(data => {
                input.disabled = false;
                sendBtn.disabled = false;
                document.getElementById(loadingId).remove();
                input.focus();

                if (data.success) {
                    let replyText = data.reply;
                    replyText = replyText.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>');

                    const comboRegex = /\[COMBO:(\d+),(\d+),(\d+)\]/;
                    const match = replyText.match(comboRegex);

                    if (match) {
                        replyText = replyText.replace(comboRegex, '');
                        const kitId = match[1];
                        const switchId = match[2];
                        const keycapId = match[3];

                        const linkHtml = '<div style="margin-top:10px;padding-top:10px;border-top:1px dashed #CBD5E1;">' +
                            '<a href="<%=request.getContextPath()%>/custom-builder?kitId=' + kitId + '&switchId=' + switchId + '&keycapId=' + keycapId + '" ' +
                            'style="display:block;background:#EA580C;color:#fff;text-align:center;padding:10px;border-radius:8px;text-decoration:none;font-weight:700;">' +
                            '⚙️ Nạp cấu hình này vào Custom Builder</a></div>';

                        appendMessage(replyText + linkHtml, false, true);
                    } else {
                        appendMessage(replyText, false, true);
                    }
                } else {
                    appendMessage(data.reply, false);
                }
            })
            .catch(err => {
                input.disabled = false;
                sendBtn.disabled = false;
                document.getElementById(loadingId).remove();
                appendMessage("Lỗi kết nối hoặc AI phản hồi quá lâu. Hãy thử lại.", false);
            });
    });
</script>
</body>
</html>