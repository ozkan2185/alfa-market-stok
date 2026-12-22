
console.log("Alfa Market JavaScript başladı");

const KEY = "alfa_market_products_v1";

let products = load();
let codeReader = null;
let scanControls = null;
let scanBusy = false;

const $ = id => document.getElementById(id);

function load() {
 try {
  return JSON.parse(localStorage.getItem(KEY) || "[]");
 } catch(e) {
  return [];
 }
}

function save() {
 localStorage.setItem(KEY, JSON.stringify(products));
 render();
}

function money(v) {
 return (Number(v) || 0).toLocaleString("tr-TR", {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2
 }) + " TL";
}

function show(which) {
 ["productsView", "addView", "backupView", "scanView"].forEach(id => {
  $(id).classList.toggle("hidden", id !== which);
 });

 $("tabProducts").className =
  which === "productsView" ? "" : "secondary";

 $("tabAdd").className =
  which === "addView" ? "" : "secondary";

 $("tabBackup").className =
  which === "backupView" ? "" : "secondary";

 if (which !== "scanView") {
  stopScan();
 }
}

// Android geri tuşu
function handleAndroidBack() {
 const scanView = $("scanView");

 if (scanView && !scanView.classList.contains("hidden")) {
  stopScan();
  show("productsView");
  return true;
 }

 return false;
}

