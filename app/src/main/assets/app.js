console.log("STOK TAKİP PROGRAMI başladı");

const KEY = "alfa_market_products_v1";

let products = load();
let scanBusy = false;
let scanPurpose = "add";

const $ = id => document.getElementById(id);

// Ürünleri yükle
function load() {
    try {
        const data = JSON.parse(localStorage.getItem(KEY) || "[]");
        return Array.isArray(data) ? data : [];
    } catch (e) {
        return [];
    }
}

// Ürünleri kaydet
function save() {
    localStorage.setItem(KEY, JSON.stringify(products));
    render();
}

// Para biçimi
function money(v) {
    return (Number(v) || 0).toLocaleString("tr-TR", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    }) + " TL";
}

// Ekran değiştirme
function show(which) {
    ["productsView", "addView", "backupView", "scanView"].forEach(id => {
        const el = $(id);
        if (el) el.classList.toggle("hidden", id !== which);
    });

    $("tabProducts").className =
        which === "productsView" ? "" : "secondary";

    $("tabAdd").className =
        which === "addView" ? "" : "secondary";

    $("tabBackup").className =
        which === "backupView" ? "" : "secondary";
}

// Android geri tuşu
function handleAndroidBack() {
    if (!$("scanView").classList.contains("hidden")) {
        show(scanPurpose === "find" ? "productsView" : "addView");
        return true;
    }

    if (!$("addView").classList.contains("hidden")) {
        clearForm();
        show("productsView");
        return true;
    }

    if (!$("backupView").classList.contains("hidden")) {
        show("productsView");
        return true;
    }

    return false;
}

// Ürünleri listele
function render() {
    const search = $("search");
    const q = search
        ? search.value.trim().toLocaleLowerCase("tr-TR")
        : "";

    const filtered = products.filter(p =>
        ((p.name || "") + " " + (p.barcode || ""))
            .toLocaleLowerCase("tr-TR").includes(q)
    );

    $("productCount").textContent = products.length;

    $("lowCount").textContent = products.filter(p =>
        Number(p.qty) <= Number(p.min)
    ).length;

    const list = $("productList");

    if (!filtered.length) {
        list.textContent = products.length
            ? "Aramanıza uygun ürün bulunamadı."
            : "Henüz ürün eklenmedi.";
        return;
    }

    list.innerHTML = "";

    filtered.forEach((p, index) => {
        const el = document.createElement("div");
        el.className = "product";

        // İki farklı renk
        el.style.background = index % 2 === 0
            ? "#eaf2fc"
            : "#ffffff";

        const info = document.createElement("div");

        const title = document.createElement("strong");
        title.textContent = p.name || "İsimsiz ürün";

        const sub = document.createElement("small");
        sub.textContent =
            (p.barcode || "Barkod yok") +
            " · Satış: " + money(p.sell);

        info.append(title, sub);

        const right = document.createElement("div");
        right.style.textAlign = "right";

        const stock = document.createElement("div");
        stock.className =
            "stock" +
            (Number(p.qty) <= Number(p.min) ? " low" : "");

        stock.textContent = "Stok: " + p.qty;

        const controls = document.createElement("div");
        controls.style.display = "flex";
        controls.style.flexWrap = "wrap";
        controls.style.gap = "5px";
        controls.style.marginTop = "6px";

        const entry = document.createElement("button");
        entry.className = "secondary";
        entry.textContent = "+ Giriş";
        entry.style.padding = "7px 9px";
        entry.onclick = () => changeStock(p.id, 1);

        const exit = document.createElement("button");
        exit.className = "secondary";
        exit.textContent = "− Çıkış";
        exit.style.padding = "7px 9px";
        exit.onclick = () => changeStock(p.id, -1);

        const edit = document.createElement("button");
        edit.className = "secondary";
        edit.textContent = "Düzenle";
        edit.style.padding = "7px 9px";
        edit.onclick = () => editProduct(p.id);

        const del = document.createElement("button");
        del.className = "secondary";
        del.textContent = "Sil";
        del.style.padding = "7px 9px";
        del.onclick = () => deleteProduct(p.id);

        controls.append(entry, exit, edit, del);
        right.append(stock, controls);
        el.append(info, right);
        list.append(el);
    });
}

