// Điều hướng Admin: giữ nguyên route MVC, chỉ xử lý trạng thái sidebar.
document.addEventListener("DOMContentLoaded", () => {
    const sidebar = document.getElementById("adminSidebar");
    const toggle = document.getElementById("sidebarToggle");
    const overlay = document.getElementById("sidebarOverlay");
    if (!sidebar || !toggle || !overlay) return;

    const mobile = window.matchMedia("(max-width: 991px)");
    let returnFocus = null;
    const isOpen = () => sidebar.classList.contains("open");
    const closeSidebar = (restoreFocus = true) => {
        const wasOpen = isOpen();
        sidebar.classList.remove("open");
        overlay.classList.remove("show");
        toggle.setAttribute("aria-expanded", "false");
        toggle.setAttribute("aria-label", "Mở menu quản trị");
        document.body.classList.remove("ti-sidebar-open");
        if (wasOpen && restoreFocus && mobile.matches) (returnFocus || toggle).focus();
    };
    const openSidebar = () => {
        if (!mobile.matches) return;
        returnFocus = document.activeElement;
        sidebar.classList.add("open");
        overlay.classList.add("show");
        toggle.setAttribute("aria-expanded", "true");
        toggle.setAttribute("aria-label", "Đóng menu quản trị");
        document.body.classList.add("ti-sidebar-open");
        const target = sidebar.querySelector('a[aria-current="page"]') || sidebar.querySelector("a[href]");
        (target || sidebar).focus();
    };
    toggle.addEventListener("click", () => isOpen() ? closeSidebar() : openSidebar());
    overlay.addEventListener("click", () => closeSidebar());
    document.addEventListener("keydown", event => {
        if (!isOpen() || !mobile.matches) return;
        if (event.key === "Escape") { event.preventDefault(); closeSidebar(); return; }
        if (event.key !== "Tab") return;
        const links = [...sidebar.querySelectorAll('a[href]:not([tabindex="-1"])')];
        if (!links.length) return;
        if (event.shiftKey && document.activeElement === links[0]) {
            event.preventDefault(); links[links.length - 1].focus();
        } else if (!event.shiftKey && document.activeElement === links[links.length - 1]) {
            event.preventDefault(); links[0].focus();
        }
    });
    sidebar.querySelectorAll("a[href]").forEach(a => a.addEventListener("click", () => closeSidebar(false)));
    mobile.addEventListener("change", () => closeSidebar(false));
});