function render() {
 const q = $("search").value.trim().toLocaleLowerCase("tr-TR");

 const filtered = products.filter(p =>
  (p.name + " " + p.barcode)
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

 filtered.forEach(p => {
  const el = document.createElement("div");
  el.className = "product";

  const info = document.createElement("div");

  const title = document.createElement("strong");
  title.textContent = p.name;

  const sub = document.createElement("small");
  sub.textContent =
   (p.barcode || "Barkod yok") +
   " · Satış: " + money(p.sell);

  info.append(title, sub);

  const right = document.createElement("div");
  right.style.textAlign = "right";

  const stock = document.createElement("div");
  stock.className =
   "stock" + (Number(p.qty) <= Number(p.min) ? " low" : "");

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

function deleteProduct(id) {
 const p = products.find(x => x.id === id);
 if (!p) return;

 if (!confirm('"' + p.name + '" ürününü silmek istiyor musunuz?')) {
  return;
 }

 products = products.filter(x => x.id !== id);
 save();

 alert("Ürün silindi.");
}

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

function clearForm() {
 ["editId", "name", "barcode", "buy", "sell", "qty"].forEach(id => {
  $(id).value = "";
 });

 $("min").value = "5";
 $("formTitle").textContent = "Yeni ürün ekle";
}

function editProduct(id) {
 const p = products.find(x => x.id === id);
 if (!p) return;

 $("editId").value = p.id;
 $("name").value = p.name;
 $("barcode").value = p.barcode;
 $("buy").value = p.buy;
 $("sell").value = p.sell;
 $("qty").value = p.qty;
 $("min").value = p.min;

 $("formTitle").textContent = "Ürünü düzenle";
 show("addView");
}

$("saveProduct").onclick = () => {
 const name = $("name").value.trim();
 const barcode = $("barcode").value.trim();
 const id = $("editId").value;

 if (!name) {
  alert("Ürün adını yazın.");
  return;
 }

 if (barcode && products.some(p =>
  p.barcode === barcode && p.id !== id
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
  products = products.map(p => p.id === id ? item : p);
 } else {
  products.push(item);
 }

 save();
 clearForm();
 show("productsView");
 alert("Ürün kaydedildi.");
};

$("cancelEdit").onclick = () => {
 clearForm();
 show("productsView");
};

$("search").addEventListener("input", render);

$("tabProducts").onclick = () => show("productsView");

$("tabAdd").onclick = () => {
 clearForm();
 show("addView");
};

$("tabBackup").onclick = () => show("backupView");

$("exportBtn").onclick = () => {
 const data = {
  app: "Alfa Market Stok",
  version: 1,
  createdAt: new Date().toISOString(),
  products
 };

 const name =
  "alfa-market-yedek-" +
  new Date().toISOString().slice(0, 10) + ".json";

 if (window.Android && window.Android.saveFile) {
  window.Android.saveFile(JSON.stringify(data, null, 2), name);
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

  URL.revokeObjectURL(url);

  $("backupStatus").textContent = "Yedek dosyası indirildi.";
 }
};

$("importBtn").onclick = () => $("fileInput").click();

$("fileInput").onchange = async e => {
 const file = e.target.files[0];
 if (!file) return;

 try {
  const data = JSON.parse(await file.text());
  const arr = Array.isArray(data) ? data : data.products;

  if (!Array.isArray(arr)) {
   alert("Geçersiz yedek dosyası.");
   return;
  }

  if (!confirm("Bu yedek mevcut ürün listesinin yerine yüklensin mi?")) {
   return;
  }

  products = arr;
  save();

  $("backupStatus").textContent = "Yedek başarıyla yüklendi.";
  show("productsView");

 } catch(err) {
  alert("Yedek dosyası okunamadı.");
 }

 e.target.value = "";
};

$("scanOpen").onclick = startScan;

$("scanStop").onclick = () => {
 stopScan();
 show("addView");
};

function validEAN(code) {
 if (!/^\d+$/.test(code)) return false;
 if (code.length !== 8 && code.length !== 13) return false;

 let sum = 0;

 for (let i = code.length - 2; i >= 0; i--) {
  const digit = Number(code[i]);
  const position = code.length - 2 - i;

  sum += digit * (position % 2 === 0 ? 3 : 1);
 }

 return (10 - sum % 10) % 10 ===
  Number(code[code.length - 1]);
}

async function startScan() {
 stopScan();
 scanBusy = false;
 show("scanView");

 $("scanStatus").textContent = "Kamera hazırlanıyor...";

 try {
  if (!window.ZXing) {
   $("scanStatus").textContent =
    "ZXing kütüphanesi yüklenemedi.";
   return;
  }

  const hints = new Map();

  hints.set(ZXing.DecodeHintType.POSSIBLE_FORMATS, [
   ZXing.BarcodeFormat.EAN_13,
   ZXing.BarcodeFormat.EAN_8
  ]);

  hints.set(ZXing.DecodeHintType.TRY_HARDER, true);

  codeReader = new ZXing.BrowserMultiFormatReader(hints, 150);

  $("scanStatus").textContent =
   "Otomatik netleme hazırlanıyor...";

  scanControls = await codeReader.decodeFromConstraints(
   {
    audio: false,
    video: {
     facingMode: { ideal: "environment" },
     width: { ideal: 1280 },
     height: { ideal: 720 }
    }
   },
   $("video"),
   (result, error) => {
    if (result && !scanBusy) {
     const code = result.getText();

     $("scanStatus").textContent =
      "Algılanan barkod: " + code;

     if (validEAN(code)) {
      scanBusy = true;

      $("barcode").value = code;

      stopScan();
      show("addView");
     }
    }
   }
  );

  const video = $("video");

  const tracks = video.srcObject
   ? video.srcObject.getVideoTracks()
   : [];

  if (tracks.length) {
   const track = tracks[0];

   try {
    const capabilities = track.getCapabilities
     ? track.getCapabilities()
     : {};
console.log("Kamera özellikleri:", capabilities);

if (capabilities.focusMode &&
    capabilities.focusMode.includes("continuous")) {

 track.applyConstraints({
  advanced: [{ focusMode: "continuous" }]
 }).catch(e => console.log("Netleme hatası:", e));
}

if (capabilities.zoom) {
 const zoomValue = Math.min(
  capabilities.zoom.max,
  Math.max(capabilities.zoom.min, 1)
 );

 track.applyConstraints({
  advanced: [{ zoom: zoomValue }]
 }).catch(e => console.log("Zoom hatası:", e));
}
    if (capabilities.focusMode &&
        capabilities.focusMode.includes("continuous")) {
     await track.applyConstraints({
      advanced: [{ focusMode: "continuous" }]
     });
    }
   } catch(e) {
    console.log("Otomatik netleme desteklenmiyor:", e);
   }
  }

  $("scanStatus").textContent =
   "Barkodu gösterin. Kamera otomatik netleyecektir.";

 } catch(e) {
  $("scanStatus").textContent =
   "Okuyucu hatası: " + e.message;
 }
}

function stopScan() {
 scanBusy = true;

 if (scanControls) {
  try {
   scanControls.stop();
  } catch(e) {}

  scanControls = null;
 }

 if (codeReader) {
  try {
   codeReader.reset();
  } catch(e) {}

  codeReader = null;
 }

 if ($("video")) {
  const video = $("video");

  if (video.srcObject) {
   video.srcObject.getTracks().forEach(track => track.stop());
  }

  video.srcObject = null;
 }
}

if ("serviceWorker" in navigator &&
    location.protocol.startsWith("http")) {
 navigator.serviceWorker.register("./sw.js").catch(() => {});
}

render();