// Ürün sil
function deleteProduct(id) {
    const p = products.find(x => x.id === id);
    if (!p) return;

    if (!confirm(
        '"' + p.name + '" ürününü silmek istiyor musunuz?'
    )) {
        return;
    }

    products = products.filter(x => x.id !== id);
    save();

    alert("Ürün silindi.");
}

// Stok giriş ve çıkış
function changeStock(id, direction) {
    const p = products.find(x => x.id === id);
    if (!p) return;

    const label = direction > 0
        ? "Stok giriş miktarı"
        : "Stok çıkış miktarı";

    const raw = prompt(label + " (adet):", "1");

    if (raw === null) return;

    const amount = Number(raw);

    if (!Number.isInteger(amount) || amount <= 0) {
        alert("Lütfen 1 veya daha büyük tam sayı girin.");
        return;
    }

    if (direction < 0 && amount > Number(p.qty)) {
        alert("Stokta bu kadar ürün yok.");
        return;
    }

    p.qty = Number(p.qty) + direction * amount;
    save();
}

// Ürün formunu temizle
function clearForm() {
    ["editId", "name", "barcode", "buy", "sell", "qty"].forEach(id => {
        $(id).value = "";
    });

    $("min").value = "5";
    $("formTitle").textContent = "Yeni ürün ekle";
}

// Yalnızca barkodu temizle
function clearBarcode() {
    $("barcode").value = "";
    $("barcode").focus();
}

// Barkoda göre ürün bul
function findProductByBarcode(value) {
    const barcode = String(value || "").trim();

    if (!barcode) return null;

    return products.find(p =>
        String(p.barcode || "").trim() === barcode
    ) || null;
}

// Ürün düzenle
function editProduct(id) {
    const p = products.find(x => x.id === id);
    if (!p) return;

    $("editId").value = p.id;
    $("name").value = p.name || "";
    $("barcode").value = p.barcode || "";
    $("buy").value = p.buy ?? 0;
    $("sell").value = p.sell ?? 0;
    $("qty").value = p.qty ?? 0;
    $("min").value = p.min ?? 5;

    $("formTitle").textContent = "Ürünü düzenle";
    show("addView");
}

// Barkod sonucunu işle
function processBarcode(value, purpose) {
    const barcode = String(value || "").trim();

    if (!barcode) return;

    const existing = findProductByBarcode(barcode);

    // Kayıtlı ürün bulundu
    if (existing) {
        editProduct(existing.id);
        alert("Kayıtlı ürün bulundu: " + existing.name);
        return;
    }

    // Ürün listesinde arama yapılıyorsa
    if (purpose === "find") {
        show("productsView");
        alert("Bu barkodla kayıtlı ürün bulunamadı.");
        return;
    }

    // Yeni ürün ekleme ekranına barkodu aktar
    clearForm();

    $("barcode").value = barcode;
    $("formTitle").textContent = "Yeni ürün ekle";

    show("addView");

    $("name").focus();

    alert("Bu barkod kayıtlı değil. Yeni ürün bilgilerini girebilirsiniz.");
}

// Ürün kaydet
$("saveProduct").onclick = () => {
    const name = $("name").value.trim();
    const barcode = $("barcode").value.trim();
    const id = $("editId").value;

    if (!name) {
        alert("Ürün adını yazın.");
        return;
    }

    if (barcode && products.some(p =>
        String(p.barcode || "").trim() === barcode &&
        String(p.id) !== String(id)
    )) {
        alert("Bu barkod başka bir üründe kayıtlı.");
        return;
    }

    const item = {
        id: id || String(Date.now()) + "_" +
            Math.random().toString(16).slice(2),
        name,
        barcode,
        buy: Number($("buy").value) || 0,
        sell: Number($("sell").value) || 0,
        qty: Math.max(0, Number($("qty").value) || 0),
        min: Math.max(0, Number($("min").value) || 0)
    };

    if (id) {
        products = products.map(p =>
            String(p.id) === String(id) ? item : p
        );
    } else {
        products.push(item);
    }

    save();
    clearForm();
    show("productsView");

    alert("Ürün kaydedildi.");
};

// Temizle
$("cancelEdit").onclick = () => {
    clearForm();
    show("addView");
};

// Arama
$("search").addEventListener("input", render);

