// 왼쪽 메뉴. 펼친 메뉴의 li에 mm-active를 붙이고, 하위 목록의 표시는 sb-admin-2.css에서 한다
function fn_openMenu(item, open) {
    item.classList.toggle("mm-active", open);
    item.querySelector(":scope > a").setAttribute("aria-expanded", open);
}

// 현재 화면의 메뉴를 활성화하고 상위 메뉴를 펼친다. 본문이 바뀔 때마다 호출한다 (module.js)
// 주소에 검색 조건이 붙어 있으므로 메뉴의 조건이 모두 들어 있으면 같은 화면으로 보고, 조건이 가장 많이 맞는 메뉴를 고른다
function fn_activeMenu() {
    const menu = document.getElementById("side-menu");
    let found = null, max = -1;
    const query = new URLSearchParams(location.search);
    menu.querySelectorAll("a").forEach(function(link) {
        link.classList.remove("active");
        const url = new URL(link.href), params = Array.from(url.searchParams);
        if (link.getAttribute("href") === "#" || url.pathname !== location.pathname || params.length <= max) return;
        if (!params.every(function(param) { return query.get(param[0]) === param[1]; })) return;
        found = link;
        max = params.length;
    });
    if (!found) return;
    found.classList.add("active");
    for (let item = found.closest("li"); item; item = item.parentNode.closest("li")) {
        if (item.querySelector(":scope > ul")) fn_openMenu(item, true);
    }
}

document.addEventListener("DOMContentLoaded", function() {
    const menu = document.getElementById("side-menu");
    if (!menu) return;
    fn_activeMenu();

    // 주소가 없는 메뉴
    menu.querySelectorAll("a[href='#']").forEach(function(link) {
        link.addEventListener("click", function(event) { event.preventDefault(); });
    });

    // 하위 목록이 있는 메뉴를 누르면 펼치거나 접는다. 같은 단계의 다른 메뉴는 접는다
    menu.querySelectorAll("li > ul").forEach(function(list) {
        const item = list.parentNode;
        fn_openMenu(item, item.classList.contains("mm-active"));
        item.querySelector(":scope > a").addEventListener("click", function() {
            const open = !item.classList.contains("mm-active");
            Array.from(item.parentNode.children).forEach(function(other) {
                if (other !== item && other.querySelector(":scope > ul")) fn_openMenu(other, false);
            });
            fn_openMenu(item, open);
        });
    });
});
