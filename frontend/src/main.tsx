/**
 * Главный модуль SPA «Аптека»: React Router, Zustand (сессия), axios к API,
 * страницы каталога, заказов, аптеки, админки и вход через Google OAuth.
 * Файл в кодировке UTF-8; комментарии на русском.
 */
import React from "react";
import ReactDOM from "react-dom/client";
import "./index.css";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { BrowserRouter, Link, Navigate, Route, Routes, useNavigate } from "react-router-dom";
import axios from "axios";
import { create } from "zustand";

/** Декодирование base64url (часть JWT) в UTF-8 строку. */
function base64UrlDecode(str: string): string {
  const base64 = str.replace(/-/g, "+").replace(/_/g, "/");
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return new TextDecoder().decode(bytes);
}

/** Разбор полезной нагрузки JWT (email, ФИО, роли) для отображения в UI. */
function decodeJwt(token: string): { email: string | null; fullName: string | null; roles: string[] } {
  try {
    const payload = JSON.parse(base64UrlDecode(token.split(".")[1]));
    const roles = payload.roles;
    return {
      email: payload.sub || null,
      fullName: payload.fullName || payload.sub || null,
      roles: Array.isArray(roles) ? roles.map(String) : [],
    };
  } catch {
    return { email: null, fullName: null, roles: [] };
  }
}

/** Ограничивающий прямоугольник ~Минск (WGS84), чтобы дефолты не уезжали за город. */
const MINSK_BBOX = { latMin: 53.82, latMax: 53.96, lonMin: 27.42, lonMax: 27.72 };

/** Случайная точка в bbox Минска (для дефолтных координат новой аптеки и т.п.). */
function randomPointInMinskBBox(): { lat: number; lon: number } {
  const u = () =>
    typeof crypto !== "undefined" && crypto.getRandomValues
      ? crypto.getRandomValues(new Uint32Array(1))[0] / 2 ** 32
      : Math.random();
  return {
    lat: MINSK_BBOX.latMin + u() * (MINSK_BBOX.latMax - MINSK_BBOX.latMin),
    lon: MINSK_BBOX.lonMin + u() * (MINSK_BBOX.lonMax - MINSK_BBOX.lonMin),
  };
}

const SESSION_COMPARE_FALLBACK_KEY = "apteka_compare_fallback_geo_v1";

/**
 * Точка «покупателя» при отсутствии геолокации: одна на вкладку, случайная в Минске,
 * чтобы расстояния до сид-аптек не были нулевыми и Haversine при отказе Router API выглядел правдоподобно.
 */
function sessionMinskCompareFallback(): { lat: number; lon: number } {
  const raw = sessionStorage.getItem(SESSION_COMPARE_FALLBACK_KEY);
  if (raw) {
    const [la, lo] = raw.split(",").map(Number);
    if (Number.isFinite(la) && Number.isFinite(lo)) return { lat: la, lon: lo };
  }
  const p = randomPointInMinskBBox();
  sessionStorage.setItem(SESSION_COMPARE_FALLBACK_KEY, `${p.lat},${p.lon}`);
  return p;
}

/** Состояние авторизации в Zustand: токен, пользователь, роли, выход. */
type AuthState = {
  token: string;
  userEmail: string | null;
  fullName: string | null;
  roles: string[];
  pharmacyName: string | null;
  setToken: (token: string) => void;
  setPharmacyName: (name: string | null) => void;
  logout: () => void;
  hasRole: (r: string) => boolean;
};

/** Хранилище сессии: восстановление из localStorage при загрузке страницы. */
const useAuth = create<AuthState>((set, get) => ({
  token: localStorage.getItem("token") ?? "",
  userEmail: (() => {
    const t = localStorage.getItem("token");
    return t ? decodeJwt(t).email : null;
  })(),
  fullName: (() => {
    const t = localStorage.getItem("token");
    return t ? decodeJwt(t).fullName : null;
  })(),
  roles: (() => {
    const t = localStorage.getItem("token");
    return t ? decodeJwt(t).roles : [];
  })(),
  pharmacyName: null,
  setToken: (token) => {
    localStorage.setItem("token", token);
    const { email, fullName, roles } = decodeJwt(token);
    set({ token, userEmail: email, fullName, roles, pharmacyName: null });
  },
  setPharmacyName: (name) => set({ pharmacyName: name }),
  logout: () => {
    localStorage.removeItem("token");
    set({ token: "", userEmail: null, fullName: null, roles: [], pharmacyName: null });
  },
  hasRole: (r) => get().roles.includes(r),
}));

/** HTTP-клиент к backend: префикс /api/v1, JWT в заголовке Authorization. */
const api = axios.create({ baseURL: import.meta.env.VITE_API_URL || "/api/v1" });
/** Подстановка Bearer-токена в каждый запрос. */
api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});
/** При 401/403 на защищённых маршрутах — сброс сессии и редирект на логин. */
api.interceptors.response.use(
  (r) => r,
  (err) => {
    if (err?.response?.status === 401 || err?.response?.status === 403) {
      const path = window.location.pathname;
      if (path.startsWith("/admin") || path.startsWith("/pharmacy") || path.startsWith("/orders")) {
        localStorage.removeItem("token");
        localStorage.removeItem("refreshToken");
        useAuth.getState().logout();
        window.location.href = "/login?reason=session";
      }
    }
    return Promise.reject(err);
  }
);

/** Верхняя панель: каталог, роли, выход; для PHARMACY подгружает название аптеки. */
function NavBar() {
  const fullName = useAuth((s) => s.fullName);
  const userEmail = useAuth((s) => s.userEmail);
  const pharmacyName = useAuth((s) => s.pharmacyName);
  const setPharmacyName = useAuth((s) => s.setPharmacyName);
  const hasRole = useAuth((s) => s.hasRole);
  const logout = useAuth((s) => s.logout);

  const isPharmacy = hasRole("PHARMACY");
  React.useEffect(() => {
    if (userEmail && isPharmacy && !pharmacyName) {
      api.get("/pharmacy/me").then((r) => setPharmacyName(r.data?.name ?? null)).catch(() => {});
    }
  }, [userEmail, isPharmacy, pharmacyName, setPharmacyName]);

  const displayName = hasRole("PHARMACY") && pharmacyName
    ? `Фармацевт ${pharmacyName}`
    : (fullName || userEmail);

  return (
    <nav className="flex flex-wrap items-center gap-3 mb-6 p-4 bg-white rounded-xl shadow-sm border border-primary-100">
      <Link to="/" className="font-semibold text-primary-700 hover:text-primary-600">Каталог</Link>
      {userEmail ? (
        <>
          <span className="text-sm text-primary-600 font-medium">{displayName}</span>
          {hasRole("USER") && <Link to="/orders" className="text-gray-600 hover:text-primary-600">Мои заказы</Link>}
          {hasRole("PHARMACY") && <Link to="/pharmacy" className="text-gray-600 hover:text-primary-600">Аптека</Link>}
          {hasRole("ADMIN") && <Link to="/admin" className="text-gray-600 hover:text-primary-600">Админ</Link>}
          <button onClick={logout} className="ml-auto px-4 py-2 text-sm font-medium text-gray-600 hover:text-red-600 hover:bg-red-50 rounded-lg transition">Выйти</button>
        </>
      ) : (
        <>
          <Link to="/login" className="px-4 py-2 text-primary-600 font-medium hover:bg-primary-50 rounded-lg">Вход</Link>
          <Link to="/register" className="px-4 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 transition">Регистрация</Link>
        </>
      )}
    </nav>
  );
}