// Sekmeler
$("tabProducts").onclick = () => {
    show("productsView");
    render();
};

$("tabAdd").onclick = () => {
    clearForm();
    show("addView");
};

$("tabBackup").onclick = () => show("backupView");

// Yedek dışa aktar
$("exportBtn").onclick = () => {
    const data = {
        app: "STOK TAKİP PROGRAMI",
        version: 1,
        createdAt: new Date().toISOString(),
        products
    };

    const name =
        "stok-takip-yedek-" +
        new Date().toISOString().slice(0, 10) + ".json";

    if (window.Android && window.Android.saveFile) {
        window.Android.saveFile(
            JSON.stringify(data, null, 2),
            name
        );

        $("backupStatus").textContent = "Yedek kaydediliyor...";
    } else {
        const blob = new Blob(
            [JSON.stringify(data, null, 2)],
            { type: "application/json" }
        );

        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");

        a.href = url;
        a.download = name;
        a.click();

        setTimeout(() => URL.revokeObjectURL(url), 1000);

        $("backupStatus").textContent =
            "Yedek dosyası indirildi.";
    }
};

// Yedek içe aktar
$("importBtn").onclick = () => {
    $("fileInput").click();
};

$("fileInput").onchange = async e => {
    const file = e.target.files && e.target.files[0];

    if (!file) return;

    try {
        const data = JSON.parse(await file.text());
        const arr = Array.isArray(data) ? data : data.products;

        if (!Array.isArray(arr)) {
            throw new Error("Ürün listesi bulunamadı.");
        }

        const valid = arr.every(p =>
            p &&
            typeof p.name === "string" &&
            p.name.trim() !== "" &&
            p.id !== undefined &&
            Number.isFinite(Number(p.qty)) &&
            Number.isFinite(Number(p.min))
        );

        if (!valid) {
            throw new Error(
                "Yedek dosyasındaki ürün bilgileri hatalı."
            );
        }

        if (!confirm(
            "Bu yedek mevcut ürün listesinin yerine yüklensin mi?\n\n" +
            "Mevcut ürün sayısı: " + products.length +
            "\nYedekteki ürün sayısı: " + arr.length
        )) {
            return;
        }

        const oldProducts = products;
        products = arr;

        try {
            save();
        } catch (saveError) {
            products = oldProducts;
            render();
            throw saveError;
        }

        $("backupStatus").textContent =
            "Yedek başarıyla yüklendi. Ürün sayısı: " +
            products.length;

        show("productsView");
        alert("Yedek başarıyla geri yüklendi.");

    } catch (err) {
        alert("Yedek yüklenemedi: " + err.message);
    } finally {
        e.target.value = "";
    }
};

// Barkod okuyucuyu aç
function openBarcodeScanner(purpose) {
    scanPurpose = purpose;
    scanBusy = false;

    show("scanView");

    $("scanStatus").textContent =
        "Barkod okuyucu açılıyor...";

    if (window.Android && window.Android.startBarcodeScan) {
        window.Android.startBarcodeScan();
    } else {
        $("scanStatus").textContent =
            "Android barkod okuyucu bulunamadı.";
    }
}

// Ürün ekleme ekranından barkod okut
$("scanOpen").onclick = () => {
    openBarcodeScanner("add");
};

// Ürün listesinden barkodla bul
$("scanFind").onclick = () => {
    openBarcodeScanner("find");
};

// Barkod ekranından vazgeç
$("scanStop").onclick = () => {
    show(scanPurpose === "find" ? "productsView" : "addView");
};

// Barkodu temizle
$("clearBarcode").onclick = clearBarcode;

// Android tarafından başarılı barkod sonucu gönderilir
window.onNativeBarcodeResult = function(value) {
    if (!value) return;

    scanBusy = false;

    $("scanStatus").textContent =
        "Barkod okundu: " + value;

    processBarcode(value, scanPurpose);
};

// Android barkod okuyucu iptal edilirse
window.onNativeBarcodeCancelled = function() {
    scanBusy = false;

    show(scanPurpose === "find" ? "productsView" : "addView");
};

// Servis çalışanı
if ("serviceWorker" in navigator &&
    location.protocol.startsWith("http")) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
}

// İlk açılış
render();

console.log("STOK TAKİP PROGRAMI hazır");