/** Главная: поиск препаратов, пагинация, сравнение цен по аптекам, оформление заказа. */
function Home() {
  const [query, setQuery] = React.useState("Нурофен");
  const [categoryId, setCategoryId] = React.useState<number | null>(null);
  const [categories, setCategories] = React.useState<{ id: number; name: string }[]>([]);
  const [drugs, setDrugs] = React.useState<any[]>([]);
  const [page, setPage] = React.useState(0);
  const [totalElements, setTotalElements] = React.useState(0);
  const pageSize = 10;
  const [compare, setCompare] = React.useState<any[]>([]);
  /** Подсказка, если координаты взяты из кэша или запасной точки (иначе null). */
  const [compareGeoNote, setCompareGeoNote] = React.useState<string | null>(null);
  const [loading, setLoading] = React.useState(false);
  const [error, setError] = React.useState<string | null>(null);
  const [orderSuccess, setOrderSuccess] = React.useState<string | null>(null);
  const [drugDetail, setDrugDetail] = React.useState<any | null>(null);
  const hasRole = useAuth((s) => s.hasRole);
  const canOrder = hasRole("USER") || hasRole("ADMIN");

  React.useEffect(() => {
    api.get("/public/categories").then((r) => setCategories(Array.isArray(r.data) ? r.data : [])).catch(() => {});
  }, []);
  React.useEffect(() => { search(0); }, []);

  const search = async (p = 0) => {
    setError(null);
    setLoading(true);
    try {
      const params: Record<string, string | number> = { query: query || "", page: p, size: pageSize };
      if (categoryId != null) params.categoryId = categoryId;
      const res = await api.get("/public/drugs", { params });
      setDrugs(res.data.content);
      setTotalElements(res.data.totalElements);
      setPage(p);
    } catch (e: any) {
      setError(e?.response?.data?.error || e?.message || "Сервер недоступен.");
    } finally {
      setLoading(false);
    }
  };

  const compareDrug = async (id: number) => {
    setCompareGeoNote(null);
    const GEO_CACHE_LAT = "apteka_user_lat";
    const GEO_CACHE_LON = "apteka_user_lon";
    const geoOpts: PositionOptions = { enableHighAccuracy: false, maximumAge: 600_000, timeout: 15_000 };
    const pos = await new Promise<GeolocationPosition | null>((resolve) => {
      if (!navigator.geolocation) {
        resolve(null);
        return;
      }
      navigator.geolocation.getCurrentPosition((p) => resolve(p), () => resolve(null), geoOpts);
    });
    let lat: number;
    let lon: number;
    if (pos) {
      lat = pos.coords.latitude;
      lon = pos.coords.longitude;
      localStorage.setItem(GEO_CACHE_LAT, String(lat));
      localStorage.setItem(GEO_CACHE_LON, String(lon));
    } else {
      const cLat = localStorage.getItem(GEO_CACHE_LAT);
      const cLon = localStorage.getItem(GEO_CACHE_LON);
      const parsedLat = cLat != null ? Number(cLat) : NaN;
      const parsedLon = cLon != null ? Number(cLon) : NaN;
      if (Number.isFinite(parsedLat) && Number.isFinite(parsedLon)) {
        lat = parsedLat;
        lon = parsedLon;
        setCompareGeoNote("Геолокация сейчас недоступна; расстояния по последнему сохранённому местоположению.");
      } else {
        const fb = sessionMinskCompareFallback();
        lat = fb.lat;
        lon = fb.lon;
        setCompareGeoNote(
          "Геолокация недоступна. Расстояния от случайной точки в пределах Минска (одна на вкладку). Включите геолокацию для расчёта от вас. Без ключа Яндекса длина идёт по прямой на карте.",
        );
      }
    }
    const params: Record<string, string | number> = { sort: "price", lat, lon };
    const res = await api.get(`/public/drugs/${id}/compare`, { params });
    setCompare(res.data);
  };

  const [orderForm, setOrderForm] = React.useState<{ stockItemId: number; pharmacyName: string; address: string } | null>(null);

  const order = async (stockItemId: number, pharmacyName: string, address: string) => {
    setOrderForm({ stockItemId, pharmacyName, address });
  };

  const submitOrder = async (phone: string, deliveryType: string, deliveryAddress: string) => {
    if (!orderForm) return;
    if (!phone.trim()) {
      setError("Укажите номер телефона");
      return;
    }
    if (deliveryType === "DELIVERY" && !deliveryAddress.trim()) {
      setError("Укажите адрес доставки");
      return;
    }
    setOrderSuccess(null);
    setError(null);
    try {
      const res = await api.post("/user/orders", {
        stockItemId: orderForm.stockItemId,
        quantity: 1,
        phone: phone.trim(),
        deliveryType,
        deliveryAddress: deliveryType === "DELIVERY" ? deliveryAddress.trim() : null,
      });
      const num = res.data?.orderNumber || res.data?.orderId;
      setOrderSuccess(num ? `Заказ создан. Номер заказа: ${num}` : "Заказ успешно создан");
      setOrderForm(null);
      setTimeout(() => setOrderSuccess(null), 8000);
    } catch (e: any) {
      setError(e?.response?.data?.error || "Ошибка заказа");
    }
  };

  return (
    <div className="max-w-4xl mx-auto px-4 py-6">
      <h1 className="text-2xl font-bold text-primary-800 mb-2">Аптека: поиск и сравнение</h1>
      <NavBar />
      <div className="flex flex-wrap gap-3 items-center mb-6 p-4 bg-white rounded-xl shadow-sm border border-primary-100">
        <input value={query} onChange={(e) => setQuery(e.target.value)} onKeyDown={(e) => e.key === "Enter" && search()} placeholder="Поиск препаратов..." className="min-w-[180px] px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
        <select value={categoryId ?? ""} onChange={(e) => { setCategoryId(e.target.value ? Number(e.target.value) : null); setPage(0); }} className="min-w-[180px] px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none">
          <option value="">Все категории</option>
          {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
        <button onClick={() => search(0)} disabled={loading} className="px-5 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 disabled:opacity-50 disabled:cursor-not-allowed transition">{loading ? "Поиск…" : "Найти"}</button>
      </div>
      {error && <p className="text-red-600 bg-red-50 p-3 rounded-lg mb-4">{error}</p>}
      {orderSuccess && <p className="text-primary-700 bg-primary-100 p-3 rounded-lg mb-4 font-medium">{orderSuccess}</p>}
      <h3 className="text-lg font-semibold text-primary-800 mb-3">Препараты {totalElements > 0 && `(${totalElements})`}</h3>
      <div className="space-y-2 mb-6">
        {drugs.map((d) => (
          <div key={d.id} className="flex gap-3 items-center p-4 bg-white rounded-xl shadow-sm border border-primary-100 hover:border-primary-200 transition">
            <button onClick={() => api.get(`/public/drugs/${d.id}`).then((r) => setDrugDetail(r.data)).catch(() => {})} className="flex-1 text-left hover:text-primary-600 transition">
              <strong className="text-primary-800">{d.tradeName}</strong> <span className="text-gray-600">({d.activeIngredient})</span>{d.categories?.length ? <span className="text-primary-600 text-sm"> [{d.categories.join(", ")}]</span> : ""}
            </button>
            <button onClick={() => compareDrug(d.id)} className="px-4 py-2 bg-primary-100 text-primary-700 font-medium rounded-lg hover:bg-primary-200 transition">Сравнить</button>
          </div>
        ))}
      </div>
      {totalElements > pageSize && (
        <div className="flex gap-3 items-center justify-center py-4">
          <button disabled={page === 0} onClick={() => search(page - 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50 disabled:cursor-not-allowed">← Назад</button>
          <span className="text-gray-600">Стр. {page + 1} из {Math.ceil(totalElements / pageSize)}</span>
          <button disabled={page >= Math.ceil(totalElements / pageSize) - 1} onClick={() => search(page + 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50 disabled:cursor-not-allowed">Вперёд →</button>
        </div>
      )}
      {drugDetail && (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" onClick={() => setDrugDetail(null)}>
          <div className="bg-white p-6 rounded-2xl max-w-lg w-full max-h-[85vh] overflow-auto shadow-xl border border-primary-100" onClick={(e) => e.stopPropagation()}>
            <h3 className="text-xl font-bold text-primary-800 mb-4">{drugDetail.tradeName}</h3>
            <div className="space-y-2 text-gray-700">
              <p><strong>Действующее вещество:</strong> {drugDetail.activeIngredient}</p>
              <p><strong>Форма:</strong> {drugDetail.form} | <strong>Дозировка:</strong> {drugDetail.dosage}</p>
              <p><strong>Производитель:</strong> {drugDetail.manufacturer}</p>
              {drugDetail.categories?.length ? <p><strong>Категории:</strong> {drugDetail.categories.join(", ")}</p> : null}
              {drugDetail.prescriptionRequired && <p className="text-amber-600 font-medium">Рецептурный препарат</p>}
              {drugDetail.description && <p><strong>Описание:</strong><br />{drugDetail.description}</p>}
            </div>
            <button onClick={() => setDrugDetail(null)} className="mt-6 px-5 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 transition">Закрыть</button>
          </div>
        </div>
      )}
      <h3 className="text-lg font-semibold text-primary-800 mb-3">Сравнение цен</h3>
      {compareGeoNote && (
        <p className="mb-3 text-sm text-amber-900 bg-amber-50 border border-amber-200 rounded-lg px-3 py-2">{compareGeoNote}</p>
      )}
      {compare.length > 0 && compare.some((c) => c.latitude != null && c.longitude != null) && (
        <div className="mb-4 p-4 bg-primary-50 rounded-xl border border-primary-200">
          <h4 className="font-medium text-primary-800 mb-2">Карта аптек (Яндекс.Карты)</h4>
          <div className="flex flex-wrap gap-2">
            {compare.filter((c) => c.latitude != null && c.longitude != null).map((c) => (
              <a key={c.stockItemId} href={`https://yandex.ru/maps/?pt=${c.longitude},${c.latitude}&z=16&l=map`} target="_blank" rel="noopener noreferrer" className="inline-flex items-center gap-1 px-3 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-100 text-primary-700 text-sm font-medium transition">
                <span className="text-base">📍</span> {c.pharmacyName}
              </a>
            ))}
          </div>
          <p className="text-sm text-gray-600 mt-2">Клик — открыть аптеку в Яндекс.Картах</p>
        </div>
      )}
      <div className="space-y-2">
        {compare.map((c) => (
          <div key={c.stockItemId} className="flex items-center justify-between p-4 bg-white rounded-xl shadow-sm border border-primary-100">
            <span className="text-gray-700">{c.pharmacyName} | {c.price} BYN | {c.distanceKm != null ? `${c.distanceKm.toFixed(1)} км от вас` : "—"}</span>
            {canOrder && <button onClick={() => order(c.stockItemId, c.pharmacyName, c.address)} className="px-4 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 transition">Заказать</button>}
          </div>
        ))}
      </div>
      {orderForm && (
        <OrderForm
          pharmacyName={orderForm.pharmacyName}
          pharmacyAddress={orderForm.address}
          onSubmit={submitOrder}
          onCancel={() => setOrderForm(null)}
        />
      )}
    </div>
  );
}

/** Модальное окно заказа: телефон, самовывоз или доставка. */
function OrderForm({ pharmacyName, pharmacyAddress, onSubmit, onCancel }: {
  pharmacyName: string;
  pharmacyAddress: string;
  onSubmit: (phone: string, deliveryType: string, deliveryAddress: string) => void;
  onCancel: () => void;
}) {
  const [phone, setPhone] = React.useState("");
  const [deliveryType, setDeliveryType] = React.useState<"PICKUP" | "DELIVERY">("PICKUP");
  const [address, setAddress] = React.useState("");
  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-white p-6 rounded-2xl max-w-md w-full shadow-xl border border-primary-100">
        <h3 className="text-lg font-bold text-primary-800 mb-4">Оформление заказа — {pharmacyName}</h3>
        <div className="flex flex-col gap-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Телефон *</label>
            <input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="+375291234567" className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-2">Способ получения</label>
            <label className="flex items-center gap-2 cursor-pointer"><input type="radio" checked={deliveryType === "PICKUP"} onChange={() => setDeliveryType("PICKUP")} className="text-primary-600" /> Самовывоз</label>
            <span className="block text-sm text-gray-500 ml-6">{pharmacyAddress}</span>
            <label className="flex items-center gap-2 mt-2 cursor-pointer"><input type="radio" checked={deliveryType === "DELIVERY"} onChange={() => setDeliveryType("DELIVERY")} className="text-primary-600" /> Доставка</label>
          </div>
          {deliveryType === "DELIVERY" && (
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Адрес доставки *</label>
              <input value={address} onChange={(e) => setAddress(e.target.value)} placeholder="Город, улица, дом" className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
            </div>
          )}
          <div className="flex gap-3 mt-2">
            <button onClick={() => onSubmit(phone, deliveryType, address)} className="flex-1 px-4 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 transition">Оформить заказ</button>
            <button onClick={onCancel} className="px-4 py-2 bg-gray-200 text-gray-700 font-medium rounded-lg hover:bg-gray-300 transition">Отмена</button>
          </div>
        </div>
      </div>
    </div>
  );
}

/** Список заказов текущего пользователя (роль USER/ADMIN). */
function MyOrders() {
  const [orders, setOrders] = React.useState<any[]>([]);
  const [totalElements, setTotalElements] = React.useState(0);
  const [page, setPage] = React.useState(0);
  const pageSize = 10;
  const [loading, setLoading] = React.useState(true);
  const [error, setError] = React.useState<string | null>(null);

  const load = (p: number) => {
    setError(null);
    setLoading(true);
    api.get("/user/orders", { params: { page: p, size: pageSize } })
      .then((r) => {
        setOrders(Array.isArray(r?.data?.content) ? r.data.content : []);
        setTotalElements(r?.data?.totalElements ?? 0);
        setPage(p);
      })
      .catch((e) => setError(e?.response?.status === 403 ? "Войдите в аккаунт" : (e?.response?.data?.error || "Ошибка")))
      .finally(() => setLoading(false));
  };

  React.useEffect(() => { load(0); }, []);

  return (
    <div className="max-w-4xl mx-auto px-4 py-6">
      <h1 className="text-2xl font-bold text-primary-800 mb-2">Мои заказы</h1>
      <NavBar />
      {loading && <p className="text-gray-600">Загрузка…</p>}
      {error && <p className="text-red-600 bg-red-50 p-3 rounded-lg">{error}</p>}
      {!loading && !error && orders.map((o) => (
        <div key={o.orderId} className="mb-3 p-4 bg-white rounded-xl shadow-sm border border-primary-100">
          <div className="font-semibold text-primary-800">{o.orderNumber || `#${o.orderId}`} | {o.pharmacyName} | {o.status}</div>
          <div className="text-sm text-gray-600 mt-1">Тел. аптеки: {o.pharmacyPhone || o.phone} | {o.deliveryType === "PICKUP" ? `Самовывоз: ${o.pharmacyAddress}` : `Доставка: ${o.deliveryAddress}`}</div>
        </div>
      ))}
      {!loading && !error && totalElements > pageSize && (
        <div className="flex gap-3 items-center justify-center py-4">
          <button disabled={page === 0} onClick={() => load(page - 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">← Назад</button>
          <span className="text-gray-600">Стр. {page + 1} из {Math.ceil(totalElements / pageSize)}</span>
          <button disabled={page >= Math.ceil(totalElements / pageSize) - 1} onClick={() => load(page + 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">Вперёд →</button>
        </div>
      )}
    </div>
  );
}

/** Панель фармацевта: заказы аптеки и остатки (табы). */
function PharmacyPanel() {
  const setPharmacyName = useAuth((s) => s.setPharmacyName);
  const [stock, setStock] = React.useState<any[]>([]);
  const [stockTotal, setStockTotal] = React.useState(0);
  const [stockPage, setStockPage] = React.useState(0);
  const [orders, setOrders] = React.useState<any[]>([]);
  const [ordersTotal, setOrdersTotal] = React.useState(0);
  const [ordersPage, setOrdersPage] = React.useState(0);
  const [pharmacy, setPharmacy] = React.useState<any>(null);
  const [tab, setTab] = React.useState<"stock" | "orders" | "pharmacy">("stock");
  const [loading, setLoading] = React.useState(true);
  const [error, setError] = React.useState<string | null>(null);
  const [showAddStock, setShowAddStock] = React.useState(false);
  const pageSize = 10;

  const loadStock = (p: number) => {
    setLoading(true);
    api.get("/pharmacy/stock", { params: { page: p, size: pageSize } })
      .then((r) => {
        setStock(r.data.content);
        setStockTotal(r.data.totalElements);
        setStockPage(p);
      })
      .catch((e) => setError(e?.response?.status === 403 ? "Доступ запрещён" : (e?.response?.data?.error || "Ошибка")))
      .finally(() => setLoading(false));
  };

  const loadOrders = (p: number) => {
    setLoading(true);
    api.get("/pharmacy/orders", { params: { page: p, size: pageSize } })
      .then((r) => {
        setOrders(r.data.content);
        setOrdersTotal(r.data.totalElements);
        setOrdersPage(p);
      })
      .catch((e) => setError(e?.response?.status === 403 ? "Доступ запрещён" : (e?.response?.data?.error || "Ошибка")))
      .finally(() => setLoading(false));
  };

  const load = () => {
    setError(null);
    setLoading(true);
    Promise.all([
      api.get("/pharmacy/stock", { params: { page: 0, size: pageSize } }),
      api.get("/pharmacy/orders", { params: { page: 0, size: pageSize } }),
      api.get("/pharmacy/me"),
    ])
      .then(([s, o, p]) => {
        setStock(s.data.content);
        setStockTotal(s.data.totalElements);
        setOrders(o.data.content);
        setOrdersTotal(o.data.totalElements);
        setPharmacy(p.data);
        if (p.data?.name) setPharmacyName(p.data.name);
      })
      .catch((e) => setError(e?.response?.status === 403 ? "Доступ запрещён. Проверьте, что вы вошли как аптекарь." : (e?.response?.data?.error || "Ошибка")))
      .finally(() => setLoading(false));
  };

  React.useEffect(() => load(), []);

  const updateStock = async (id: number, price: number, quantity: number) => {
    try {
      await api.patch(`/pharmacy/stock/${id}`, { price, quantity });
      loadStock(stockPage);
    } catch (e: any) {
      alert(e?.response?.data?.error || "Ошибка");
    }
  };

  const updateOrderStatus = async (orderId: number, status: string) => {
    try {
      await api.patch(`/pharmacy/orders/${orderId}/status`, { status });
      loadOrders(ordersPage);
    } catch (e: any) {
      alert(e?.response?.data?.error || "Ошибка");
    }
  };

  return (
    <div className="max-w-4xl mx-auto px-4 py-6">
      <h1 className="text-2xl font-bold text-primary-800 mb-2">Панель аптекаря</h1>
      <NavBar />
      <div className="flex gap-2 mb-6">
        <button onClick={() => setTab("stock")} className={`px-4 py-2 rounded-lg font-medium transition ${tab === "stock" ? "bg-primary-600 text-white" : "bg-white border border-primary-200 text-primary-700 hover:bg-primary-50"}`}>Остатки</button>
        <button onClick={() => setTab("orders")} className={`px-4 py-2 rounded-lg font-medium transition ${tab === "orders" ? "bg-primary-600 text-white" : "bg-white border border-primary-200 text-primary-700 hover:bg-primary-50"}`}>Заказы</button>
        <button onClick={() => setTab("pharmacy")} className={`px-4 py-2 rounded-lg font-medium transition ${tab === "pharmacy" ? "bg-primary-600 text-white" : "bg-white border border-primary-200 text-primary-700 hover:bg-primary-50"}`}>Моя аптека</button>
      </div>
      {loading && <p className="text-gray-600">Загрузка…</p>}
      {error && <p className="text-red-600 bg-red-50 p-3 rounded-lg">{error}</p>}
      {!loading && !error && tab === "stock" && (
        <>
          <div className="mb-4">
            <button onClick={() => setShowAddStock(true)} className="px-4 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 transition">+ Добавить препарат</button>
          </div>
          <div className="bg-white rounded-xl shadow-sm border border-primary-100 overflow-hidden">
            <table className="w-full">
              <thead className="bg-primary-50">
                <tr>
                  <th className="text-left p-3 font-semibold text-primary-800">Препарат</th>
                  <th className="text-left p-3 font-semibold text-primary-800">Цена</th>
                  <th className="text-left p-3 font-semibold text-primary-800">Кол-во</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {stock.map((s) => (
                  <StockRow key={s.id} item={s} onSave={updateStock} />
                ))}
              </tbody>
            </table>
          </div>
          {stockTotal > pageSize && (
            <div className="flex gap-3 items-center justify-center py-4">
              <button disabled={stockPage === 0} onClick={() => loadStock(stockPage - 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">← Назад</button>
              <span className="text-gray-600">Стр. {stockPage + 1} из {Math.ceil(stockTotal / pageSize)}</span>
              <button disabled={stockPage >= Math.ceil(stockTotal / pageSize) - 1} onClick={() => loadStock(stockPage + 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">Вперёд →</button>
            </div>
          )}
          {showAddStock && (
            <AddStockModal onClose={() => setShowAddStock(false)} onAdded={() => { setShowAddStock(false); loadStock(stockPage); load(); }} />
          )}
        </>
      )}
      {!loading && !error && tab === "orders" && (
        <div className="space-y-3">
          {orders.map((o) => (
            <div key={o.orderId} className="p-4 bg-white rounded-xl shadow-sm border border-primary-100">
              <div className="font-semibold text-primary-800">{o.orderNumber || `#${o.orderId}`} | {o.userFullName || o.userEmail} | {o.status}
                {(o.status === "CREATED" || o.status === "CONFIRMED") && (
                  <span className="ml-2">
                    <button onClick={() => updateOrderStatus(o.orderId, "CANCELLED")} className="px-3 py-1 text-sm bg-red-100 text-red-700 rounded hover:bg-red-200 mr-1">Отменить</button>
                    <button onClick={() => updateOrderStatus(o.orderId, "COMPLETED")} className="px-3 py-1 text-sm bg-primary-100 text-primary-700 rounded hover:bg-primary-200">Завершить</button>
                  </span>
                )}
              </div>
              <div className="text-sm text-gray-600 mt-1">Тел: {o.phone} | {o.deliveryType === "PICKUP" ? `Самовывоз: ${o.pharmacyAddress}` : `Доставка: ${o.deliveryAddress}`}</div>
            </div>
          ))}
          {ordersTotal > pageSize && (
            <div className="flex gap-3 items-center justify-center py-4">
              <button disabled={ordersPage === 0} onClick={() => loadOrders(ordersPage - 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">← Назад</button>
              <span className="text-gray-600">Стр. {ordersPage + 1} из {Math.ceil(ordersTotal / pageSize)}</span>
              <button disabled={ordersPage >= Math.ceil(ordersTotal / pageSize) - 1} onClick={() => loadOrders(ordersPage + 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">Вперёд →</button>
            </div>
          )}
        </div>
      )}
      {!loading && !error && tab === "pharmacy" && pharmacy && (
        <PharmacyEditForm pharmacy={pharmacy} onSave={load} onPharmacyNameChange={setPharmacyName} />
      )}
    </div>
  );
}

/** Редактирование реквизитов аптеки (для роли PHARMACY). */
function PharmacyEditForm({ pharmacy, onSave, onPharmacyNameChange }: { pharmacy: any; onSave: () => void; onPharmacyNameChange?: (name: string) => void }) {
  const [name, setName] = React.useState(pharmacy.name);
  const [address, setAddress] = React.useState(pharmacy.address);
  const [phone, setPhone] = React.useState(pharmacy.phone);
  const save = async () => {
    try {
      await api.put("/pharmacy/me", { name, address, phone });
      onPharmacyNameChange?.(name);
      onSave();
    } catch (e: any) {
      alert(e?.response?.data?.error || "Ошибка");
    }
  };
  return (
    <div className="max-w-md p-6 bg-white rounded-xl shadow-sm border border-primary-100">
      <div className="mb-4">
        <label className="block text-sm font-medium text-gray-700 mb-1">Название</label>
        <input value={name} onChange={(e) => setName(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
      </div>
      <div className="mb-4">
        <label className="block text-sm font-medium text-gray-700 mb-1">Адрес</label>
        <input value={address} onChange={(e) => setAddress(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
      </div>
      <div className="mb-4">
        <label className="block text-sm font-medium text-gray-700 mb-1">Телефон</label>
        <input value={phone} onChange={(e) => setPhone(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
      </div>
      <button onClick={save} className="px-5 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 transition">Сохранить</button>
    </div>
  );
}

/** Добавление позиции в ассортимент аптеки (поиск препарата, цена, количество). */
function AddStockModal({ onClose, onAdded }: { onClose: () => void; onAdded: () => void }) {
  const [drugSearch, setDrugSearch] = React.useState("");
  const [drugs, setDrugs] = React.useState<{ id: number; tradeName: string; activeIngredient: string }[]>([]);
  const [selectedDrug, setSelectedDrug] = React.useState<{ id: number; tradeName: string } | null>(null);
  const [price, setPrice] = React.useState("");
  const [quantity, setQuantity] = React.useState("");
  const [loading, setLoading] = React.useState(false);
  const [error, setError] = React.useState<string | null>(null);

  React.useEffect(() => {
    if (drugSearch.length >= 2) {
      api.get("/public/drugs", { params: { query: drugSearch, page: 0, size: 20 } })
        .then((r) => setDrugs(r.data.content || []))
        .catch(() => setDrugs([]));
    } else {
      setDrugs([]);
    }
  }, [drugSearch]);

  const submit = async () => {
    if (!selectedDrug || !price || !quantity) {
      setError("Выберите препарат, укажите цену и количество");
      return;
    }
    const q = parseInt(quantity, 10);
    if (isNaN(q) || q < 0) {
      setError("Количество должно быть неотрицательным");
      return;
    }
    const p = parseFloat(price.replace(",", "."));
    if (isNaN(p) || p < 0) {
      setError("Цена должна быть положительной");
      return;
    }
    setError(null);
    setLoading(true);
    try {
      await api.post("/pharmacy/stock", { drugId: selectedDrug.id, price: p, quantity: q });
      onAdded();
    } catch (e: any) {
      setError(e?.response?.data?.error || "Ошибка");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4" onClick={onClose}>
      <div className="bg-white p-6 rounded-2xl max-w-md w-full shadow-xl border border-primary-100" onClick={(e) => e.stopPropagation()}>
        <h3 className="text-lg font-bold text-primary-800 mb-4">Добавить препарат в остатки</h3>
        {!selectedDrug ? (
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Поиск препарата</label>
            <input value={drugSearch} onChange={(e) => setDrugSearch(e.target.value)} placeholder="Название или действующее вещество..." className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none mb-2" />
            <div className="max-h-48 overflow-auto space-y-1">
              {drugs.map((d) => (
                <button key={d.id} onClick={() => setSelectedDrug({ id: d.id, tradeName: d.tradeName })} className="w-full text-left p-2 rounded hover:bg-primary-50 border border-transparent hover:border-primary-200">
                  {d.tradeName} ({d.activeIngredient})
                </button>
              ))}
              {drugSearch.length >= 2 && drugs.length === 0 && <p className="text-gray-500 text-sm">Ничего не найдено</p>}
            </div>
          </div>
        ) : (
          <div className="space-y-4">
            <p className="text-primary-800 font-medium">Выбран: {selectedDrug.tradeName}</p>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Цена (BYN) *</label>
              <input type="number" step="0.01" min="0" value={price} onChange={(e) => setPrice(e.target.value)} placeholder="0.00" className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" />
            </div>
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Количество *</label>
              <input type="number" min="0" value={quantity} onChange={(e) => setQuantity(e.target.value)} placeholder="0" className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" />
            </div>
            {error && <p className="text-red-600 text-sm">{error}</p>}
            <div className="flex gap-2">
              <button onClick={() => { setSelectedDrug(null); setPrice(""); setQuantity(""); setError(null); }} className="px-4 py-2 bg-gray-200 text-gray-700 rounded-lg hover:bg-gray-300">Назад</button>
              <button onClick={submit} disabled={loading} className="flex-1 px-4 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 disabled:opacity-50">{loading ? "Добавление…" : "Добавить"}</button>
            </div>
          </div>
        )}
        <button onClick={onClose} className="mt-4 w-full px-4 py-2 text-gray-600 hover:text-gray-800">Закрыть</button>
      </div>
    </div>
  );
}

/** Одна строка остатка с кнопкой «Изменить». */
function StockRow({ item, onSave }: { item: any; onSave: (id: number, price: number, qty: number) => void }) {
  const [price, setPrice] = React.useState(item.price);
  const [quantity, setQuantity] = React.useState(item.quantity);
  return (
    <tr className="border-b border-primary-100 hover:bg-primary-50/50">
      <td className="p-3 text-gray-800">{item.drugName}</td>
      <td className="p-3">
        <input type="number" value={price} onChange={(e) => setPrice(Number(e.target.value))} className="w-20 px-2 py-1 border border-gray-200 rounded focus:ring-2 focus:ring-primary-500 outline-none" step="0.01" />
      </td>
      <td className="p-3">
        <input type="number" value={quantity} onChange={(e) => setQuantity(Number(e.target.value))} className="w-16 px-2 py-1 border border-gray-200 rounded focus:ring-2 focus:ring-primary-500 outline-none" />
      </td>
      <td className="p-3">
        <button onClick={() => onSave(item.id, price, quantity)} className="px-3 py-1 bg-primary-600 text-white text-sm font-medium rounded hover:bg-primary-700 transition">Сохранить</button>
      </td>
    </tr>
  );
}

/** Админ-панель: вкладки препараты, аптеки, заказы, пользователи и т.д. */
function AdminPanel() {
  const [drugs, setDrugs] = React.useState<any[]>([]);
  const [pharmacies, setPharmacies] = React.useState<any[]>([]);
  const [orders, setOrders] = React.useState<any[]>([]);
  const [users, setUsers] = React.useState<any[]>([]);
  const [pharmacists, setPharmacists] = React.useState<any[]>([]);
  const [totals, setTotals] = React.useState<Record<string, number>>({});
  const [tab, setTab] = React.useState<"drugs" | "pharmacies" | "orders" | "users" | "pharmacists" | "categories">("users");
  const [loading, setLoading] = React.useState(true);
  const [error, setError] = React.useState<string | null>(null);
  const [drugsPage, setDrugsPage] = React.useState(0);
  const [pharmaciesPage, setPharmaciesPage] = React.useState(0);
  const [usersPage, setUsersPage] = React.useState(0);
  const [pharmacistsPage, setPharmacistsPage] = React.useState(0);
  const [ordersPage, setOrdersPage] = React.useState(0);
  const [categories, setCategories] = React.useState<{ id: number; name: string }[]>([]);
  const [newCategoryName, setNewCategoryName] = React.useState("");
  const [editingPharmacy, setEditingPharmacy] = React.useState<any>(null);
  const pageSize = 10;

  const loadCategories = () => {
    api.get("/admin/categories").then((r) => setCategories(Array.isArray(r.data) ? r.data : [])).catch(() => {});
  };

  const load = () => {
    setLoading(true);
    Promise.all([
      api.get("/admin/drugs", { params: { page: drugsPage, size: pageSize } }),
      api.get("/admin/pharmacies", { params: { page: pharmaciesPage, size: pageSize } }),
      api.get("/admin/orders", { params: { page: ordersPage, size: pageSize } }),
      api.get("/admin/users", { params: { page: usersPage, size: pageSize } }),
      api.get("/admin/pharmacists", { params: { page: pharmacistsPage, size: pageSize } }),
    ])
      .then(([d, pResp, o, u, ph]) => {
        setDrugs(d.data.content);
        setPharmacies(pResp.data.content);
        setOrders(o.data.content);
        setUsers(u.data.content);
        setPharmacists(ph.data.content);
        setTotals({ drugs: d.data.totalElements, pharmacies: pResp.data.totalElements, orders: o.data.totalElements, users: u.data.totalElements, pharmacists: ph.data.totalElements });
      })
      .then(() => loadCategories())
      .catch((e) => setError(e?.response?.data?.error || e?.response?.status === 403 ? "Доступ запрещён" : "Ошибка"))
      .finally(() => setLoading(false));
  };

  React.useEffect(() => { load(); }, [drugsPage, pharmaciesPage, usersPage, pharmacistsPage, ordersPage]);


  const deleteDrug = async (id: number) => {
    if (!confirm("Удалить препарат?")) return;
    try {
      await api.delete(`/admin/drugs/${id}`);
      load();
    } catch (e: any) {
      alert(e?.response?.data?.error || "Ошибка");
    }
  };

  const createPharmacy = async () => {
    const name = prompt("Название аптеки:");
    const address = prompt("Адрес:");
    if (!name || !address) return;
    try {
      const { lat, lon } = randomPointInMinskBBox();
      await api.post("/admin/pharmacies", {
        name,
        address,
        phone: "+375291111111",
        latitude: lat,
        longitude: lon,
      });
      load();
    } catch (e: any) {
      alert(e?.response?.data?.error || "Ошибка");
    }
  };

  const deletePharmacy = async (id: number) => {
    if (!confirm("Удалить аптеку?")) return;
    try {
      await api.delete(`/admin/pharmacies/${id}`);
      load();
    } catch (e: any) {
      alert(e?.response?.data?.error || "Ошибка");
    }
  };

  const updateOrderStatus = async (orderId: number, status: string) => {
    try {
      await api.patch(`/admin/orders/${orderId}/status`, { status });
      load();
    } catch (e: any) {
      alert(e?.response?.data?.error || "Ошибка");
    }
  };

  return (
    <div className="max-w-4xl mx-auto px-4 py-6">
      <h1 className="text-2xl font-bold text-primary-800 mb-2">Панель администратора</h1>
      <NavBar />
      <div className="flex flex-wrap gap-2 mb-6">
        {(["users", "pharmacists", "pharmacies", "orders", "drugs", "categories"] as const).map((t) => (
          <button key={t} onClick={() => setTab(t)} className={`px-4 py-2 rounded-lg font-medium transition ${tab === t ? "bg-primary-600 text-white" : "bg-white border border-primary-200 text-primary-700 hover:bg-primary-50"}`}>
            {t === "users" ? "Юзеры" : t === "pharmacists" ? "Аптекари" : t === "pharmacies" ? "Аптеки" : t === "orders" ? "Заказы" : t === "drugs" ? "Препараты" : "Категории"}
          </button>
        ))}
        <Link to="/admin/add-drug" className="px-4 py-2 bg-primary-100 text-primary-700 font-medium rounded-lg hover:bg-primary-200 ml-2">+ Препарат</Link>
        <Link to="/admin/add-pharmacy" className="px-4 py-2 bg-primary-100 text-primary-700 font-medium rounded-lg hover:bg-primary-200">+ Аптека</Link>
      </div>
      {loading && <p className="text-gray-600">Загрузка…</p>}
      {error && <p className="text-red-600 bg-red-50 p-3 rounded-lg">{error}</p>}
      {!loading && !error && tab === "drugs" && (
        <div className="space-y-2">
          {drugs.map((d) => (
            <div key={d.id} className="flex items-center justify-between p-4 bg-white rounded-xl shadow-sm border border-primary-100">
              <span className="text-primary-800">{d.tradeName} ({d.activeIngredient})</span>
              <button onClick={() => deleteDrug(d.id)} className="px-3 py-1 text-sm bg-red-100 text-red-700 rounded hover:bg-red-200">Удалить</button>
            </div>
          ))}
          {totals.drugs > pageSize && (
            <div className="flex gap-3 items-center justify-center py-4">
              <button disabled={drugsPage === 0} onClick={() => setDrugsPage((p) => p - 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">← Назад</button>
              <span className="text-gray-600">Стр. {drugsPage + 1} из {Math.ceil(totals.drugs / pageSize)}</span>
              <button disabled={drugsPage >= Math.ceil(totals.drugs / pageSize) - 1} onClick={() => setDrugsPage((p) => p + 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">Вперёд →</button>
            </div>
          )}
        </div>
      )}
      {!loading && !error && tab === "pharmacies" && (
        <div className="space-y-2">
          {pharmacies.map((p) => (
            <div key={p.id} className="flex flex-wrap items-center gap-2 p-4 bg-white rounded-xl shadow-sm border border-primary-100">
              <span className="text-primary-800 flex-1">{p.name} — {p.address}</span>
              <button onClick={() => setEditingPharmacy(p)} className="px-3 py-1 bg-primary-100 text-primary-700 rounded hover:bg-primary-200">Изменить</button>
              <button onClick={() => deletePharmacy(p.id)} className="px-3 py-1 bg-red-100 text-red-700 rounded hover:bg-red-200">Удалить</button>
            </div>
          ))}
          {totals.pharmacies > pageSize && (
            <div className="flex gap-3 items-center justify-center py-4">
              <button disabled={pharmaciesPage === 0} onClick={() => setPharmaciesPage((p) => p - 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">← Назад</button>
              <span className="text-gray-600">Стр. {pharmaciesPage + 1} из {Math.ceil(totals.pharmacies / pageSize)}</span>
              <button disabled={pharmaciesPage >= Math.ceil(totals.pharmacies / pageSize) - 1} onClick={() => setPharmaciesPage((p) => p + 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">Вперёд →</button>
            </div>
          )}
        </div>
      )}
      {!loading && !error && tab === "orders" && (
        <div className="space-y-4">
          {(() => {
            const byPharmacy = orders.reduce((acc: Record<number, any[]>, o) => {
              const pid = o.pharmacyId;
              if (!acc[pid]) acc[pid] = [];
              acc[pid].push(o);
              return acc;
            }, {});
            const pharmacyIds = [...new Set(orders.map((o: any) => o.pharmacyId))];
            return pharmacyIds.map((pid) => {
              const ords = byPharmacy[pid] || [];
              const pName = ords[0]?.pharmacyName || `Аптека #${pid}`;
              const pAddr = ords[0]?.pharmacyAddress || "";
              return (
              <div key={pid} className="rounded-xl overflow-hidden border border-primary-100 bg-white shadow-sm">
                <div className="p-4 bg-primary-50 font-semibold text-primary-800">{pName} — {pAddr}</div>
                <div className="p-4 space-y-2">
                  {ords.map((o: any) => (
                    <div key={o.orderId} className="p-4 border border-primary-100 rounded-lg">
                      <div className="font-semibold text-primary-800">{o.orderNumber || `#${o.orderId}`} | {o.userFullName || o.userEmail} | Тел: {o.phone} | {o.status}
                        {(o.status === "CREATED" || o.status === "CONFIRMED") && (
                          <span className="ml-2">
                            <button onClick={() => updateOrderStatus(o.orderId, "CANCELLED")} className="px-3 py-1 text-sm bg-red-100 text-red-700 rounded hover:bg-red-200 mr-1">Отменить</button>
                            <button onClick={() => updateOrderStatus(o.orderId, "COMPLETED")} className="px-3 py-1 text-sm bg-primary-100 text-primary-700 rounded hover:bg-primary-200">Завершить</button>
                          </span>
                        )}
                      </div>
                      <div className="text-sm text-gray-600 mt-1">{o.deliveryType === "PICKUP" ? `Самовывоз: ${o.pharmacyAddress}` : `Доставка: ${o.deliveryAddress}`}</div>
                    </div>
                  ))}
                  {ords.length === 0 && <p className="text-gray-500">Нет заказов</p>}
                </div>
              </div>
            );
            });
          })()}
          {totals.orders > pageSize && (
            <div className="flex gap-3 items-center justify-center py-4">
              <button disabled={ordersPage === 0} onClick={() => setOrdersPage((p) => p - 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">← Назад</button>
              <span className="text-gray-600">Стр. {ordersPage + 1} из {Math.ceil(totals.orders / pageSize)}</span>
              <button disabled={ordersPage >= Math.ceil(totals.orders / pageSize) - 1} onClick={() => setOrdersPage((p) => p + 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">Вперёд →</button>
            </div>
          )}
        </div>
      )}
      {!loading && !error && tab === "users" && (
        <div className="space-y-2">
          {users.map((u) => (
            <div key={u.id} className="p-4 bg-white rounded-xl shadow-sm border border-primary-100">
              {u.email} | {u.fullName} | {Array.isArray(u.roles) ? u.roles.join(", ") : u.roles}
            </div>
          ))}
          {totals.users > pageSize && (
            <div className="flex gap-3 items-center justify-center py-4">
              <button disabled={usersPage === 0} onClick={() => setUsersPage((p) => p - 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">← Назад</button>
              <span className="text-gray-600">Стр. {usersPage + 1} из {Math.ceil(totals.users / pageSize)}</span>
              <button disabled={usersPage >= Math.ceil(totals.users / pageSize) - 1} onClick={() => setUsersPage((p) => p + 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">Вперёд →</button>
            </div>
          )}
        </div>
      )}
      {!loading && !error && tab === "pharmacists" && (
        <div className="space-y-2">
          {pharmacists.map((ph) => (
            <div key={ph.id} className="p-4 bg-white rounded-xl shadow-sm border border-primary-100">
              {ph.email} | {ph.fullName} | Аптека: {ph.pharmacyName}
            </div>
          ))}
          {totals.pharmacists > pageSize && (
            <div className="flex gap-3 items-center justify-center py-4">
              <button disabled={pharmacistsPage === 0} onClick={() => setPharmacistsPage((p) => p - 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">← Назад</button>
              <span className="text-gray-600">Стр. {pharmacistsPage + 1} из {Math.ceil(totals.pharmacists / pageSize)}</span>
              <button disabled={pharmacistsPage >= Math.ceil(totals.pharmacists / pageSize) - 1} onClick={() => setPharmacistsPage((p) => p + 1)} className="px-4 py-2 bg-white border border-primary-200 rounded-lg hover:bg-primary-50 disabled:opacity-50">Вперёд →</button>
            </div>
          )}
        </div>
      )}
      {!loading && !error && tab === "categories" && (
        <div className="space-y-4">
          <div className="flex gap-3 items-center p-4 bg-white rounded-xl shadow-sm border border-primary-100">
            <input value={newCategoryName} onChange={(e) => setNewCategoryName(e.target.value)} placeholder="Название категории" className="flex-1 max-w-xs px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
            <button onClick={async () => {
              if (!newCategoryName.trim()) return;
              try {
                await api.post("/admin/categories", { name: newCategoryName.trim() });
                setNewCategoryName("");
                loadCategories();
              } catch (e: any) {
                alert(e?.response?.data?.error || "Ошибка");
              }
            }} className="px-5 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 transition">Добавить категорию</button>
          </div>
          <div className="space-y-1">
            {categories.map((c) => (
              <div key={c.id} className="p-4 bg-white rounded-xl shadow-sm border border-primary-100">{c.name}</div>
            ))}
          </div>
        </div>
      )}
      {editingPharmacy && (
        <AdminPharmacyEditForm pharmacy={editingPharmacy} onSave={() => { setEditingPharmacy(null); load(); }} onCancel={() => setEditingPharmacy(null)} />
      )}
    </div>
  );
}

/** Форма редактирования аптеки из админки. */
function AdminPharmacyEditForm({ pharmacy, onSave, onCancel }: { pharmacy: any; onSave: () => void; onCancel: () => void }) {
  const [name, setName] = React.useState(pharmacy.name);
  const [address, setAddress] = React.useState(pharmacy.address);
  const [phone, setPhone] = React.useState(pharmacy.phone);
  const [loading, setLoading] = React.useState(false);
  const save = async () => {
    setLoading(true);
    try {
      await api.put(`/admin/pharmacies/${pharmacy.id}`, { name, address, phone, latitude: pharmacy.latitude, longitude: pharmacy.longitude });
      onSave();
    } catch (e: any) {
      alert(e?.response?.data?.error || "Ошибка");
    } finally {
      setLoading(false);
    }
  };
  return (
    <div className="fixed inset-0 bg-black/50 flex items-center justify-center z-50 p-4">
      <div className="bg-white p-6 rounded-2xl max-w-md w-full shadow-xl border border-primary-100">
        <h3 className="text-lg font-bold text-primary-800 mb-4">Редактировать аптеку</h3>
        <div className="flex flex-col gap-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Название</label>
            <input value={name} onChange={(e) => setName(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Адрес</label>
            <input value={address} onChange={(e) => setAddress(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" />
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Телефон</label>
            <input value={phone} onChange={(e) => setPhone(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" />
          </div>
          <div className="flex gap-3 mt-2">
            <button onClick={save} disabled={loading} className="flex-1 px-4 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 disabled:opacity-50">{loading ? "Сохранение…" : "Сохранить"}</button>
            <button onClick={onCancel} className="px-4 py-2 bg-gray-200 text-gray-700 font-medium rounded-lg hover:bg-gray-300">Отмена</button>
          </div>
        </div>
      </div>
    </div>
  );
}

/** Страница добавления препарата (ADMIN). */
function AddDrugPage() {
  const navigate = useNavigate();
  const [tradeName, setTradeName] = React.useState("");
  const [activeIngredient, setActiveIngredient] = React.useState("");
  const [form, setForm] = React.useState("Таблетки");
  const [dosage, setDosage] = React.useState("");
  const [manufacturer, setManufacturer] = React.useState("");
  const [prescriptionRequired, setPrescriptionRequired] = React.useState(false);
  const [description, setDescription] = React.useState("");
  const [categoryIds, setCategoryIds] = React.useState<number[]>([]);
  const [categories, setCategories] = React.useState<{ id: number; name: string }[]>([]);
  const [loading, setLoading] = React.useState(false);
  const [error, setError] = React.useState<string | null>(null);

  React.useEffect(() => {
    api.get("/public/categories").then((r) => setCategories(Array.isArray(r.data) ? r.data : [])).catch(() => {});
  }, []);

  const toggleCategory = (id: number) => {
    setCategoryIds((prev) => prev.includes(id) ? prev.filter((c) => c !== id) : [...prev, id]);
  };

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!tradeName.trim() || !activeIngredient.trim()) {
      setError("Заполните торговое название и действующее вещество");
      return;
    }
    setError(null);
    setLoading(true);
    try {
      await api.post("/admin/drugs", {
        tradeName: tradeName.trim(),
        activeIngredient: activeIngredient.trim(),
        form: form.trim() || "Таблетки",
        dosage: dosage.trim() || "-",
        manufacturer: manufacturer.trim() || "-",
        prescriptionRequired,
        description: description.trim() || null,
        categoryIds,
      });
      navigate("/admin");
    } catch (e: any) {
      setError(e?.response?.data?.error || "Ошибка");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-lg mx-auto px-4 py-6">
      <h2 className="text-2xl font-bold text-primary-800 mb-2">Добавить препарат</h2>
      <NavBar />
      <Link to="/admin" className="inline-block mb-4 text-primary-600 hover:text-primary-700">← Назад к админке</Link>
      <form onSubmit={submit} className="p-6 bg-white rounded-2xl shadow-sm border border-primary-100 flex flex-col gap-4">
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Торговое название *</label>
          <input value={tradeName} onChange={(e) => setTradeName(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" required />
        </div>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Действующее вещество *</label>
          <input value={activeIngredient} onChange={(e) => setActiveIngredient(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" required />
        </div>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Форма выпуска</label>
          <input value={form} onChange={(e) => setForm(e.target.value)} placeholder="Таблетки" className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" />
        </div>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Дозировка</label>
          <input value={dosage} onChange={(e) => setDosage(e.target.value)} placeholder="-" className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" />
        </div>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Производитель</label>
          <input value={manufacturer} onChange={(e) => setManufacturer(e.target.value)} placeholder="-" className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" />
        </div>
        <label className="flex items-center gap-2 cursor-pointer"><input type="checkbox" checked={prescriptionRequired} onChange={(e) => setPrescriptionRequired(e.target.checked)} className="text-primary-600" /> Рецептурный</label>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Описание</label>
          <textarea value={description} onChange={(e) => setDescription(e.target.value)} rows={3} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" />
        </div>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-2">Категории</label>
          <div className="flex flex-wrap gap-3">
            {categories.map((c) => (
              <label key={c.id} className="flex items-center gap-2 cursor-pointer"><input type="checkbox" checked={categoryIds.includes(c.id)} onChange={() => toggleCategory(c.id)} className="text-primary-600" /> {c.name}</label>
            ))}
          </div>
        </div>
        {error && <p className="text-red-600">{error}</p>}
        <button type="submit" disabled={loading} className="px-5 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 disabled:opacity-50">{loading ? "Сохранение…" : "Добавить"}</button>
      </form>
    </div>
  );
}

/** Страница добавления аптеки и учётки фармацевта (ADMIN). */
function AddPharmacyPage() {
  const navigate = useNavigate();
  const [name, setName] = React.useState("");
  const [address, setAddress] = React.useState("");
  const [phone, setPhone] = React.useState("+375291111111");
  const [pharmacistEmail, setPharmacistEmail] = React.useState("");
  const [pharmacistPassword, setPharmacistPassword] = React.useState("");
  const [pharmacistFullName, setPharmacistFullName] = React.useState("");
  const [loading, setLoading] = React.useState(false);
  const [error, setError] = React.useState<string | null>(null);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !address.trim() || !pharmacistEmail.trim() || !pharmacistPassword.trim() || !pharmacistFullName.trim()) {
      setError("Заполните все поля");
      return;
    }
    setError(null);
    setLoading(true);
    try {
      const { lat, lon } = randomPointInMinskBBox();
      await api.post("/admin/pharmacies-with-pharmacist", {
        name: name.trim(),
        address: address.trim(),
        phone: phone.trim(),
        latitude: lat,
        longitude: lon,
        pharmacistEmail: pharmacistEmail.trim(),
        pharmacistPassword: pharmacistPassword.trim(),
        pharmacistFullName: pharmacistFullName.trim(),
      });
      navigate("/admin");
    } catch (e: any) {
      setError(e?.response?.data?.error || "Ошибка");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="max-w-lg mx-auto px-4 py-6">
      <h2 className="text-2xl font-bold text-primary-800 mb-2">Добавить аптеку с аптекарем</h2>
      <NavBar />
      <Link to="/admin" className="inline-block mb-4 text-primary-600 hover:text-primary-700">← Назад к админке</Link>
      <form onSubmit={submit} className="p-6 bg-white rounded-2xl shadow-sm border border-primary-100 flex flex-col gap-4">
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Название аптеки *</label>
          <input value={name} onChange={(e) => setName(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" required />
        </div>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Адрес *</label>
          <input value={address} onChange={(e) => setAddress(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" required />
        </div>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Телефон</label>
          <input value={phone} onChange={(e) => setPhone(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" />
        </div>
        <hr className="my-4 border-primary-100" />
        <h4 className="font-semibold text-primary-800">Данные аптекаря</h4>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Email аптекаря *</label>
          <input type="email" value={pharmacistEmail} onChange={(e) => setPharmacistEmail(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" required />
        </div>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Пароль аптекаря *</label>
          <PasswordInput value={pharmacistPassword} onChange={setPharmacistPassword} placeholder="Пароль" />
        </div>
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">ФИО аптекаря *</label>
          <input value={pharmacistFullName} onChange={(e) => setPharmacistFullName(e.target.value)} className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 outline-none" required />
        </div>
        {error && <p className="text-red-600">{error}</p>}
        <button type="submit" disabled={loading} className="px-5 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 disabled:opacity-50">{loading ? "Сохранение…" : "Добавить"}</button>
      </form>
    </div>
  );
}

/** Поле пароля с переключателем «Показать / Скрыть». */
function PasswordInput({ value, onChange, placeholder }: { value: string; onChange: (v: string) => void; placeholder?: string }) {
  const [visible, setVisible] = React.useState(false);
  return (
    <div className="flex items-center gap-2">
      <input type={visible ? "text" : "password"} placeholder={placeholder || "Пароль"} value={value} onChange={(e) => onChange(e.target.value)} className="flex-1 px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
      <button type="button" onClick={() => setVisible(!visible)} className="whitespace-nowrap px-3 py-2 text-sm text-primary-600 hover:bg-primary-50 rounded-lg">{visible ? "Скрыть" : "Показать"}</button>
    </div>
  );
}

/** Цветной логотип Google для кнопки OAuth. */
const GoogleIcon = () => (
  <svg className="w-5 h-5 shrink-0" viewBox="0 0 24 24">
    <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"/>
    <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"/>
    <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"/>
    <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"/>
  </svg>
);

/** Страница входа: Google OAuth (если включено), email/пароль. */
function Login() {
  const setToken = useAuth((s) => s.setToken);
  const [email, setEmail] = React.useState("");
  const [password, setPassword] = React.useState("");
  const [error, setError] = React.useState<string | null>(() => new URLSearchParams(window.location.search).get("reason") === "session" ? "Сессия истекла. Войдите снова." : null);
  const [loading, setLoading] = React.useState(false);
  const [oauthProviders, setOauthProviders] = React.useState<{ id: string; name: string; url: string }[]>([]);

  React.useEffect(() => {
    const fallbackGoogle = import.meta.env.VITE_GOOGLE_OAUTH_ENABLED === "true"
      ? [{ id: "google", name: "Google", url: "/oauth2/authorization/google" }]
      : [];
    const normalize = (raw: unknown): { id: string; name: string; url: string }[] => {
      if (!Array.isArray(raw)) return [];
      return raw
        .map((item: unknown) => {
          const o = item && typeof item === "object" ? (item as Record<string, unknown>) : {};
          const id = typeof o.id === "string" ? o.id : String(o.id ?? "");
          const name = typeof o.name === "string" ? o.name : "Google";
          const url = typeof o.url === "string" ? o.url : "/oauth2/authorization/google";
          return { id, name, url };
        })
        .filter((p) => p.id.length > 0 && p.url.startsWith("/"));
    };
    api.get("/auth/oauth2/providers")
      .then((r) => {
        const parsed = normalize(r.data);
        setOauthProviders(parsed.length > 0 ? parsed : fallbackGoogle);
      })
      .catch(() => setOauthProviders(fallbackGoogle));
  }, []);

  const submit = async (e?: React.FormEvent) => {
    e?.preventDefault();
    setError(null);
    setLoading(true);
    try {
      const res = await api.post("/auth/login", { email, password });
      setToken(res.data.accessToken);
      window.location.href = "/";
    } catch (e: any) {
      setError(e?.response?.data?.error || e?.message || "Ошибка входа");
    } finally {
      setLoading(false);
    }
  };
  return (
    <div className="max-w-md mx-auto px-4 py-6">
      <h2 className="text-2xl font-bold text-primary-800 mb-2">Вход</h2>
      <NavBar />
      <div className="p-6 bg-white rounded-2xl shadow-sm border border-primary-100 flex flex-col gap-4">
        {oauthProviders.map((p) => (
          <a key={p.id} href={p.id === "google" ? "/oauth2/authorization/google" : p.url} className="flex items-center justify-center gap-2 px-5 py-3 border-2 border-gray-300 rounded-lg hover:bg-gray-50 font-medium text-gray-800 bg-white min-h-[48px]">
            {p.id === "google" && <GoogleIcon />}
            Войти через {p.name}
          </a>
        ))}
        {oauthProviders.length > 0 && (
        <div className="relative"><div className="absolute inset-0 flex items-center"><div className="w-full border-t border-gray-200"/></div><div className="relative flex justify-center text-sm"><span className="px-2 bg-white text-gray-500">Или через email</span></div></div>
        )}
        <input placeholder="Email" value={email} onChange={(e) => setEmail(e.target.value)} className="px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
        <PasswordInput value={password} onChange={setPassword} placeholder="Пароль" />
        {error && <span className="text-red-600">{error}</span>}
        <button onClick={submit} disabled={loading} className="px-5 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 disabled:opacity-50">{loading ? "Вход…" : "Войти"}</button>
      </div>
    </div>
  );
}

/** Редирект после OAuth: чтение access/refresh из query, сохранение в localStorage. */
function OAuthCallback() {
  const setToken = useAuth((s) => s.setToken);
  const [error, setError] = React.useState<string | null>(null);
  React.useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    const accessToken = params.get("accessToken");
    const refreshToken = params.get("refreshToken");
    const err = params.get("error");
    if (err) {
      setError(params.get("error_description") || err);
      return;
    }
    if (accessToken) {
      localStorage.setItem("token", accessToken);
      if (refreshToken) localStorage.setItem("refreshToken", refreshToken);
      setToken(accessToken);
      window.location.href = "/";
    } else {
      setError("Токен не получен. Попробуйте войти снова.");
    }
  }, [setToken]);
  if (error) {
    return (
      <div className="max-w-md mx-auto px-4 py-6">
        <h2 className="text-2xl font-bold text-primary-800 mb-2">Ошибка входа</h2>
        <p className="text-red-600 mb-4">{error}</p>
        <Link to="/login" className="px-4 py-2 bg-primary-600 text-white rounded-lg hover:bg-primary-700">К форме входа</Link>
      </div>
    );
  }
  return <div className="p-8 text-center text-gray-600">Вход выполнен, перенаправление…</div>;
}

/** Регистрация нового пользователя (email, ФИО, пароль). */
function Register() {
  const setToken = useAuth((s) => s.setToken);
  const [email, setEmail] = React.useState("");
  const [password, setPassword] = React.useState("");
  const [fullName, setFullName] = React.useState("");
  const [error, setError] = React.useState<string | null>(null);
  const [loading, setLoading] = React.useState(false);

  const submit = async () => {
    setError(null);
    setLoading(true);
    try {
      const res = await api.post("/auth/register", { email, password, fullName });
      setToken(res.data.accessToken);
      window.location.href = "/";
    } catch (e: any) {
      setError(e?.response?.data?.error || e?.message || "Ошибка регистрации");
    } finally {
      setLoading(false);
    }
  };
  return (
    <div className="max-w-md mx-auto px-4 py-6">
      <h2 className="text-2xl font-bold text-primary-800 mb-2">Регистрация</h2>
      <NavBar />
      <div className="p-6 bg-white rounded-2xl shadow-sm border border-primary-100 flex flex-col gap-4">
        <input placeholder="Email" value={email} onChange={(e) => setEmail(e.target.value)} className="px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
        <input placeholder="ФИО" value={fullName} onChange={(e) => setFullName(e.target.value)} className="px-4 py-2 border border-gray-200 rounded-lg focus:ring-2 focus:ring-primary-500 focus:border-primary-500 outline-none" />
        <PasswordInput value={password} onChange={setPassword} placeholder="Пароль" />
        {error && <span className="text-red-600">{error}</span>}
        <button onClick={submit} disabled={loading} className="px-5 py-2 bg-primary-600 text-white font-medium rounded-lg hover:bg-primary-700 disabled:opacity-50">{loading ? "Регистрация…" : "Зарегистрироваться"}</button>
      </div>
    </div>
  );
}

/** Обертка маршрута: доступ только при наличии JWT и одной из ролей. */
function RequireAuth({ children, roles }: { children: React.ReactNode; roles: string[] }) {
  const token = useAuth((s) => s.token);
  const hasRole = useAuth((s) => s.hasRole);
  const hasAccess = token && roles.some((r) => hasRole(r));

  if (!hasAccess) {
    return <Navigate to="/" replace />;
  }
  return <>{children}</>;
}

/** Виджет погоды (Open-Meteo через backend). */
function WeatherWidget() {
  const [weather, setWeather] = React.useState<{ temperature?: number; weathercode?: number; error?: string } | null>(null);
  React.useEffect(() => {
    api.get("/public/weather").then((r) => setWeather(r.data)).catch(() => {});
  }, []);
  if (!weather || weather.error) return null;
  const temp = weather.temperature;
  const code = weather.weathercode ?? 0;
  const desc = code < 3 ? "☀️" : code < 50 ? "⛅" : code < 70 ? "🌧" : "❄️";
  return (
    <div className="fixed top-4 right-4 z-40 px-3 py-2 bg-white/95 backdrop-blur rounded-lg shadow border border-primary-100 text-sm">
      <span className="text-primary-700 font-medium">{desc} Минск</span>
      {temp != null && <span className="ml-2 text-gray-600">{Math.round(temp)}°C</span>}
    </div>
  );
}

/** Клиент React Query (кэш запросов; при необходимости расширить defaultOptions). */
const queryClient = new QueryClient();
/** Монтирование приложения в #root: провайдеры и таблица маршрутов. */
ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <WeatherWidget />
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/login" element={<Login />} />
          <Route path="/oauth-callback" element={<OAuthCallback />} />
          <Route path="/register" element={<Register />} />
          <Route path="/orders" element={<RequireAuth roles={["USER", "ADMIN"]}><MyOrders /></RequireAuth>} />
          <Route path="/pharmacy" element={<RequireAuth roles={["PHARMACY"]}><PharmacyPanel /></RequireAuth>} />
          <Route path="/admin" element={<RequireAuth roles={["ADMIN"]}><AdminPanel /></RequireAuth>} />
          <Route path="/admin/add-drug" element={<RequireAuth roles={["ADMIN"]}><AddDrugPage /></RequireAuth>} />
          <Route path="/admin/add-pharmacy" element={<RequireAuth roles={["ADMIN"]}><AddPharmacyPage /></RequireAuth>} />
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  </React.StrictMode>
);
